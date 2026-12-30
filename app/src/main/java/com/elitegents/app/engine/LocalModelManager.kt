package com.elitegents.app.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

data class LocalModelInfo(
    val name: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val format: String
) {
    val sizeLabel: String
        get() {
            val mb = sizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1024.0) String.format("%.2f GB", mb / 1024.0)
            else String.format("%.1f MB", mb)
        }
}

class LocalModelManager(private val context: Context) {

    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { mkdirs() }

    fun listInstalledModels(): List<LocalModelInfo> {
        return modelsDir.listFiles()
            ?.filter { it.isFile && isSupportedExtension(it.extension) }
            ?.sortedBy { it.name.lowercase() }
            ?.map {
                LocalModelInfo(
                    name = it.name,
                    absolutePath = it.absolutePath,
                    sizeBytes = it.length(),
                    format = it.extension.uppercase()
                )
            }
            .orEmpty()
    }

    fun importModelFromUri(uri: Uri): Result<LocalModelInfo> = runCatching {
        val displayName = resolveDisplayName(uri) ?: "local_model.task"
        val ext = displayName.substringAfterLast('.', "").lowercase()
        require(isSupportedExtension(ext)) {
            "Unsupported model format '.$ext'. Import a .task, .bin, or .gguf file."
        }
        val destFile = File(modelsDir, displayName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: error("Unable to open selected model file.")

        LocalModelInfo(
            name = destFile.name,
            absolutePath = destFile.absolutePath,
            sizeBytes = destFile.length(),
            format = ext.uppercase()
        )
    }

    fun deleteModel(path: String): Boolean {
        val file = File(path)
        return file.exists() && file.parentFile?.absolutePath == modelsDir.absolutePath && file.delete()
    }

    private fun isSupportedExtension(ext: String): Boolean {
        return ext.lowercase() in setOf("task", "bin", "gguf")
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }
}
