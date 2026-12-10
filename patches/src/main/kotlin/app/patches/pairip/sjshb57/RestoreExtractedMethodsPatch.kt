package app.patches.pairip.sjshb57

import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.removeClasses
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import java.util.logging.Logger

/*
 * 还原被 pairip 抽离到 "<主类>$c<数字>" 辅助类里的方法，并删除这些辅助类 + Method 占位类。
 *
 * 流程：
 *   1. 识别 <主类>$c<数字> 辅助类，把其中的 static 抽离方法搬回主类（替换主类里的反射桩）
 *   2. 替换桩前记录桩引用的 Method 占位类（反射容器，随机混淆名）
 *   3. 立即删除无外部引用的候选类，其余候选在 finalize 阶段重新检查
 *
 * 识别：只看类名形如 <主类>$c<数字>。还原时要求主类有对应桩（方法体含 reflect Method.invoke）
 * 才动手——既是替换桩的必要前提，也挡住类名误判：没有反射桩的类不会被清理。
 *
 * Method 占位类：pairip 的桩通过 "sget-object <占位类>->字段:Ljava/lang/reflect/Method;"
 * 拿到反射 Method 再 invoke（占位类为随机混淆名）。这些占位类由 StartupLauncher.
 * restoreMethod() 填充，补丁一（只扫 restoreString）不碰，故在此收集并删除。
 */

private val logger = Logger.getLogger("RestoreExtracted")

private const val REFLECT_INVOKE = "Ljava/lang/reflect/Method;->invoke("
private const val METHOD_TYPE = "Ljava/lang/reflect/Method;"

/** 已还原的主类，供转发桩补丁限定处理范围。 */
internal val restoredHostTypes = mutableSetOf<String>()

/** 记录本次还原的候选类及实际删除数量。 */
private class ExtractedClassCleanup(
    private val helpers: MutableSet<String>,
    private val holders: MutableSet<String>,
) {
    private val restoredCount = helpers.size
    private var removedHelpers = 0
    private var removedHolders = 0

    fun removeUnreferenced() {
        val candidates = helpers + holders
        if (candidates.isEmpty()) return

        val removable = classReferenceIndex(candidates).removableSubset(candidates)
        val removableHelpers = helpers.intersect(removable)
        val removableHolders = holders.intersect(removable)

        removedHelpers += removeClasses(removableHelpers)
        removedHolders += removeClasses(removableHolders)
        helpers.removeAll(removableHelpers)
        holders.removeAll(removableHolders)
    }

    fun logResult() {
        logger.info("restored $restoredCount methods, removed $removedHelpers helper + $removedHolders method-holder classes")
        val retained = helpers.size + holders.size
        if (retained > 0) {
            logger.info("kept $retained extracted or method-holder classes with remaining references")
        }
    }
}

/** 判断是否为 "<主类>$c<数字>;" 辅助类。 */
private fun nameLooksExtracted(type: String): Boolean {
    val idx = type.lastIndexOf($$"$c")
    if (idx < 0) return false
    val digits = type.substring(idx + 2).removeSuffix(";")
    return digits.isNotEmpty() && digits.all { it.isDigit() }
}

/** "<主类>$c<数字>;" → "<主类>;" */
private fun hostTypeOf(extractedType: String): String =
    extractedType.substringBeforeLast($$"$c") + ";"

@Suppress("unused")
val restoreExtractedMethodsPatch = patch(
    name = "Restore extracted methods",
    description = $$"Inlines methods hidden in $c<number> helper classes back into the host class, then removes those helper and reflection method-holder classes.",
    default = false,
) {
    var cleanup: ExtractedClassCleanup? = null

    execute {
        cleanup = null
        restoredHostTypes.clear()
        val restoredTypes = LinkedHashSet<String>()
        val methodHolderTypes = LinkedHashSet<String>()

        // ── 1) 还原：把 $c 辅助类的 static 抽离方法搬回主类
        classDefForEach { classDef ->
            if (!nameLooksExtracted(classDef.type)) return@classDefForEach
            val hostType = hostTypeOf(classDef.type)

            val extractedMethod = classDef.methods.singleOrNull { m ->
                AccessFlags.STATIC.isSet(m.accessFlags) && m.implementation != null &&
                    m.parameterTypes.firstOrNull()?.toString() == hostType
            } ?: return@classDefForEach

            val originalHost = classDefByOrNull(hostType) ?: return@classDefForEach
            val hostParams = extractedMethod.parameterTypes.map { it.toString() }.drop(1)

            val originalStub = originalHost.methods.firstOrNull { m ->
                !AccessFlags.STATIC.isSet(m.accessFlags) &&
                m.name == extractedMethod.name &&
                        m.returnType == extractedMethod.returnType &&
                        m.parameterTypes.map { it.toString() } == hostParams &&
                        m.implementation?.instructions?.any { insn ->
                            (insn as? ReferenceInstruction)
                                ?.reference?.toString()?.contains(REFLECT_INVOKE) == true
                        } == true
            } ?: return@classDefForEach

            val hostClass = mutableClassDefByOrNull(hostType) ?: return@classDefForEach
            val stub = hostClass.methods.firstOrNull { it == originalStub ||
                (it.name == originalStub.name && it.returnType == originalStub.returnType &&
                    it.parameterTypes.map { p -> p.toString() } == hostParams)
            } ?: return@classDefForEach

            stub.implementation?.instructions?.forEach { insn ->
                if (insn.opcode == Opcode.SGET_OBJECT) {
                    val ref = (insn as? ReferenceInstruction)?.reference
                    if (ref is FieldReference && ref.type == METHOD_TYPE)
                        methodHolderTypes += ref.definingClass
                }
            }

            val restoredMethod = ImmutableMethod(
                hostClass.type,
                stub.name,
                stub.parameters,
                stub.returnType,
                stub.accessFlags,
                extractedMethod.annotations,
                stub.hiddenApiRestrictions,
                extractedMethod.implementation,
            ).toMutable()

            hostClass.methods.remove(stub)
            hostClass.methods.add(restoredMethod)
            restoredTypes += classDef.type
            restoredHostTypes += hostType
        }

        // 仅删除没有剩余外部引用的辅助类和专用 Method 容器。
        val dedicatedHolders = methodHolderTypes.filterTo(LinkedHashSet()) { type ->
            val holder = classDefByOrNull(type) ?: return@filterTo false
            holder.instanceFields.none() && holder.staticFields.any() &&
                holder.staticFields.all { it.type == METHOD_TYPE } &&
                holder.methods.all { it.name == "<clinit>" }
        }
        cleanup = ExtractedClassCleanup(restoredTypes, dedicatedHolders).also {
            it.removeUnreferenced()
        }
    }

    finalize {
        try {
            cleanup?.let {
                // 其他补丁可能已清除之前阻止删除的引用。
                it.removeUnreferenced()
                it.logResult()
            }
        } finally {
            cleanup = null
            restoredHostTypes.clear()
        }
    }
}
