package com.blackmodifier.ultimate

import com.blackmodifier.ultimate.engine.FileAnalysisEngine
import com.blackmodifier.ultimate.model.DataTypeKind
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileAnalysisEngineTest {
    @Test
    fun scanJsonValues_findsKeywordsAndNumbers() {
        val sample = "{\"coins\": 2500, \"speed\": 3.5, \"level\": 10}"
        val found = FileAnalysisEngine.scanValuesInBytes(
            fileName = "save.json",
            uriString = "content://test/save.json",
            extension = "json",
            bytes = sample.toByteArray()
        )
        assertTrue(found.any { it.keyOrKeyword == "coins" && it.rawValue == "2500" && it.dataType == DataTypeKind.NUMBER_INT })
        assertTrue(found.any { it.keyOrKeyword == "speed" && it.rawValue == "3.5" && it.dataType == DataTypeKind.NUMBER_FLOAT })
        assertTrue(found.any { it.keyOrKeyword == "level" && it.rawValue == "10" && it.dataType == DataTypeKind.NUMBER_INT })
    }

    @Test
    fun analyzeArchiveEntries_detectsManifestAndDex() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("AndroidManifest.xml"))
            zos.write("<manifest/>".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("classes.dex"))
            zos.write("dex".toByteArray())
            zos.closeEntry()
        }
        val rep = FileAnalysisEngine.analyzeArchiveEntries("test.apk", ByteArrayInputStream(baos.toByteArray()))
        assertEquals(2, rep.totalEntries)
        assertTrue(rep.manifestDetected)
        assertEquals(1, rep.classesDexCount)
    }
}
