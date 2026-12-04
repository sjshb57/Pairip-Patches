
package app.patches.pairip.sjshb57

import app.morphe.patcher.patch.deleteResource
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.resourcePatch

private val PAIRIP_ASSET_MAGIC = byteArrayOf(
    0x00, 0x49, 0x41, 0x50, 0x02,
)

private const val SPLITS_RESOURCE = "res/xml/splits0.xml"

/** 检查文件是否具有 Pairip 虚拟化资源的文件头。 */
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

internal val removePairipResourcePatch = resourcePatch(
    description = "Removes Pairip virtualization assets and splits0.xml.",
) {
    execute {
        // 删除具有 IAP 文件头的 assets 文件。
        val pairipAssets = listApkEntries("assets/")
            .filter(::isPairipAsset)

        pairipAssets.forEach(::deleteResource)

        if (SPLITS_RESOURCE in listApkEntries("res/xml/")) {
            deleteResource(SPLITS_RESOURCE)
        }
    }
}