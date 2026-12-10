package app.patches.pairip.sjshb57

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.extensions.InstructionExtensions.removeInstruction
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.removeClasses
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import java.util.logging.Logger

/*
 * Remove pairip protection —— 纯 bytecode patch
 * 还原 Pairip 恢复的字符串，并清理 Pairip 字节码保护。
 *
 * 字符串来源（三种结构可并存）：
 *   A. com.pairip.application.Application
 *   B. com.pairip.StartupLauncher
 *   C. com.aantik.vmrunnerlogger.Object
 *
 * 只扫描以上恢复类，按目标字段类型区分 String 与 Method；Method 占位类由
 * RestoreExtractedMethodsPatch 单独处理。
 *
 * 普通应用类按实际引用修改；虚拟化方法使用最小返回，其余方法保留业务指令。
 * Pairip 类内部调用不逐条改写，确认没有外部类型引用后再整体删除。
 */

private val logger = Logger.getLogger("RemovePairip")

private const val PAIRIP_PREFIX = "Lcom/pairip/"
private const val APPLICATION_CLASS = "Lcom/pairip/application/Application;"
private const val STARTUP_LAUNCHER_CLASS = "Lcom/pairip/StartupLauncher;"
private const val OBJECT_CLASS = "Lcom/aantik/vmrunnerlogger/Object;"
private const val OBJECT_PACKAGE_PREFIX = "Lcom/aantik/vmrunnerlogger/"
private const val VMRUNNER_CLASS = "Lcom/pairip/VMRunner;"
private const val STRING_TYPE = "Ljava/lang/String;"

private val RESTORE_SOURCE_CLASSES = setOf(
    APPLICATION_CLASS,
    STARTUP_LAUNCHER_CLASS,
    OBJECT_CLASS,
)

private val STRING_OPCODES = setOf(
    Opcode.CONST_STRING,
    Opcode.CONST_STRING_JUMBO,
)

private val INVOKE_OPCODES = setOf(
    Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE,
    Opcode.INVOKE_SUPER, Opcode.INVOKE_SUPER_RANGE,
    Opcode.INVOKE_DIRECT, Opcode.INVOKE_DIRECT_RANGE,
    Opcode.INVOKE_STATIC, Opcode.INVOKE_STATIC_RANGE,
    Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE,
)

private val MOVE_RESULT_OPCODES = setOf(
    Opcode.MOVE_RESULT,
    Opcode.MOVE_RESULT_WIDE,
    Opcode.MOVE_RESULT_OBJECT,
)

private val FIELD_GET_OPCODES = setOf(
    Opcode.SGET, Opcode.SGET_WIDE, Opcode.SGET_OBJECT,
    Opcode.SGET_BOOLEAN, Opcode.SGET_BYTE, Opcode.SGET_CHAR, Opcode.SGET_SHORT,
    Opcode.IGET, Opcode.IGET_WIDE, Opcode.IGET_OBJECT,
    Opcode.IGET_BOOLEAN, Opcode.IGET_BYTE, Opcode.IGET_CHAR, Opcode.IGET_SHORT,
)

private val FIELD_PUT_OPCODES = setOf(
    Opcode.SPUT, Opcode.SPUT_WIDE, Opcode.SPUT_OBJECT,
    Opcode.SPUT_BOOLEAN, Opcode.SPUT_BYTE, Opcode.SPUT_CHAR, Opcode.SPUT_SHORT,
    Opcode.IPUT, Opcode.IPUT_WIDE, Opcode.IPUT_OBJECT,
    Opcode.IPUT_BOOLEAN, Opcode.IPUT_BYTE, Opcode.IPUT_CHAR, Opcode.IPUT_SHORT,
)

private fun String.toSmaliLiteral(): String = buildString {
    for (c in this@toSmaliLiteral) when (c) {
        '\\' -> append("\\\\")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> append(c)
    }
}

private fun com.android.tools.smali.dexlib2.iface.Method.isOnlyReturnVoid(): Boolean {
    val insns = implementation?.instructions?.toList() ?: return false
    return insns.size == 1 && insns[0].opcode == Opcode.RETURN_VOID
}

private fun methodKey(method: com.android.tools.smali.dexlib2.iface.Method): String =
    "${method.name}(${method.parameterTypes.joinToString("") { it.toString() }})${method.returnType}"

/** 按返回类型生成最小返回指令，保持与原版 VMRunner 清理逻辑一致。 */
private fun minimalReturnFor(returnType: String): String = when (returnType) {
    "V" -> "return-void"
    "Z", "B", "C", "S", "I", "F" -> "const/4 v0, 0x0\nreturn v0"
    "J", "D" -> "const-wide/16 v0, 0x0\nreturn-wide v0"
    else -> "const/4 v0, 0x0\nreturn-object v0"
}

/** 从指定恢复类提取 String 字段；Method 字段不参与映射。 */
private fun collectStringRestores():
    Pair<Map<String, String>, Set<String>> {
    val values = LinkedHashMap<String, String>()
    val holders = LinkedHashSet<String>()

    classDefForEach { classDef ->
        if (classDef.type !in RESTORE_SOURCE_CLASSES) return@classDefForEach

        classDef.methods.forEach { method ->
            val insns = method.instructionsOrNull?.toList() ?: return@forEach
            insns.forEachIndexed { index, insn ->
                if (insn.opcode !in STRING_OPCODES || index + 1 >= insns.size)
                    return@forEachIndexed

                val stringRef = (insn as? ReferenceInstruction)?.reference as? StringReference
                    ?: return@forEachIndexed
                val write = insns[index + 1]
                if (write.opcode != Opcode.SPUT_OBJECT) return@forEachIndexed
                val valueRegister = (insn as? OneRegisterInstruction)?.registerA
                    ?: return@forEachIndexed
                val targetRegister = (write as? OneRegisterInstruction)?.registerA
                    ?: return@forEachIndexed
                if (valueRegister != targetRegister) return@forEachIndexed

                val field = (write as? ReferenceInstruction)?.reference as? FieldReference
                    ?: return@forEachIndexed
                if (field.type != STRING_TYPE) return@forEachIndexed

                val key = field.toString()
                val oldValue = values.putIfAbsent(key, stringRef.string)
                if (oldValue != null && oldValue != stringRef.string) {
                    throw IllegalStateException("Conflicting Pairip string values for $key")
                }
                holders += field.definingClass
            }
        }
    }

    return values to holders
}

/** 将已知 String 字段的 sget-object 使用点还原为 const-string。 */
private fun restoreStringUses(
    stringMap: Map<String, String>,
    holderTypes: Set<String>,
) {
    if (stringMap.isEmpty()) return

    classDefForEach { classDef ->
        if (classDef.type.startsWith(PAIRIP_PREFIX) ||
            classDef.type.startsWith(OBJECT_PACKAGE_PREFIX) ||
            classDef.type in RESTORE_SOURCE_CLASSES ||
            classDef.type in holderTypes
        ) return@classDefForEach

        classDef.methods.forEach methods@{ method ->
            val insns = method.instructionsOrNull?.toList() ?: return@methods
            val edits = ArrayList<Triple<Int, Int, String>>()

            insns.forEachIndexed { index, insn ->
                if (insn.opcode != Opcode.SGET_OBJECT || index == 0) return@forEachIndexed
                val field = (insn as? ReferenceInstruction)?.reference as? FieldReference
                    ?: return@forEachIndexed
                val value = stringMap[field.toString()] ?: return@forEachIndexed
                val previous = insns[index - 1]
                if (previous.opcode != Opcode.CONST_4 && previous.opcode != Opcode.CONST_16)
                    return@forEachIndexed

                val register = (insn as OneRegisterInstruction).registerA
                if ((previous as? OneRegisterInstruction)?.registerA != register)
                    return@forEachIndexed
                edits += Triple(
                    index - 1,
                    index,
                    "const-string/jumbo v$register, \"${value.toSmaliLiteral()}\"",
                )
            }

            if (edits.isEmpty()) return@methods
            val mutableClass = mutableClassDefByOrNull(classDef.type) ?: return@methods
            val mutableMethod = mutableClass.methods.firstOrNull {
                methodKey(it) == methodKey(method)
            } ?: return@methods

            edits.sortedByDescending { it.second }.forEach { (constIndex, sgetIndex, smali) ->
                mutableMethod.replaceInstruction(sgetIndex, smali)
                mutableMethod.removeInstruction(constIndex)
            }
        }
    }
}

/** 为被移除的非 void 调用结果生成零值；超出可编码寄存器范围时返回 null。 */
private fun defaultResultInstruction(opcode: Opcode, register: Int): String? {
    if (register > 255) return null
    return when (opcode) {
        Opcode.MOVE_RESULT_WIDE -> "const-wide/16 v$register, 0x0"
        Opcode.MOVE_RESULT, Opcode.MOVE_RESULT_OBJECT -> "const/16 v$register, 0x0"
        else -> null
    }
}

/** 清理普通应用类对 Pairip 保护代码的直接方法/字段引用。 */
private fun removeApplicationPairipReferences(
    hasObjectRestore: Boolean,
) {
    classDefForEach { classDef ->
        if (classDef.type.startsWith(PAIRIP_PREFIX) ||
            classDef.type.startsWith(OBJECT_PACKAGE_PREFIX)
        ) return@classDefForEach

        classDef.methods.toList().forEach { method ->
            val insns = method.instructionsOrNull?.toList() ?: return@forEach

            fun mutableMethod() = mutableClassDefByOrNull(classDef.type)?.methods?.firstOrNull {
                methodKey(it) == methodKey(method)
            }

            val hasVirtualizedInvoke = insns.any { insn ->
                if (insn.opcode != Opcode.INVOKE_STATIC &&
                    insn.opcode != Opcode.INVOKE_STATIC_RANGE
                ) return@any false
                val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference
                    ?: return@any false
                val isVmRunnerInvoke = ref.definingClass == VMRUNNER_CLASS
                val isObjectInvoke = hasObjectRestore && ref.definingClass == OBJECT_CLASS &&
                    ref.name == "invoke" && ref.returnType == "Ljava/lang/Object;" &&
                    ref.parameterTypes.map { it.toString() } ==
                    listOf("Ljava/lang/String;", "[Ljava/lang/Object;")
                isVmRunnerInvoke || isObjectInvoke
            }

            if (hasVirtualizedInvoke) {
                val mutable = mutableMethod() ?: return@forEach
                val count = mutable.instructionsOrNull?.count() ?: 0
                mutable.removeInstructions(0, count)
                mutable.addInstructions(0, minimalReturnFor(method.returnType))
                if (mutable.name == "<clinit>" && mutable.isOnlyReturnVoid()) {
                    mutableClassDefByOrNull(classDef.type)?.methods?.remove(mutable)
                }
                return@forEach
            }

            val remove = LinkedHashSet<Int>()
            val replacements = LinkedHashMap<Int, String>()

            insns.forEachIndexed { index, insn ->
                val ref = (insn as? ReferenceInstruction)?.reference ?: return@forEachIndexed

                if (ref is MethodReference &&
                    (ref.definingClass.startsWith(PAIRIP_PREFIX) ||
                        ref.definingClass.startsWith(OBJECT_PACKAGE_PREFIX)) &&
                    insn.opcode in INVOKE_OPCODES
                ) {
                    if (ref.returnType != "V" && index + 1 < insns.size &&
                        insns[index + 1].opcode in MOVE_RESULT_OPCODES
                    ) {
                        val moveResult = insns[index + 1]
                        val register = (moveResult as? OneRegisterInstruction)?.registerA
                            ?: return@forEachIndexed
                        val replacement = defaultResultInstruction(moveResult.opcode, register)
                            ?: return@forEachIndexed
                        replacements[index + 1] = replacement
                    }
                    remove += index
                    return@forEachIndexed
                }

                if (ref is FieldReference &&
                    (ref.definingClass.startsWith(PAIRIP_PREFIX) ||
                        ref.definingClass.startsWith(OBJECT_PACKAGE_PREFIX))) {
                    when (insn.opcode) {
                        in FIELD_GET_OPCODES -> {
                            val register = (insn as? OneRegisterInstruction)?.registerA
                                ?: return@forEachIndexed
                            if (register > 255) return@forEachIndexed
                            replacements[index] = if (ref.type == "J" || ref.type == "D") {
                                "const-wide/16 v$register, 0x0"
                            } else {
                                "const/16 v$register, 0x0"
                            }
                        }
                        in FIELD_PUT_OPCODES -> remove += index
                        else -> Unit
                    }
                }
            }

            if (replacements.isEmpty() && remove.isEmpty()) return@forEach
            val mutable = mutableMethod() ?: return@forEach
            replacements.forEach { (index, smali) -> mutable.replaceInstruction(index, smali) }
            remove.sortedDescending().forEach { index -> mutable.removeInstruction(index) }

            if (mutable.name == "<clinit>" && mutable.isOnlyReturnVoid()) {
                mutableClassDefByOrNull(classDef.type)?.methods?.remove(mutable)
            }
        }
    }
}

/** 检查字符串 holder 是否只承载已恢复的 String 字段。 */
private fun isDedicatedStringHolder(
    type: String,
    mappedFields: Set<String>,
): Boolean {
    val classDef = classDefByOrNull(type) ?: return false
    if (classDef.instanceFields.any()) return false
    if (classDef.staticFields.none()) return false
    if (classDef.staticFields.any { it.type != STRING_TYPE || it.toString() !in mappedFields })
        return false
    return classDef.methods.all { it.name == "<clinit>" }
}

/** 检查其他类是否仍引用目标类型，避免删除后留下悬空引用。 */
internal fun isReferencedOutside(
    type: String,
    ignoredTypes: Set<String>,
    includePairipClasses: Boolean = false,
): Boolean {
    fun String.referencesType(): Boolean = this == type || contains(type)

    var referenced = false
    classDefForEach { classDef ->
        if (referenced || classDef.type == type || classDef.type in ignoredTypes ||
            (!includePairipClasses && classDef.type.startsWith(PAIRIP_PREFIX))
        ) return@classDefForEach

        if (classDef.superclass?.referencesType() == true ||
            classDef.interfaces.any { it.referencesType() } ||
            classDef.annotations.any { it.toString().contains(type) } ||
            classDef.fields.any { field ->
                field.type.referencesType() || field.annotations.any { it.toString().contains(type) } ||
                    field.initialValue?.toString()?.contains(type) == true
            } ||
            classDef.methods.any { method ->
                method.returnType.referencesType() ||
                    method.parameterTypes.any { it.toString().referencesType() } ||
                    method.annotations.any { it.toString().contains(type) } ||
                    method.parameters.any { parameter ->
                        parameter.annotations.any { it.toString().contains(type) }
                    } ||
                    method.implementation?.tryBlocks?.any { tryBlock ->
                        tryBlock.exceptionHandlers.any { handler ->
                            handler.exceptionType?.referencesType() == true
                        }
                    } == true
            }
        ) {
            referenced = true
            return@classDefForEach
        }

        classDef.methods.forEach { method ->
            method.instructionsOrNull?.forEach instructionLoop@{ insn ->
                val match = when (val ref = (insn as? ReferenceInstruction)?.reference) {
                    is FieldReference -> ref.definingClass == type || ref.type.referencesType()
                    is MethodReference -> ref.definingClass == type ||
                        ref.returnType.referencesType() ||
                        ref.parameterTypes.any { it.toString().referencesType() }
                    is TypeReference -> ref.type.referencesType()
                    else -> ref?.toString()?.contains(type) == true
                }
                if (match) {
                    referenced = true
                    return@instructionLoop
                }
            }
        }
    }
    return referenced
}

@Suppress("unused")
val removePairipPatch = patch(
    name = "Remove pairip protection",
    description = "Restores Pairip strings and removes Pairip bytecode protection.",
    default = false,
) {
    dependsOn(
        fixPairipManifestPatch,
        removePairipResourcePatch,
    )

    execute {
        val (stringMap, stringHolderTypes) = collectStringRestores()
        val mappedStringFields = stringMap.keys
        val dedicatedHolders = stringHolderTypes.filterTo(LinkedHashSet()) {
            isDedicatedStringHolder(it, mappedStringFields)
        }

        restoreStringUses(stringMap, dedicatedHolders)

        val objectRestoreClass = classDefByOrNull(OBJECT_CLASS)
        val hasObjectRestore = objectRestoreClass?.methods?.any {
            it.name == "restore" && it.returnType == "V" && it.parameterTypes.isEmpty() &&
                it.implementation != null
        } == true && objectRestoreClass.methods.any {
            it.name == "launch" && it.returnType == "V" && it.parameterTypes.isEmpty() &&
                it.implementation != null
        }

        removeApplicationPairipReferences(hasObjectRestore)

        val pairipTypes = LinkedHashSet<String>()
        val objectPackageTypes = LinkedHashSet<String>()
        classDefForEach { classDef ->
            if (classDef.type.startsWith(PAIRIP_PREFIX)) pairipTypes += classDef.type
            if (classDef.type.startsWith(OBJECT_PACKAGE_PREFIX)) objectPackageTypes += classDef.type
        }

        val canRemoveBoth = pairipTypes.none {
            isReferencedOutside(it, pairipTypes + objectPackageTypes)
        } && objectPackageTypes.none {
            isReferencedOutside(
                it,
                pairipTypes + objectPackageTypes,
                includePairipClasses = true,
            )
        }
        val canRemovePairip = canRemoveBoth || pairipTypes.none {
            isReferencedOutside(it, pairipTypes)
        }
        val canRemoveObjectPackage = canRemoveBoth || objectPackageTypes.none {
            isReferencedOutside(
                it,
                objectPackageTypes,
                includePairipClasses = true,
            )
        }

        val removedRestoreSources = buildSet {
            if (canRemovePairip) addAll(pairipTypes)
            if (canRemoveObjectPackage) addAll(objectPackageTypes)
        }
        val removableHolders = if (canRemovePairip && canRemoveObjectPackage) {
            unreferencedClassSubset(dedicatedHolders, removedRestoreSources)
        } else {
            emptySet()
        }

        val typesToRemove = LinkedHashSet<String>()
        if (canRemovePairip) typesToRemove += pairipTypes
        if (canRemoveObjectPackage) typesToRemove += objectPackageTypes
        typesToRemove += removableHolders

        val constCandidates = LinkedHashSet<String>()
        classDefForEach { classDef ->
            if (classDef.type in typesToRemove) return@classDefForEach
            if (classDef.superclass != "Ljava/lang/Object;") return@classDefForEach
            if (classDef.annotations.any() || classDef.methods.any() || classDef.instanceFields.any())
                return@classDefForEach

            val simpleName = classDef.type.substringAfterLast('/').removeSuffix(";")
            if (simpleName.length < 24 || !simpleName.all { it in 'a'..'z' })
                return@classDefForEach

            val fields = classDef.staticFields.toList()
            if (fields.size < 2) return@classDefForEach
            if (fields.all {
                    it.type == "I" &&
                        AccessFlags.FINAL.isSet(it.accessFlags) &&
                        AccessFlags.STATIC.isSet(it.accessFlags)
                }) constCandidates += classDef.type
        }

        constCandidates.removeAll {
            isReferencedOutside(it, typesToRemove, includePairipClasses = true)
        }

        val removed = removeClasses(typesToRemove)
        val constRemoved = constCandidates.firstOrNull()?.let { removeClasses(it) > 0 } == true

        logger.info(
            "pairip: restored ${stringMap.size} strings, removed $removed classes" +
                if (constRemoved) " + 1 constant class" else "",
        )
        if (!canRemovePairip || !canRemoveObjectPackage) {
            logger.warning("pairip: kept classes that still have external type references")
        }
    }
}
