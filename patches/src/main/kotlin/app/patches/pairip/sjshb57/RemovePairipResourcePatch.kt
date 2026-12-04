package app.patches.pairip.sjshb57

import app.morphe.patcher.patch.deleteResource
import app.morphe.patcher.patch.listApkEntries
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

private val PAIRIP_ASSET_MAGIC = byteArrayOf(0x00, 0x49, 0x41, 0x50, 0x02)
private const val SPLITS_RESOURCE = "res/xml/splits0.xml"

/** 检查文件头，识别 Pairip 虚拟化资源。 */
private fun isPairipAsset(path: String): Boolean {
    val header = ByteArray(PAIRIP_ASSET_MAGIC.size)
    return resourceFile(path).inputStream().use { input ->
        var offset = 0
        while (offset < header.size) {
            val count = input.read(header, offset, header.size - offset)
            if (count <= 0) return@use false
            offset += count
        }
        header.contentEquals(PAIRIP_ASSET_MAGIC)
    }
}

@Suppress("unused")
val removePairipResourcePatch = patch(
    name = "Remove pairip resources",
    description = "Removes Pairip virtualization assets and splits0.xml.",
    default = false,
) {
    execute {
        // 删除具有 IAP 文件头的 assets 文件
        listApkEntries("assets/")
            .filter(::isPairipAsset)
            .forEach(::deleteResource)

        if (SPLITS_RESOURCE in listApkEntries("res/xml/")) {
            deleteResource(SPLITS_RESOURCE)
        }
    }
}