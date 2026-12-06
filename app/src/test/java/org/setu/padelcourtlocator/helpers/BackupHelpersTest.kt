package org.setu.padelcourtlocator.helpers

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.setu.padelcourtlocator.models.JSON_FILE
import org.setu.padelcourtlocator.models.PadelCourt
import org.setu.padelcourtlocator.models.gsonBuilder
import org.setu.padelcourtlocator.models.listType
import java.io.IOException
import java.util.zip.ZipFile

class BackupHelpersTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun archiveContainsJsonAndImageBytesWithoutChangingLocalRecords() {
        val imageBytes = byteArrayOf(1, 2, 3, 4)
        val courts = listOf(
            PadelCourt(id = 7, name = "Court A", address = "Waterford",
                latitude = 52.25, longitude = -7.11, zoom = 16.0,
                imageUri = "content://example/image"),
            PadelCourt(id = -8, name = "Court B", address = "Waterford")
        )
        val archive = BackupHelpers.createArchive(temp.root, courts) { uri ->
            assertEquals("content://example/image", uri)
            imageBytes.inputStream()
        }

        ZipFile(archive).use { zip ->
            assertEquals(2, zip.size())
            val json = zip.getInputStream(zip.getEntry(JSON_FILE))
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val restored = gsonBuilder.fromJson<List<PadelCourt>>(json, listType)
            assertEquals(courts[0].copy(imageUri = "images/court-7"), restored[0])
            assertEquals(courts[1], restored[1])
            assertArrayEquals(imageBytes,
                zip.getInputStream(zip.getEntry("images/court-7")).use { it.readBytes() })
        }
        assertEquals("content://example/image", courts[0].imageUri)
    }

    @Test
    fun emptyCourtListStillProducesValidJson() {
        val archive = BackupHelpers.createArchive(temp.root, emptyList()) {
            error("No images should be opened")
        }
        ZipFile(archive).use { zip ->
            assertEquals(1, zip.size())
            val json = zip.getInputStream(zip.getEntry(JSON_FILE))
                .bufferedReader().use { it.readText() }
            assertTrue(gsonBuilder.fromJson<List<PadelCourt>>(json, listType).isEmpty())
        }
    }

    @Test
    fun missingImageFailsAndRemovesPartialArchive() {
        val courts = listOf(PadelCourt(id = 1, name = "Court A", address = "Waterford",
            imageUri = "content://example/missing"))
        assertThrows(IOException::class.java) {
            BackupHelpers.createArchive(temp.root, courts) { throw IOException("Missing image") }
        }
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }

    @Test
    fun duplicateIdsAreRejectedBeforeWriting() {
        val court = PadelCourt(id = 1, name = "Court A", address = "Waterford")
        assertThrows(IllegalArgumentException::class.java) {
            BackupHelpers.createArchive(temp.root, listOf(court, court)) {
                error("No images should be opened")
            }
        }
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }
}
