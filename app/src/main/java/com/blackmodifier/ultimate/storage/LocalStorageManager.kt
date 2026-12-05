package com.blackmodifier.ultimate.storage

import android.content.Context
import android.net.Uri
import com.blackmodifier.ultimate.engine.FileAnalysisEngine
import com.blackmodifier.ultimate.model.BackupRecord
import com.blackmodifier.ultimate.model.ModificationRecord
import java.io.File
import java.util.UUID

class LocalStorageManager(private val context: Context) {

    private val backupsDir: File by lazy {
        File(context.filesDir, "backups").apply { mkdirs() }
    }

    private val reportsDir: File by lazy {
        File(context.filesDir, "reports").apply { mkdirs() }
    }

    fun createBackup(fileName: String, uriString: String, bytes: ByteArray): BackupRecord {
        val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val out = File(backupsDir, "${System.currentTimeMillis()}_${safe}.bak")
        out.writeBytes(bytes)
        return BackupRecord(
            id = UUID.randomUUID().toString(),
            originalFileName = fileName,
            originalUriString = uriString,
            backupFilePath = out.absolutePath,
            sizeBytes = bytes.size.toLong(),
            sha256Hex = FileAnalysisEngine.sha256(bytes),
            createdAt = System.currentTimeMillis()
        )
    }

    fun restoreBackup(backup: BackupRecord, targetUri: Uri): Boolean {
        val file = File(backup.backupFilePath)
        if (!file.exists()) return false
        return try {
            val data = file.readBytes()
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { it.write(data) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun writeBytes(targetUri: Uri, data: ByteArray): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { it.write(data) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun saveReport(baseName: String, markdown: String): File {
        val safe = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val out = File(reportsDir, "${safe}_${System.currentTimeMillis()}.md")
        out.writeText(markdown, Charsets.UTF_8)
        return out
    }

    fun buildModificationRecord(
        fileName: String,
        uriString: String,
        backupId: String?,
        beforeText: String,
        afterText: String
    ): ModificationRecord {
        val bLines = beforeText.lines()
        val aLines = afterText.lines()
        val beforeDiff = mutableListOf<String>()
        val afterDiff = mutableListOf<String>()
        for (i in 0 until maxOf(bLines.size, aLines.size)) {
            val b = bLines.getOrNull(i)
            val a = aLines.getOrNull(i)
            if (b != a) {
                if (b != null) beforeDiff.add("L${i + 1}: $b")
                if (a != null) afterDiff.add("L${i + 1}: $a")
            }
            if (beforeDiff.size >= 12) break
        }
        return ModificationRecord(
            id = UUID.randomUUID().toString(),
            fileName = fileName,
            targetUriString = uriString,
            backupId = backupId,
            summary = "Edited $fileName",
            diffBefore = beforeDiff.joinToString("\n").ifEmpty { "(unchanged)" },
            diffAfter = afterDiff.joinToString("\n").ifEmpty { "(unchanged)" },
            timestamp = System.currentTimeMillis()
        )
    }
}
