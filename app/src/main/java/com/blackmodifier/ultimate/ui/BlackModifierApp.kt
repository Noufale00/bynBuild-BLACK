package com.blackmodifier.ultimate.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackmodifier.ultimate.engine.FileAnalysisEngine
import com.blackmodifier.ultimate.model.AppLanguage
import com.blackmodifier.ultimate.model.AppRoute
import com.blackmodifier.ultimate.ui.theme.BlackModifierTheme
import com.blackmodifier.ultimate.viewmodel.ModifierViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlackModifierApp(viewModel: ModifierViewModel) {
    val state = viewModel.uiState
    val colors = BlackModifierTheme.colors
    val isAr = state.language == AppLanguage.AR
    val snackbar = remember { SnackbarHostState() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        viewModel.onFilesPicked(uris)
    }

    LaunchedEffect(state.status) {
        state.status?.let {
            snackbar.showSnackbar(it)
            viewModel.clearStatus()
        }
    }

    val sections = listOf(
        AppRoute.DASHBOARD to (if (isAr) "لوحة التحكم" else "Dashboard"),
        AppRoute.FILE_MANAGER to (if (isAr) "مدير الملفات" else "File Manager"),
        AppRoute.APK_ANALYZER to (if (isAr) "محلل APK" else "APK Analyzer"),
        AppRoute.VALUE_SCANNER to (if (isAr) "ماسح القيم" else "Value Scanner"),
        AppRoute.HEX_VIEWER to (if (isAr) "عارض Hex" else "Hex Viewer"),
        AppRoute.EDITOR to (if (isAr) "محرر JSON/XML" else "Editor"),
        AppRoute.HISTORY to (if (isAr) "سجل التعديلات" else "History"),
        AppRoute.BACKUPS to (if (isAr) "النسخ الاحتياطي" else "Backups"),
        AppRoute.SETTINGS to (if (isAr) "الإعدادات" else "Settings"),
        AppRoute.ABOUT to (if (isAr) "حول" else "About")
    )

    Scaffold(
        containerColor = colors.voidBlack,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("BLACK MODIFIER – ULTIMATE", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = { viewModel.setLanguage(if (isAr) AppLanguage.EN else AppLanguage.AR) }) {
                        Text(if (isAr) "EN" else "AR", color = colors.neonBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surfaceDark)
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.neonBlue)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceDark)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sections.forEach { (route, label) ->
                    FilterChip(
                        selected = state.currentRoute == route,
                        onClick = { viewModel.navigate(route) },
                        label = { Text(label) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                when (state.currentRoute) {
                    AppRoute.DASHBOARD -> DashboardTab(viewModel, isAr) { picker.launch(arrayOf("*/*")) }
                    AppRoute.FILE_MANAGER -> FileManagerTab(viewModel, isAr) { picker.launch(arrayOf("*/*")) }
                    AppRoute.APK_ANALYZER -> ApkAnalyzerTab(viewModel, isAr) { picker.launch(arrayOf("*/*")) }
                    AppRoute.VALUE_SCANNER -> ValueScannerTab(viewModel, isAr)
                    AppRoute.HEX_VIEWER -> HexViewerTab(viewModel, isAr)
                    AppRoute.EDITOR -> EditorTab(viewModel, isAr)
                    AppRoute.HISTORY -> HistoryTab(viewModel, isAr)
                    AppRoute.BACKUPS -> BackupsTab(viewModel, isAr)
                    AppRoute.SETTINGS -> SettingsTab(viewModel, isAr)
                    AppRoute.ABOUT -> AboutTab(isAr)
                }
            }
        }
    }
}

@Composable
private fun DarkCard(border: Color = BlackModifierTheme.colors.neonPurple.copy(alpha = 0.45f), content: @Composable () -> Unit) {
    val colors = BlackModifierTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardDark),
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.padding(12.dp)) { content() }
    }
}

@Composable
private fun DashboardTab(vm: ModifierViewModel, isAr: Boolean, onPick: () -> Unit) {
    val s = vm.uiState
    val c = BlackModifierTheme.colors
    val totalKb = s.files.sumOf { it.sizeBytes } / 1024
    val readable = s.files.count { it.isReadable }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            DarkCard(border = c.neonBlue.copy(alpha = 0.5f)) {
                Text(if (isAr) "لوحة التحكم (بدون Root • SAF)" else "Dashboard (No Root • SAF)", color = c.neonBlue, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPick, colors = ButtonDefaults.buttonColors(containerColor = c.neonPurple)) {
                        Text(if (isAr) "اختيار ملفات" else "Pick Files")
                    }
                    OutlinedButton(onClick = { vm.exportReport() }) {
                        Text(if (isAr) "تصدير تقرير" else "Export Report", color = c.neonBlue)
                    }
                }
            }
        }
        item {
            DarkCard {
                Text(if (isAr) "الملفات: ${s.files.size} | قابلة للقراءة: $readable | القيم المكتشفة: ${s.discoveredValues.size} | المساحة: ${totalKb} KB"
                     else "Files: ${s.files.size} | Readable: $readable | Values: ${s.discoveredValues.size} | Size: ${totalKb} KB",
                    color = c.textPrimary, fontFamily = FontFamily.Monospace)
            }
        }
        item {
            DarkCard {
                Text(if (isAr) "آخر التحليلات" else "Recent Sessions", color = c.neonPurple, fontWeight = FontWeight.Bold)
                if (s.logs.isEmpty()) Text(if (isAr) "لا يوجد سجل بعد" else "No sessions yet", color = c.textSecondary)
                else s.logs.take(5).forEach {
                    Text("• ${it.fileName} (${it.valuesFound} values)", color = c.textPrimary, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun FileManagerTab(vm: ModifierViewModel, isAr: Boolean, onPick: () -> Unit) {
    val s = vm.uiState
    val c = BlackModifierTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPick, colors = ButtonDefaults.buttonColors(containerColor = c.neonPurple)) {
                Text(if (isAr) "فتح SAF (APK, ZIP, OBB, JSON, XML, TXT, BIN, DAT)" else "Open SAF Picker")
            }
            OutlinedButton(onClick = { vm.scanAllFiles() }) {
                Text(if (isAr) "فحص الكل" else "Scan All", color = c.neonBlue)
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(s.files, key = { it.uriString }) { f ->
                DarkCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { vm.analyzeFile(f) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.displayName, color = c.textPrimary, fontWeight = FontWeight.Bold)
                            Text("${f.extension.uppercase()} • ${f.sizeBytes} B", color = c.textSecondary, fontFamily = FontFamily.Monospace)
                        }
                        Button(onClick = { vm.analyzeFile(f) }, colors = ButtonDefaults.buttonColors(containerColor = c.neonBlue)) {
                            Text(if (isAr) "تحليل" else "Analyze", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApkAnalyzerTab(vm: ModifierViewModel, isAr: Boolean, onPick: () -> Unit) {
    val rep = vm.uiState.apkReport
    val c = BlackModifierTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPick, colors = ButtonDefaults.buttonColors(containerColor = c.neonPurple)) {
            Text(if (isAr) "اختيار APK / ZIP / OBB" else "Select APK / ZIP / OBB")
        }
        if (rep == null) {
            DarkCard { Text(if (isAr) "اختر أرشيفاً لتحليل محتوياته" else "Pick an archive to analyze", color = c.textSecondary) }
        } else {
            DarkCard(border = c.neonBlue) {
                Text(rep.apkName, color = c.neonBlue, fontWeight = FontWeight.Bold)
                rep.summaryLines.forEach { Text(it, color = c.textPrimary, fontFamily = FontFamily.Monospace) }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(rep.entries.take(200)) { e ->
                    DarkCard {
                        Text(e.path, color = c.textPrimary, fontFamily = FontFamily.Monospace)
                        Text("${e.category} • ${e.sizeBytes} B", color = c.textSecondary, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
private fun ValueScannerTab(vm: ModifierViewModel, isAr: Boolean) {
    val s = vm.uiState
    val c = BlackModifierTheme.colors
    val list = vm.filteredValues()
    val exts = listOf("ALL", "JSON", "XML", "TXT", "BIN", "DAT", "APK", "ZIP")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = s.searchQuery,
            onValueChange = { vm.setSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (isAr) "بحث (coins, gems, gold, level, speed, score...)" else "Search keywords, numbers, values...") },
            trailingIcon = { TextButton(onClick = { vm.scanAllFiles() }) { Text("Scan", color = c.neonBlue) } }
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            exts.forEach { ext ->
                FilterChip(selected = s.extFilter == ext, onClick = { vm.setExtFilter(ext) }, label = { Text(ext) })
            }
        }
        Text(
            if (isAr) "تنبيه: القيم المحلية فقط؛ أرصدة الألعاب الأونلاين يضبطها الخادم."
            else "Note: Local candidates only; server-authoritative online balances are unchanged.",
            color = c.warning
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { item ->
                var draft by remember(item.id) { mutableStateOf(item.rawValue) }
                DarkCard {
                    Text("${item.keyOrKeyword}: ${item.rawValue}", color = c.neonBlue, fontWeight = FontWeight.Bold)
                    Text("${item.fileName} • ${item.locationHint} • ${item.dataType}", color = c.textSecondary, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f), singleLine = true)
                        Button(onClick = { vm.quickReplace(item, draft) }, colors = ButtonDefaults.buttonColors(containerColor = c.neonPurple)) {
                            Text(if (isAr) "تعديل" else "Edit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HexViewerTab(vm: ModifierViewModel, isAr: Boolean) {
    val c = BlackModifierTheme.colors
    val bytes = vm.uiState.selectedBytes
    val hex = remember(bytes) {
        if (bytes.isEmpty()) (if (isAr) "لا توجد بيانات محملة" else "No bytes loaded")
        else FileAnalysisEngine.formatHexDump(bytes)
    }
    DarkCard {
        Text(if (isAr) "عارض Hex (${bytes.size} بايت)" else "Hex Viewer (${bytes.size} bytes)", color = c.neonBlue, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
            Text(hex, color = c.textPrimary, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun EditorTab(vm: ModifierViewModel, isAr: Boolean) {
    val s = vm.uiState
    val c = BlackModifierTheme.colors
    var confirmOverwrite by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (isAr) "المحرر: ${s.selectedFile?.displayName ?: "بدون ملف"}" else "Editor: ${s.selectedFile?.displayName ?: "None"}",
            color = c.neonPurple, fontWeight = FontWeight.Bold
        )
        Button(
            onClick = { if (s.overwriteWarning) confirmOverwrite = true else vm.saveEditorFile() },
            enabled = s.selectedFile != null,
            colors = ButtonDefaults.buttonColors(containerColor = c.neonBlue)
        ) {
            Text(if (isAr) "حفظ مع نسخة احتياطية" else "Save (Auto-Backup)", color = Color.Black)
        }
        OutlinedTextField(
            value = s.editorText,
            onValueChange = { vm.updateEditorText(it) },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }

    if (confirmOverwrite) {
        AlertDialog(
            onDismissRequest = { confirmOverwrite = false },
            containerColor = c.cardDark,
            title = { Text(if (isAr) "تأكيد التعديل" else "Confirm Overwrite", color = c.textPrimary) },
            text = { Text(if (isAr) "سيتم أخذ نسخة احتياطية تلقائية قبل الكتابة. تأكد من ملكية/إذن تعديل الملف." else "Auto-backup will run before saving. Ensure authorization.", color = c.textSecondary) },
            confirmButton = {
                Button(onClick = { confirmOverwrite = false; vm.saveEditorFile() }, colors = ButtonDefaults.buttonColors(containerColor = c.neonPurple)) {
                    Text(if (isAr) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmOverwrite = false }) { Text(if (isAr) "إلغاء" else "Cancel", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun HistoryTab(vm: ModifierViewModel, isAr: Boolean) {
    val c = BlackModifierTheme.colors
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(vm.uiState.history, key = { it.id }) { rec ->
            DarkCard {
                Text(rec.summary, color = c.neonBlue, fontWeight = FontWeight.Bold)
                Text("Before:\n${rec.diffBefore}", color = c.danger, fontFamily = FontFamily.Monospace)
                Text("After:\n${rec.diffAfter}", color = c.success, fontFamily = FontFamily.Monospace)
                OutlinedButton(onClick = { vm.revertRecord(rec) }) {
                    Text(if (isAr) "تراجع" else "Revert", color = c.neonPurple)
                }
            }
        }
    }
}

@Composable
private fun BackupsTab(vm: ModifierViewModel, isAr: Boolean) {
    val c = BlackModifierTheme.colors
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(vm.uiState.backups, key = { it.id }) { bak ->
            DarkCard {
                Text(bak.originalFileName, color = c.textPrimary, fontWeight = FontWeight.Bold)
                Text("SHA-256: ${bak.sha256Hex.take(16)} • ${bak.sizeBytes} B", color = c.textSecondary, fontFamily = FontFamily.Monospace)
                Button(onClick = { vm.restoreBackup(bak) }, colors = ButtonDefaults.buttonColors(containerColor = c.neonPurple)) {
                    Text(if (isAr) "استعادة" else "Restore")
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(vm: ModifierViewModel, isAr: Boolean) {
    val s = vm.uiState
    val c = BlackModifierTheme.colors
    DarkCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (isAr) "نسخ احتياطي تلقائي" else "Auto-Backup", color = c.textPrimary)
            Switch(checked = s.autoBackup, onCheckedChange = { vm.setAutoBackup(it) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (isAr) "تحذير قبل الكتابة" else "Overwrite Warning", color = c.textPrimary)
            Switch(checked = s.overwriteWarning, onCheckedChange = { vm.setOverwriteWarning(it) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.setLanguage(AppLanguage.AR) }) { Text("العربية") }
            Button(onClick = { vm.setLanguage(AppLanguage.EN) }) { Text("English") }
        }
    }
}

@Composable
private fun AboutTab(isAr: Boolean) {
    val c = BlackModifierTheme.colors
    DarkCard(border = c.neonPurple) {
        Text("BLACK MODIFIER – ULTIMATE", color = c.neonPurple, fontWeight = FontWeight.Bold)
        Text("Android 10+ • No Root • Kotlin + Compose + SAF", color = c.neonBlue, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(8.dp))
        Text(
            if (isAr) "أداة تحليل وتعديل محلية للملفات المصرح بها فقط. لا تغيّر أرصدة الألعاب الأونلاين المرتبطة بالخادم."
            else "Local analysis & authorized file modification utility. Does not alter server-controlled online balances.",
            color = c.warning
        )
    }
}
