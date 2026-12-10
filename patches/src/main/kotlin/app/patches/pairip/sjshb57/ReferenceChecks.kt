package app.patches.pairip.sjshb57

import app.morphe.patcher.patch.classDefForEach
import com.android.tools.smali.dexlib2.iface.BasicAnnotation
import com.android.tools.smali.dexlib2.iface.instruction.DualReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.CallSiteReference
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodHandleReference
import com.android.tools.smali.dexlib2.iface.reference.MethodProtoReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.Reference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import com.android.tools.smali.dexlib2.iface.value.AnnotationEncodedValue
import com.android.tools.smali.dexlib2.iface.value.ArrayEncodedValue
import com.android.tools.smali.dexlib2.iface.value.EncodedValue
import com.android.tools.smali.dexlib2.iface.value.EnumEncodedValue
import com.android.tools.smali.dexlib2.iface.value.FieldEncodedValue
import com.android.tools.smali.dexlib2.iface.value.MethodEncodedValue
import com.android.tools.smali.dexlib2.iface.value.MethodHandleEncodedValue
import com.android.tools.smali.dexlib2.iface.value.MethodTypeEncodedValue
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue
import com.android.tools.smali.dexlib2.iface.value.TypeEncodedValue

/** 一次遍历建立候选类型的反向引用索引。 */
internal fun classReferenceIndex(candidates: Set<String>): ClassReferenceIndex {
    val incoming = HashMap<String, MutableSet<String>>()
    if (candidates.isEmpty()) return ClassReferenceIndex(incoming)

    val javaNames = candidates.associateBy { it.removePrefix("L").removeSuffix(";").replace('/', '.') }
    fun record(source: String, target: String) {
        val type = target.trimStart('[')
        if (type != source && type in candidates) {
            incoming.getOrPut(type) { HashSet() }.add(source)
        }
    }
    scanReferences(
        onType = ::record,
        onString = { source, value ->
            javaNames[value]?.let { record(source, it) }
            // 保守保留字符串中以描述符形式引用的候选类型。
            var start = value.indexOf('L')
            while (start >= 0) {
                val end = value.indexOf(';', start + 1)
                if (end < 0) break
                record(source, value.substring(start, end + 1))
                start = value.indexOf('L', start + 1)
            }
        },
    )
    return ClassReferenceIndex(incoming)
}

/** 查找仍存在于静态 DEX 引用中的候选方法。 */
internal fun referencedMethods(candidates: Set<MethodReference>): Set<MethodReference> {
    if (candidates.isEmpty()) return emptySet()
    val referenced = HashSet<MethodReference>()
    scanReferences(onMethod = { _, method ->
        if (method in candidates) referenced += method
    })
    return referenced
}

private fun scanReferences(
    onType: (String, String) -> Unit = { _, _ -> },
    onMethod: (String, MethodReference) -> Unit = { _, _ -> },
    onString: (String, String) -> Unit = { _, _ -> },
) {
    classDefForEach { classDef ->
        val source = classDef.type
        val visitor = ReferenceVisitor(
            type = { onType(source, it) },
            method = { onMethod(source, it) },
            text = { onString(source, it) },
        )

        classDef.superclass?.let(visitor.type)
        classDef.interfaces.forEach(visitor.type)
        classDef.annotations.forEach(visitor::annotation)
        classDef.fields.forEach { field ->
            visitor.type(field.type)
            field.annotations.forEach(visitor::annotation)
            field.initialValue?.let(visitor::encoded)
        }
        classDef.methods.forEach { method ->
            visitor.type(method.returnType)
            method.parameterTypes.forEach { visitor.type(it.toString()) }
            method.annotations.forEach(visitor::annotation)
            method.parameters.forEach { parameter ->
                parameter.annotations.forEach(visitor::annotation)
            }
            method.implementation?.let { implementation ->
                implementation.tryBlocks.forEach { block ->
                    block.exceptionHandlers.forEach { handler ->
                        handler.exceptionType?.let(visitor.type)
                    }
                }
                implementation.instructions.forEach { instruction ->
                    if (instruction is ReferenceInstruction) visitor.reference(instruction.reference)
                    if (instruction is DualReferenceInstruction) visitor.reference(instruction.reference2)
                }
            }
        }
    }
}

private class ReferenceVisitor(
    val type: (String) -> Unit,
    private val method: (MethodReference) -> Unit,
    private val text: (String) -> Unit,
) {
    fun reference(ref: Reference) {
        when (ref) {
            is TypeReference -> type(ref.type)
            is FieldReference -> {
                type(ref.definingClass)
                type(ref.type)
            }
            is MethodReference -> {
                method(ref)
                type(ref.definingClass)
                type(ref.returnType)
                ref.parameterTypes.forEach { type(it.toString()) }
            }
            is MethodProtoReference -> {
                type(ref.returnType)
                ref.parameterTypes.forEach { type(it.toString()) }
            }
            is MethodHandleReference -> reference(ref.memberReference)
            is CallSiteReference -> {
                reference(ref.methodHandle)
                reference(ref.methodProto)
                ref.extraArguments.forEach(::encoded)
            }
            is StringReference -> text(ref.string)
        }
    }

    fun annotation(value: BasicAnnotation) {
        type(value.type)
        value.elements.forEach { encoded(it.value) }
    }

    fun encoded(value: EncodedValue) {
        when (value) {
            is TypeEncodedValue -> type(value.value)
            is FieldEncodedValue -> reference(value.value)
            is EnumEncodedValue -> reference(value.value)
            is MethodEncodedValue -> reference(value.value)
            is MethodTypeEncodedValue -> reference(value.value)
            is MethodHandleEncodedValue -> reference(value.value)
            is StringEncodedValue -> text(value.value)
            is AnnotationEncodedValue -> annotation(value)
            is ArrayEncodedValue -> value.value.forEach(::encoded)
        }
    }
}
