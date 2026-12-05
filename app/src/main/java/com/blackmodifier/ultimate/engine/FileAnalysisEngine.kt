package com.blackmodifier.ultimate.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.blackmodifier.ultimate.model.ApkAnalysisReport
import com.blackmodifier.ultimate.model.ApkEntryInfo
import com.blackmodifier.ultimate.model.DataTypeKind
import com.blackmodifier.ultimate.model.DiscoveredValue
import com.blackmodifier.ultimate.model.ScannedFileEntry
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

object FileAnalysisEngine {

    val TARGET_KEYWORDS = listOf(
        "coins", "gems", "gold", "money", "currency",
        "level", "speed", "energy", "health", "score",
        "points", "multiplier"
    )

    fun queryFileMetadata(context: Context, uri: Uri): ScannedFileEntry {
        var name = uri.lastPathSegment ?: "unknown_file"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val readable = try {
            context.contentResolver.openInputStream(uri)?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
        return ScannedFileEntry(
            id = UUID.randomUUID().toString(),
            displayName = name,
            uriString = uri.toString(),
            extension = ext,
            sizeBytes = size,
            isReadable = readable
        )
    }

    fun readBytesSafely(context: Context, uri: Uri, maxBytes: Int = 8 * 1024 * 1024): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { readStreamLimited(it, maxBytes) }
        } catch (_: Exception) {
            null
        }
    }

    fun readStreamLimited(stream: InputStream, maxBytes: Int): ByteArray {
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            bos.write(buf, 0, read)
            total += read
        }
        return bos.toByteArray()
    }

    fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun formatHexDump(bytes: ByteArray, offsetStart: Int = 0, maxRows: Int = 256): String {
        val sb = StringBuilder()
        val limit = minOf(bytes.size, offsetStart + maxRows * 16)
        var rowOffset = offsetStart
        while (rowOffset < limit) {
            sb.append("%08X  ".format(rowOffset))
            val hexPart = StringBuilder()
            val asciiPart = StringBuilder()
            for (i in 0 until 16) {
                val idx = rowOffset + i
                if (idx < limit) {
                    val b = bytes[idx].toInt() and 0xFF
                    hexPart.append("%02X ".format(b))
                    asciiPart.append(if (b in 32..126) b.toChar() else '.')
                } else {
                    hexPart.append("   ")
                    asciiPart.append(' ')
                }
                if (i == 7) hexPart.append(' ')
            }
            sb.append(hexPart.toString().padEnd(50, ' '))
            sb.append(" |").append(asciiPart).append("|\n")
            rowOffset += 16
        }
        return sb.toString()
    }

    fun analyzeArchiveEntries(archiveName: String, inputStream: InputStream, maxEntries: Int = 2000): ApkAnalysisReport {
        val entries = mutableListOf<ApkEntryInfo>()
        var dexCount = 0
        var nativeCount = 0
        var manifestFound = false

        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry = zis.nextEntry
            var count = 0
            while (entry != null && count < maxEntries) {
                val name = entry.name
                val category = when {
                    name == "AndroidManifest.xml" -> { manifestFound = true; "Manifest" }
                    name.endsWith(".dex") -> { dexCount++; "DEX Bytecode" }
                    name.startsWith("lib/") && name.endsWith(".so") -> { nativeCount++; "Native Library" }
                    name.startsWith("assets/") -> "Assets"
                    name.startsWith("res/") || name == "resources.arsc" -> "Resources"
                    else -> "Entry"
                }
                entries.add(
                    ApkEntryInfo(
                        path = name,
                        sizeBytes = if (entry.size >= 0) entry.size else 0L,
                        compressedSizeBytes = if (entry.compressedSize >= 0) entry.compressedSize else 0L,
                        category = category
                    )
                )
                zis.closeEntry()
                entry = zis.nextEntry
                count++
            }
        }

        val summary = listOf(
            "Entries: ${entries.size}",
            "Manifest: ${if (manifestFound) "Yes" else "No"}",
            "DEX files: $dexCount | Native .so: $nativeCount"
        )

        return ApkAnalysisReport(
            apkName = archiveName,
            totalEntries = entries.size,
            manifestDetected = manifestFound,
            classesDexCount = dexCount,
            nativeLibCount = nativeCount,
            entries = entries,
            summaryLines = summary
        )
    }

    fun scanValuesInBytes(
        fileName: String,
        uriString: String,
        extension: String,
        bytes: ByteArray,
        customQuery: String = ""
    ): List<DiscoveredValue> {
        val results = mutableListOf<DiscoveredValue>()
        val terms = buildSet {
            addAll(TARGET_KEYWORDS)
            if (customQuery.isNotBlank()) add(customQuery.trim().lowercase(Locale.ROOT))
        }
        val text = String(bytes, StandardCharsets.UTF_8)
        val lines = text.split("\n")
        val jsonKvRegex = Regex("""["']?([A-Za-z0-9_.-]+)["']?\s*[:=]\s*([^,}\]\r\n]+)""")

        lines.forEachIndexed { idx, rawLine ->
            val lineNum = idx + 1
            val lower = rawLine.lowercase(Locale.ROOT)
            val hit = terms.firstOrNull { lower.contains(it) }
            if (hit != null) {
                val matchedEntry = jsonKvRegex.findAll(rawLine).firstOrNull { match ->
                    match.groupValues[1].lowercase(Locale.ROOT).contains(hit)
                }
                val candidateValue = matchedEntry?.groupValues?.get(2)?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")
                    ?: rawLine.trim().take(120)
                val kind = when {
                    candidateValue.toLongOrNull() != null -> DataTypeKind.NUMBER_INT
                    candidateValue.toDoubleOrNull() != null -> DataTypeKind.NUMBER_FLOAT
                    extension == "json" -> DataTypeKind.JSON_FIELD
                    extension == "xml" -> DataTypeKind.XML_ATTR_OR_TAG
                    else -> DataTypeKind.STRING_LITERAL
                }
                results.add(
                    DiscoveredValue(
                        id = UUID.randomUUID().toString(),
                        fileName = fileName,
                        uriString = uriString,
                        extension = extension,
                        keyOrKeyword = hit,
                        rawValue = candidateValue,
                        dataType = kind,
                        locationHint = "Line $lineNum"
                    )
                )
            }
        }

        if (extension in setOf("bin", "dat", "obb", "so", "dex")) {
            val runRegex = Regex("[A-Za-z0-9_./:-]{4,40}")
            for (m in runRegex.findAll(text).take(400)) {
                val token = m.value
                val hit = terms.firstOrNull { token.lowercase(Locale.ROOT).contains(it) }
                if (hit != null) {
                    results.add(
                        DiscoveredValue(
                            id = UUID.randomUUID().toString(),
                            fileName = fileName,
                            uriString = uriString,
                            extension = extension,
                            keyOrKeyword = hit,
                            rawValue = token,
                            dataType = DataTypeKind.BINARY_PATTERN,
                            locationHint = "Offset ${m.range.first}",
                            byteOffset = m.range.first.toLong()
                        )
                    )
                }
            }
        }
        return results.distinctBy { "${it.locationHint}:${it.keyOrKeyword}:${it.rawValue}" }
    }

    fun replaceFirstValue(content: String, oldVal: String, newVal: String): Pair<String, Boolean> {
        if (oldVal.isEmpty() || !content.contains(oldVal)) return content to false
        return content.replaceFirst(oldVal, newVal) to true
    }

    fun generateMarkdownReport(fileName: String, values: List<DiscoveredValue>, apkReport: ApkAnalysisReport?): String {
        val sb = StringBuilder()
        sb.append("# BLACK MODIFIER – ULTIMATE Report\n")
        sb.append("- File: `$fileName`\n")
        sb.append("- Date: `${formatTimestamp(System.currentTimeMillis())}`\n")
        sb.append("- Values found: `${values.size}`\n")
        sb.append("- Note: Local file candidates only; server-controlled online balances cannot be altered locally.\n\n")
        if (apkReport != null) {
            sb.append("## Archive Summary\n")
            apkReport.summaryLines.forEach { sb.append("- $it\n") }
            sb.append("\n")
        }
        sb.append("## Values\n")
        values.forEach {
            sb.append("- **${it.keyOrKeyword}** -> `${it.rawValue}` (${it.dataType} @ ${it.locationHint})\n")
        }
        return sb.toString()
    }

    fun formatTimestamp(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ms))
}
