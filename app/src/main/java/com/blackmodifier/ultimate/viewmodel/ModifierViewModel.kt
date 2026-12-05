package com.blackmodifier.ultimate.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blackmodifier.ultimate.engine.FileAnalysisEngine
import com.blackmodifier.ultimate.model.AnalysisSessionLog
import com.blackmodifier.ultimate.model.ApkAnalysisReport
import com.blackmodifier.ultimate.model.AppLanguage
import com.blackmodifier.ultimate.model.AppRoute
import com.blackmodifier.ultimate.model.BackupRecord
import com.blackmodifier.ultimate.model.DiscoveredValue
import com.blackmodifier.ultimate.model.ModificationRecord
import com.blackmodifier.ultimate.model.ScannedFileEntry
import com.blackmodifier.ultimate.storage.LocalStorageManager
import java.io.ByteArrayInputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ModifierUiState(
    val currentRoute: AppRoute = AppRoute.DASHBOARD,
    val language: AppLanguage = AppLanguage.AR,
    val autoBackup: Boolean = true,
    val overwriteWarning: Boolean = true,
    val files: List<ScannedFileEntry> = emptyList(),
    val selectedFile: ScannedFileEntry? = null,
    val selectedBytes: ByteArray = ByteArray(0),
    val editorText: String = "",
    val originalText: String = "",
    val discoveredValues: List<DiscoveredValue> = emptyList(),
    val apkReport: ApkAnalysisReport? = null,
    val backups: List<BackupRecord> = emptyList(),
    val history: List<ModificationRecord> = emptyList(),
    val logs: List<AnalysisSessionLog> = emptyList(),
    val searchQuery: String = "",
    val extFilter: String = "ALL",
    val status: String? = null,
    val busy: Boolean = false
)

class ModifierViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = LocalStorageManager(app.applicationContext)

    var uiState by mutableStateOf(ModifierUiState())
        private set

    fun navigate(route: AppRoute) { uiState = uiState.copy(currentRoute = route) }
    fun setLanguage(lang: AppLanguage) { uiState = uiState.copy(language = lang) }
    fun setAutoBackup(v: Boolean) { uiState = uiState.copy(autoBackup = v) }
    fun setOverwriteWarning(v: Boolean) { uiState = uiState.copy(overwriteWarning = v) }
    fun setSearchQuery(q: String) { uiState = uiState.copy(searchQuery = q) }
    fun setExtFilter(ext: String) { uiState = uiState.copy(extFilter = ext) }
    fun clearStatus() { uiState = uiState.copy(status = null) }
    fun updateEditorText(t: String) { uiState = uiState.copy(editorText = t) }

    fun onFilesPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            uiState = uiState.copy(busy = true)
            val ctx = getApplication<Application>().applicationContext
            val parsed = withContext(Dispatchers.IO) {
                uris.map { FileAnalysisEngine.queryFileMetadata(ctx, it) }
            }
            val merged = (parsed + uiState.files).distinctBy { it.uriString }
            uiState = uiState.copy(files = merged, busy = false, status = "Loaded ${parsed.size} file(s)")
            parsed.firstOrNull()?.let { analyzeFile(it) }
        }
    }

    fun analyzeFile(entry: ScannedFileEntry) {
        viewModelScope.launch {
            uiState = uiState.copy(busy = true, selectedFile = entry)
            val ctx = getApplication<Application>().applicationContext
            val uri = Uri.parse(entry.uriString)
            val bytes = withContext(Dispatchers.IO) {
                FileAnalysisEngine.readBytesSafely(ctx, uri) ?: ByteArray(0)
            }
            val text = withContext(Dispatchers.IO) { String(bytes, Charsets.UTF_8) }
            val vals = withContext(Dispatchers.IO) {
                FileAnalysisEngine.scanValuesInBytes(entry.displayName, entry.uriString, entry.extension, bytes, uiState.searchQuery)
            }
            val rep = withContext(Dispatchers.IO) {
                if (entry.extension in setOf("apk", "zip", "obb") && bytes.isNotEmpty()) {
                    try { FileAnalysisEngine.analyzeArchiveEntries(entry.displayName, ByteArrayInputStream(bytes)) } catch (_: Exception) { null }
                } else null
            }
            val updatedEntry = entry.copy(lastAnalyzedAt = System.currentTimeMillis())
            val updatedList = uiState.files.map { if (it.uriString == entry.uriString) updatedEntry else it }
            val log = AnalysisSessionLog(UUID.randomUUID().toString(), entry.displayName, entry.extension, vals.size, System.currentTimeMillis())
            uiState = uiState.copy(
                files = updatedList,
                selectedFile = updatedEntry,
                selectedBytes = bytes,
                editorText = text,
                originalText = text,
                discoveredValues = (vals + uiState.discoveredValues).distinctBy { "${it.fileName}:${it.locationHint}:${it.rawValue}" },
                apkReport = rep ?: uiState.apkReport,
                logs = listOf(log) + uiState.logs,
                busy = false,
                status = "Analyzed ${entry.displayName} (${vals.size} candidates)"
            )
        }
    }

    fun scanAllFiles() {
        viewModelScope.launch {
            uiState = uiState.copy(busy = true)
            val ctx = getApplication<Application>().applicationContext
            val all = withContext(Dispatchers.IO) {
                val out = mutableListOf<DiscoveredValue>()
                for (f in uiState.files) {
                    val b = FileAnalysisEngine.readBytesSafely(ctx, Uri.parse(f.uriString)) ?: continue
                    out.addAll(FileAnalysisEngine.scanValuesInBytes(f.displayName, f.uriString, f.extension, b, uiState.searchQuery))
                }
                out.distinctBy { "${it.fileName}:${it.locationHint}:${it.rawValue}" }
            }
            uiState = uiState.copy(discoveredValues = all, busy = false, status = "Found ${all.size} candidate values")
        }
    }

    fun quickReplace(target: DiscoveredValue, replacement: String) {
        val (updated, ok) = FileAnalysisEngine.replaceFirstValue(uiState.editorText, target.rawValue, replacement)
        uiState = uiState.copy(
            editorText = if (ok) updated else uiState.editorText,
            currentRoute = AppRoute.EDITOR,
            status = if (ok) "Updated value in editor buffer" else "Opened editor"
        )
    }

    fun saveEditorFile() {
        val file = uiState.selectedFile ?: return
        viewModelScope.launch {
            uiState = uiState.copy(busy = true)
            val uri = Uri.parse(file.uriString)
            val before = uiState.originalText
            val after = uiState.editorText
            val afterBytes = after.toByteArray(Charsets.UTF_8)
            val bak = withContext(Dispatchers.IO) {
                if (uiState.autoBackup && uiState.selectedBytes.isNotEmpty()) {
                    storage.createBackup(file.displayName, file.uriString, uiState.selectedBytes)
                } else null
            }
            val saved = withContext(Dispatchers.IO) { storage.writeBytes(uri, afterBytes) }
            if (saved) {
                val rec = storage.buildModificationRecord(file.displayName, file.uriString, bak?.id, before, after)
                uiState = uiState.copy(
                    selectedBytes = afterBytes,
                    originalText = after,
                    backups = if (bak != null) listOf(bak) + uiState.backups else uiState.backups,
                    history = listOf(rec) + uiState.history,
                    busy = false,
                    status = "Saved ${file.displayName}"
                )
            } else {
                uiState = uiState.copy(busy = false, status = "Write failed; check SAF permissions")
            }
        }
    }

    fun restoreBackup(bak: BackupRecord) {
        viewModelScope.launch {
            uiState = uiState.copy(busy = true)
            val ok = withContext(Dispatchers.IO) { storage.restoreBackup(bak, Uri.parse(bak.originalUriString)) }
            if (ok) {
                val bytes = withContext(Dispatchers.IO) {
                    FileAnalysisEngine.readBytesSafely(getApplication<Application>().applicationContext, Uri.parse(bak.originalUriString)) ?: ByteArray(0)
                }
                val text = String(bytes, Charsets.UTF_8)
                uiState = uiState.copy(selectedBytes = bytes, editorText = text, originalText = text, busy = false, status = "Restored ${bak.originalFileName}")
            } else {
                uiState = uiState.copy(busy = false, status = "Restore failed")
            }
        }
    }

    fun revertRecord(rec: ModificationRecord) {
        val bak = uiState.backups.firstOrNull { it.id == rec.backupId }
        if (bak != null) {
            restoreBackup(bak)
            uiState = uiState.copy(history = uiState.history.map { if (it.id == rec.id) it.copy(reverted = true) else it })
        } else {
            uiState = uiState.copy(editorText = uiState.originalText, status = "Reverted editor text")
        }
    }

    fun exportReport() {
        viewModelScope.launch {
            val md = FileAnalysisEngine.generateMarkdownReport(
                fileName = uiState.selectedFile?.displayName ?: "report",
                values = uiState.discoveredValues,
                apkReport = uiState.apkReport
            )
            val saved = withContext(Dispatchers.IO) {
                storage.saveReport(uiState.selectedFile?.displayName ?: "report", md)
            }
            uiState = uiState.copy(status = "Exported: ${saved.name}")
        }
    }

    fun filteredValues(): List<DiscoveredValue> {
        val q = uiState.searchQuery.trim().lowercase()
        val ext = uiState.extFilter.uppercase()
        return uiState.discoveredValues.filter { v ->
            val extMatch = ext == "ALL" || v.extension.equals(ext, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                v.keyOrKeyword.lowercase().contains(q) ||
                v.rawValue.lowercase().contains(q) ||
                v.fileName.lowercase().contains(q)
            extMatch && qMatch
        }
    }
}
