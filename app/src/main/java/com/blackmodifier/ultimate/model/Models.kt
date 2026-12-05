package com.blackmodifier.ultimate.model

enum class AppRoute {
    DASHBOARD, FILE_MANAGER, APK_ANALYZER, VALUE_SCANNER, HEX_VIEWER,
    EDITOR, HISTORY, BACKUPS, SETTINGS, ABOUT
}

enum class AppLanguage { AR, EN }

enum class DataTypeKind {
    NUMBER_INT, NUMBER_FLOAT, STRING_LITERAL, JSON_FIELD, XML_ATTR_OR_TAG, BINARY_PATTERN
}

data class ScannedFileEntry(
    val id: String,
    val displayName: String,
    val uriString: String,
    val extension: String,
    val sizeBytes: Long,
    val isReadable: Boolean,
    val lastAnalyzedAt: Long? = null
)

data class DiscoveredValue(
    val id: String,
    val fileName: String,
    val uriString: String,
    val extension: String,
    val keyOrKeyword: String,
    val rawValue: String,
    val dataType: DataTypeKind,
    val locationHint: String,
    val byteOffset: Long? = null
)

data class ApkEntryInfo(
    val path: String,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val category: String
)

data class ApkAnalysisReport(
    val apkName: String,
    val totalEntries: Int,
    val manifestDetected: Boolean,
    val classesDexCount: Int,
    val nativeLibCount: Int,
    val entries: List<ApkEntryInfo>,
    val summaryLines: List<String>
)

data class BackupRecord(
    val id: String,
    val originalFileName: String,
    val originalUriString: String,
    val backupFilePath: String,
    val sizeBytes: Long,
    val sha256Hex: String,
    val createdAt: Long
)

data class ModificationRecord(
    val id: String,
    val fileName: String,
    val targetUriString: String,
    val backupId: String?,
    val summary: String,
    val diffBefore: String,
    val diffAfter: String,
    val timestamp: Long,
    val reverted: Boolean = false
)

data class AnalysisSessionLog(
    val id: String,
    val fileName: String,
    val extension: String,
    val valuesFound: Int,
    val timestamp: Long
)
