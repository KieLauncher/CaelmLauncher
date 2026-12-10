package com.caelm.launcher

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

enum class AssetCategory(val folderName: String, val disabledFolderName: String) {
    MODS("mods", "mods_disabled"),
    TEXTURE_PACKS("resourcepacks", "resourcepacks_disabled"),
    SHADERS("shaderpacks", "shaderpacks_disabled")
}

data class CaelmAsset(
    val name: String,
    val file: File,
    val category: AssetCategory,
    val isEnabled: Boolean,
    val sizeKb: Long
)

class CaelmAssetManager(private val context: Context) {

    fun getRootGameDir(): File =
        File(context.getExternalFilesDir(null), "caelm_26_3").apply { mkdirs() }

    fun categoryDir(category: AssetCategory, enabled: Boolean): File {
        val folder = if (enabled) category.folderName else category.disabledFolderName
        return File(getRootGameDir(), folder).apply { mkdirs() }
    }

    fun listAssets(category: AssetCategory): List<CaelmAsset> {
        val result = mutableListOf<CaelmAsset>()

        categoryDir(category, enabled = true).listFiles()?.forEach { file ->
            if (file.isFile && isValidExtension(category, file.name)) {
                result.add(
                    CaelmAsset(
                        name = file.name,
                        file = file,
                        category = category,
                        isEnabled = true,
                        sizeKb = (file.length() / 1024L).coerceAtLeast(1L)
                    )
                )
            }
        }

        categoryDir(category, enabled = false).listFiles()?.forEach { file ->
            if (file.isFile && isValidExtension(category, file.name)) {
                result.add(
                    CaelmAsset(
                        name = file.name,
                        file = file,
                        category = category,
                        isEnabled = false,
                        sizeKb = (file.length() / 1024L).coerceAtLeast(1L)
                    )
                )
            }
        }

        return result.sortedBy { it.name.lowercase() }
    }

    fun toggleAsset(asset: CaelmAsset): Boolean {
        val targetDir = categoryDir(asset.category, enabled = !asset.isEnabled)
        val targetFile = File(targetDir, asset.file.name)
        return asset.file.renameTo(targetFile)
    }

    fun deleteAsset(asset: CaelmAsset): Boolean = asset.file.delete()

    fun importAsset(uri: Uri, category: AssetCategory): Boolean {
        val displayName = resolveFileName(uri) ?: return false
        if (!isValidExtension(category, displayName)) return false

        val dest = File(categoryDir(category, enabled = true), displayName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return dest.exists() && dest.length() > 0L
    }

    private fun isValidExtension(category: AssetCategory, name: String): Boolean {
        val lower = name.lowercase()
        return when (category) {
            AssetCategory.MODS -> lower.endsWith(".hmod") || lower.endsWith(".hnmod")
            AssetCategory.TEXTURE_PACKS -> lower.endsWith(".zip") || lower.endsWith(".mcpack")
            AssetCategory.SHADERS -> lower.endsWith(".zip") || lower.endsWith(".glsl") || lower.endsWith(".txt")
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.path?.substringAfterLast('/')
    }
}
