package org.setu.padelcourtlocator.helpers

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.setu.padelcourtlocator.models.PadelCourt
import org.setu.padelcourtlocator.models.PadelCourtMemStore
import org.setu.padelcourtlocator.models.PadelCourtStore
import org.setu.padelcourtlocator.models.JSON_FILE
import org.setu.padelcourtlocator.models.gsonBuilder
import org.setu.padelcourtlocator.models.listType
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RestoreHelpersTest {

    @get:Rule val folder = TemporaryFolder()

    private fun court(id: Long, image: String? = null) = PadelCourt(
        id = id, name = "Court $id", address = "Waterford", latitude = 52.2,
        longitude = -7.1, zoom = 16.0, courtCount = 3, imageUri = image
    )

    private fun archiveWith(vararg entries: Pair<String, ByteArray>): File {
        val archive = folder.newFile()
        ZipOutputStream(archive.outputStream()).use { zip ->
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return archive
    }

    private fun restore(archive: File, directory: File, store: PadelCourtStore): Int =
        BackupHelpers.restoreArchive(archive, directory, store) { it.toURI().toString() }

    @Test fun roundTripRestoresRecordsAndImageBytes() {
        val original = court(-42, "content://image")
        val bytes = byteArrayOf(1, 2, 3, 4)
        val archive = BackupHelpers.createArchive(folder.root, listOf(original, court(1))) {
            ByteArrayInputStream(bytes)
        }
        val store = PadelCourtMemStore()
        store.create(court(99))
        assertEquals(2, restore(archive, folder.newFolder(), store))
        val restored = requireNotNull(store.findOne(-42))
        assertEquals(original.copy(imageUri = restored.imageUri), restored)
        assertArrayEquals(bytes, File(URI(requireNotNull(restored.imageUri))).readBytes())
        assertEquals(court(1), store.findOne(1))
        assertEquals(2L, store.create(court(0)).id)
    }

    @Test fun emptyBackupRestoresEmptyCollection() {
        val archive = BackupHelpers.createArchive(folder.root, emptyList()) {
            error("No images expected")
        }
        val store = PadelCourtMemStore()
        store.create(court(99))
        assertEquals(0, restore(archive, folder.newFolder(), store))
        assertTrue(store.findAll().isEmpty())
    }

    @Test fun missingImageLeavesLocalDataUnchanged() {
        val json = gsonBuilder.toJson(listOf(court(5, "images/court-5")), listType)
        val archive = archiveWith(JSON_FILE to json.toByteArray())
        assertRejected(archive)
    }

    @Test fun traversalEntryIsRejected() {
        val archive = archiveWith(JSON_FILE to "[]".toByteArray(), "../escape" to byteArrayOf(1))
        assertRejected(archive)
        assertFalse(File(folder.root, "escape").exists())
    }

    @Test fun duplicateCourtIdsAreRejected() {
        val json = gsonBuilder.toJson(listOf(court(5), court(5)), listType)
        assertRejected(archiveWith(JSON_FILE to json.toByteArray()))
    }

    @Test fun invalidJsonIsRejected() {
        assertRejected(archiveWith(JSON_FILE to "not JSON".toByteArray()))
    }

    @Test fun failedStoreReplacementRemovesStagedImages() {
        val archive = BackupHelpers.createArchive(folder.root, listOf(court(3, "content://image"))) {
            ByteArrayInputStream(byteArrayOf(1, 2, 3))
        }
        val local = PadelCourtMemStore()
        val original = local.create(court(99))
        val failingStore = object : PadelCourtStore by local {
            override fun replaceAll(courts: List<PadelCourt>) {
                throw IOException("Simulated write failure")
            }
        }
        val directory = folder.newFolder()
        assertTrue(runCatching { restore(archive, directory, failingStore) }.isFailure)
        assertEquals(listOf(original), local.findAll())
        assertTrue(directory.listFiles()!!.isEmpty())
    }

    private fun assertRejected(archive: File) {
        val store = PadelCourtMemStore()
        val original = store.create(court(99))
        val directory = folder.newFolder()
        assertTrue(runCatching { restore(archive, directory, store) }.isFailure)
        assertEquals(listOf(original), store.findAll())
        assertTrue(directory.listFiles()!!.isEmpty())
    }
}
