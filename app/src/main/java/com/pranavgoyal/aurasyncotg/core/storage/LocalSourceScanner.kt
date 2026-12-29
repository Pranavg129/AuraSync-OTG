package com.pranavgoyal.aurasyncotg.core.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.pranavgoyal.aurasyncotg.data.model.BackupSettings
import com.pranavgoyal.aurasyncotg.data.model.CustomFolderRule
import com.pranavgoyal.aurasyncotg.data.model.DefaultMediaFolder
import com.pranavgoyal.aurasyncotg.data.model.SourceFileItem
import java.io.File
import java.io.InputStream

/**
 * Scans selected default media folders (DCIM/Camera, Pictures, Movies, Downloads)
 * and user-added custom SAF folders while avoiding duplicates and hidden cache files.
 */
class LocalSourceScanner(private val context: Context) {

    fun scanAllSources(settings: BackupSettings): List<SourceFileItem> {
        val results = LinkedHashMap<String, SourceFileItem>()
        val rootExt = Environment.getExternalStorageDirectory()

        // 1. Default media folders (direct filesystem access when permitted)
        DefaultMediaFolder.entries
            .filter { it.id in settings.enabledDefaultFolders }
            .forEach { preset ->
                val dir = File(rootExt, preset.relativePath)
                if (dir.exists() && dir.isDirectory && dir.canRead()) {
                    scanLocalDirectory(dir, preset.relativePath, results)
                }
            }

        // 2. Custom SAF folders selected by the user
        settings.customFolders.forEach { rule ->
            scanCustomSafFolder(rule, results)
        }

        return results.values.sortedBy { it.relativePath.lowercase() }
    }

    private fun scanLocalDirectory(
        rootDir: File,
        baseRelativeFolder: String,
        results: MutableMap<String, SourceFileItem>
    ) {
        val stack = ArrayDeque<File>()
        stack.add(rootDir)

        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (file in children) {
                if (file.name.startsWith(".") || file.name.equals(".nomedia", ignoreCase = true)) {
                    continue
                }
                if (file.isDirectory) {
                    // Skip Android thumbnail caches
                    if (!file.name.equals(".thumbnails", ignoreCase = true)) {
                        stack.add(file)
                    }
                } else if (file.isFile && file.length() > 0L) {
                    val subPath = file.absolutePath.removePrefix(rootDir.absolutePath).trimStart(File.separatorChar)
                    val relPath = "$baseRelativeFolder/${subPath.replace(File.separatorChar, '/')}"
                    val lastSlash = relPath.lastIndexOf('/')
                    val relFolder = if (lastSlash > 0) relPath.substring(0, lastSlash) else baseRelativeFolder
                    val key = "file:${file.absolutePath}"
                    results.putIfAbsent(
                        key,
                        SourceFileItem(
                            id = key,
                            displayName = file.name,
                            relativeFolder = relFolder,
                            relativePath = relPath,
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            mimeType = guessMimeType(file.name),
                            localPath = file.absolutePath,
                            contentUri = null
                        )
                    )
                }
            }
        }
    }

    private fun scanCustomSafFolder(
        rule: CustomFolderRule,
        results: MutableMap<String, SourceFileItem>
    ) {
        val treeUri = runCatching { Uri.parse(rule.uriString) }.getOrNull() ?: return
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return
        if (!rootDoc.exists() || !rootDoc.isDirectory) return

        val safeBase = "Custom/${sanitizeFolderName(rule.displayName)}"
        val stack = ArrayDeque<Pair<DocumentFile, String>>()
        stack.add(rootDoc to safeBase)

        while (stack.isNotEmpty()) {
            val (dir, relFolder) = stack.removeLast()
            val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
            for (child in children) {
                val name = child.name ?: continue
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (!name.equals(".thumbnails", ignoreCase = true)) {
                        stack.add(child to "$relFolder/$name")
                    }
                } else if (child.isFile && child.length() > 0L) {
                    val relPath = "$relFolder/$name"
                    val key = "uri:${child.uri}"
                    results.putIfAbsent(
                        key,
                        SourceFileItem(
                            id = key,
                            displayName = name,
                            relativeFolder = relFolder,
                            relativePath = relPath,
                            sizeBytes = child.length(),
                            lastModifiedMs = child.lastModified(),
                            mimeType = child.type ?: guessMimeType(name),
                            localPath = null,
                            contentUri = child.uri.toString()
                        )
                    )
                }
            }
        }
    }

    fun openInputStream(item: SourceFileItem): InputStream? {
        return when {
            item.localPath != null -> File(item.localPath).takeIf { it.exists() }?.inputStream()
            item.contentUri != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUri))
            else -> null
        }
    }

    fun deleteSourceFile(item: SourceFileItem): Boolean {
        return when {
            item.localPath != null -> runCatching { File(item.localPath).delete() }.getOrDefault(false)
            item.contentUri != null -> runCatching {
                DocumentFile.fromSingleUri(context, Uri.parse(item.contentUri))?.delete() == true
            }.getOrDefault(false)
            else -> false
        }
    }

    private fun sanitizeFolderName(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifEmpty { "Folder" }
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return if (ext.isNotEmpty()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        } else {
            "application/octet-stream"
        }
    }
}
