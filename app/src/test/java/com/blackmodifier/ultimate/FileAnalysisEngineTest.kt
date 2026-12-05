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

    @Test
    fun scanJsonValues_extractsAllTargetKeywordsAndStringValues() {
        val json = """
            {
              "coins": 9999,
              "gems": 450,
              "gold": 1200.75,
              "level": 28,
              "speed": 4.25,
              "energy": 100,
              "rankTitle": "LegendMaster"
            }
        """.trimIndent()

        val found = FileAnalysisEngine.scanJsonValues(json, fileName = "player.json")
        assertTrue(found.any { it.keyOrKeyword == "coins" && it.rawValue == "9999" && it.dataType == DataTypeKind.NUMBER_INT })
        assertTrue(found.any { it.keyOrKeyword == "gems" && it.rawValue == "450" && it.dataType == DataTypeKind.NUMBER_INT })
        assertTrue(found.any { it.keyOrKeyword == "gold" && it.rawValue == "1200.75" && it.dataType == DataTypeKind.NUMBER_FLOAT })
        assertTrue(found.any { it.keyOrKeyword == "level" && it.rawValue == "28" && it.dataType == DataTypeKind.NUMBER_INT })
        assertTrue(found.any { it.keyOrKeyword == "speed" && it.rawValue == "4.25" && it.dataType == DataTypeKind.NUMBER_FLOAT })
        assertTrue(found.any { it.keyOrKeyword == "energy" && it.rawValue == "100" && it.dataType == DataTypeKind.NUMBER_INT })
        assertTrue(found.any { it.rawValue == "LegendMaster" && it.dataType == DataTypeKind.JSON_FIELD })
    }

    @Test
    fun scanJsonValues_handlesNestedObjectsAndArrays() {
        val nestedJson = """
            {
              "wallet": {
                "coins": 5000,
                "gems": 75,
                "gold": 99.5
              },
              "stats": {
                "level": 15,
                "speed": 2.5,
                "energy": 80,
                "modeLabel": "TurboMode"
              },
              "upgrades": [
                { "speed": 1.25 },
                { "energy": 150 }
              ]
            }
        """.trimIndent()

        val found = FileAnalysisEngine.scanJsonValues(nestedJson, fileName = "nested.json")
        assertTrue(found.any { it.keyOrKeyword == "coins" && it.rawValue == "5000" && it.locationHint == "wallet.coins" })
        assertTrue(found.any { it.keyOrKeyword == "gems" && it.rawValue == "75" && it.locationHint == "wallet.gems" })
        assertTrue(found.any { it.keyOrKeyword == "gold" && it.rawValue == "99.5" && it.locationHint == "wallet.gold" })
        assertTrue(found.any { it.keyOrKeyword == "level" && it.rawValue == "15" && it.locationHint == "stats.level" })
        assertTrue(found.any { it.keyOrKeyword == "speed" && it.rawValue == "2.5" && it.locationHint == "stats.speed" })
        assertTrue(found.any { it.keyOrKeyword == "energy" && it.rawValue == "80" && it.locationHint == "stats.energy" })
        assertTrue(found.any { it.rawValue == "TurboMode" && it.locationHint == "stats.modeLabel" && it.dataType == DataTypeKind.JSON_FIELD })
        assertTrue(found.any { it.keyOrKeyword == "speed" && it.rawValue == "1.25" && it.locationHint == "upgrades[0].speed" })
        assertTrue(found.any { it.keyOrKeyword == "energy" && it.rawValue == "150" && it.locationHint == "upgrades[1].energy" })
    }
}
