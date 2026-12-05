package app.patches.pairip.sjshb57

import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import java.util.logging.Logger

/*
 * 清除所有类的调试信息：.source（源文件名）和 .line（行号等 debug items）。
 * 可选补丁，默认不启用（default = false）。
 *
 * 清除方式（均为就地修改，不重建指令，不会破坏跳转/switch/try）：
 *   .source → MutableClass.setSourceFile(null)
 *   .line   → 遍历方法 implementation 的每条指令，clear 其所在 MethodLocation 的 debugItems
 *             （debugItems 含行号/局部变量等纯调试数据，对运行无影响）
 *
 * 注意：清 debug 要遍历并修改几乎所有类，会让打补丁变慢，并使 STRIP_FAST
 * 失去只重写少量变更类的优势；但不需要切换到 FULL 模式。
 */

private val logger = Logger.getLogger("StripDebugInfo")

@Suppress("unused")
val stripDebugInfoPatch = patch(
    name = "Strip debug info",
    description = "Removes .line (line numbers) and .source (source file name) debug data from every class. Optional, disabled by default.",
    default = false,
) {
    execute {
        var sourceCleared = 0
        var lineCleared = 0

        classDefForEach { classDef ->
            val hasSource = classDef.sourceFile != null
            val needMutable = hasSource || classDef.methods.any { m ->
                m.implementation?.debugItems?.any() == true
            }
            if (!needMutable) return@classDefForEach

            val mutableClass = mutableClassDefByOrNull(classDef.type) ?: return@classDefForEach

            if (hasSource) {
                mutableClass.setSourceFile(null)
                sourceCleared++
            }

            mutableClass.methods.forEach { method ->
                val impl = method.implementation ?: return@forEach
                var cleared = false
                impl.instructions.forEach { insn ->
                    val items = insn.location.debugItems
                    if (items.isNotEmpty()) {
                        items.clear()
                        cleared = true
                    }
                }
                if (cleared) lineCleared++
            }
        }

        logger.info("stripped .source from $sourceCleared classes, .line from $lineCleared methods")
    }
}
