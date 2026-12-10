package app.patches.pairip.sjshb57

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.xml.XmlElement
import java.util.logging.Logger

/*
 * Fix pairip manifest —— Remove pairip protection 的配套 resource patch（无名，作为依赖自动启用）
 *
 * 问题：
 *   pairip 会把 <application android:name> 改成自己的壳 com.pairip.application.Application，
 *   该壳类继承自应用原本的 Application（例如 ws.stash.app.StashApplication）。
 *   Remove pairip protection 会真删除所有 Lcom/pairip/ 类，但 AndroidManifest.xml 里仍然引用
 *   com.pairip.application.Application → 启动时 ClassNotFoundException，安装后立即闪退。
 *   同理，残留的 com.pairip.licensecheck.LicenseActivity 等组件也指向已被删除的类。
 *
 * 修复：
 *   1. bytecode 阶段（Remove pairip protection 删除类之前）记录壳 Application 的父类
 *      → resolveOriginalApplication()
 *   2. 本 patch 的 finalize 阶段（所有 execute 之后）改写 manifest：
 *      · application android:name = 原 Application；若原父类就是 android.app.Application，则删除该属性
 *      · 删除所有指向 com.pairip.* 的四大组件 / activity-alias
 *      · 其它 <application> 属性（如 appComponentFactory）若指向 com.pairip.* 也一并删除
 */

private val logger = Logger.getLogger("FixPairipManifest")

private const val PAIRIP_JAVA_PREFIX = "com.pairip."
private const val ANDROID_APPLICATION = "Landroid/app/Application;"

private val COMPONENT_TAGS = listOf("activity", "activity-alias", "service", "receiver", "provider")

/** 原 Application 的 DEX 类型；默认 Application 用 ANDROID_APPLICATION 表示。 */
@Volatile
private var originalApplicationType: String? = null

private fun dexTypeToJava(type: String) = type.removePrefix("L").removeSuffix(";").replace('/', '.')

private fun resolveClassName(name: String, packageName: String): String = when {
    name.startsWith(".") -> packageName + name
    !name.contains('.') -> "$packageName.$name"
    else -> name
}

/** 在 Pairip 壳类删除前解析原 Application；壳类缺失时仅接受唯一候选。 */
internal fun resolveOriginalApplication(shellType: String) {
    originalApplicationType = null

    classDefByOrNull(shellType)?.let { shell ->
        val superType = shell.superclass ?: ANDROID_APPLICATION
        originalApplicationType = superType
        logger.info("pairip: shell application super = $superType")
        return
    }

    val superOf = HashMap<String, String>()
    classDefForEach { classDef ->
        if (classDef.type.startsWith("Lcom/pairip/")) return@classDefForEach
        classDef.superclass?.let { superOf[classDef.type] = it }
    }

    fun isApplicationSubclass(type: String): Boolean {
        var current: String? = superOf[type]
        var depth = 0
        while (current != null && depth++ < 32) {
            if (current == ANDROID_APPLICATION) return true
            current = superOf[current]
        }
        return false
    }

    val appClasses = superOf.keys.filter(::isApplicationSubclass).toSet()
    val parents = appClasses.mapNotNullTo(HashSet()) { superOf[it] }
    val leaves = appClasses.filter { it !in parents }

    originalApplicationType = when (leaves.size) {
        0 -> ANDROID_APPLICATION
        1 -> leaves.single()
        else -> null.also {
            logger.warning("pairip: shell application missing and multiple candidates found: $leaves")
        }
    }
    logger.info("pairip: shell application missing, fallback resolved = $originalApplicationType")
}

private val resolveOriginalApplicationPatch = patch {
    execute {
        resolveOriginalApplication("Lcom/pairip/application/Application;")
    }
}

@Suppress("unused")
val fixPairipManifestPatch = patch(
    name = "Fix pairip manifest",
    description = "Restores the original Application and removes manifest entries that reference Pairip classes.",
    default = false,
) {
    dependsOn(resolveOriginalApplicationPatch)
    execute {
        // Manifest 在 finalize 中统一修改。
    }

    finalize {
        try {
            resourceXml("AndroidManifest.xml").use { xml ->
                val root = xml.root
                val packageName = root.attribute("package") ?: ""
                val application = root.children("application").firstOrNull() ?: run {
                    originalApplicationType = null
                    return@use
                }

                fun XmlElement.isPairipAttr(attr: String): Boolean {
                    val v = attribute(attr) ?: return false
                    return v.isNotEmpty() && resolveClassName(v, packageName).startsWith(PAIRIP_JAVA_PREFIX)
                }

                if (application.isPairipAttr("android:name")) {
                    val original = originalApplicationType ?: throw PatchException(
                        "AndroidManifest.xml uses pairip application " +
                            "\"${application.attribute("android:name")}\" but the original Application " +
                            "class could not be determined.",
                    )
                    if (original == ANDROID_APPLICATION || original.startsWith("Lcom/pairip/")) {
                        application.removeAttribute("android:name")
                        logger.info("pairip: manifest application name removed (default android.app.Application)")
                    } else {
                        val javaName = dexTypeToJava(original)
                        application.setAttribute("android:name", javaName)
                        logger.info("pairip: manifest application name -> $javaName")
                    }
                }

                listOf("android:appComponentFactory", "android:backupAgent").forEach { attr ->
                    if (application.isPairipAttr(attr)) {
                        logger.info("pairip: manifest removed $attr=${application.attribute(attr)}")
                        application.removeAttribute(attr)
                    }
                }

                COMPONENT_TAGS.forEach { tag ->
                    xml.elements(tag).toList()
                        .filter { it.isPairipAttr("android:name") || it.isPairipAttr("android:targetActivity") }
                        .forEach { element ->
                            logger.info("pairip: manifest removed <$tag ${element.attribute("android:name")}>")
                            element.remove()
                        }
                }
            }
        } finally {
            originalApplicationType = null
        }
    }
}
