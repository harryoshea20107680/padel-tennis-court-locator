package org.setu.padelcourtlocator.helpers

import android.content.Context
import android.net.Uri
import org.setu.padelcourtlocator.models.JSON_FILE
import org.setu.padelcourtlocator.models.PadelCourt
import org.setu.padelcourtlocator.models.PadelCourtStore
import org.setu.padelcourtlocator.models.gsonBuilder
import org.setu.padelcourtlocator.models.listType
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.util.zip.CRC32
import java.util.zip.ZipFile
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object BackupHelpers {

    const val BACKUP_FILE_NAME = "padelCourtsBackup.zip"
    const val MAX_BACKUP_BYTES = 50L * 1024 * 1024

    // Create a temporary archive without modifying the saved courts or their images.
    // The caller should run file operations off the UI thread and delete the ZIP
    // after the upload (or after a failed upload).
    fun createArchive(context: Context, courts: List<PadelCourt>): File {
        return createArchive(context.cacheDir, courts) { uri ->
            val imageUri = Uri.parse(uri)
            require(imageUri.scheme == "content" || imageUri.scheme == "file") {
                "Unsupported image URI."
            }
            context.contentResolver.openInputStream(imageUri)
                ?: throw IOException("Unable to read a court image.")
        }
    }

    // Separate stream access from ZIP creation so the archive can be unit tested.
    internal fun createArchive(
        cacheDir: File,
        courts: List<PadelCourt>,
        openImage: (String) -> InputStream
    ): File {
        val snapshot = courts.toList()
        require(snapshot.map { it.id }.distinct().size == snapshot.size) {
            "Court IDs must be unique."
        }
        snapshot.forEach { it.validate() }

        // Only the archive's JSON uses relative paths. Local records are unchanged.
        val portableCourts = snapshot.map { court ->
            court.copy(imageUri = if (court.imageUri.isNullOrBlank()) null
                else "images/court-${court.id}")
        }
        val json = gsonBuilder.toJson(portableCourts, listType).toByteArray(Charsets.UTF_8)
        require(json.size.toLong() <= MAX_BACKUP_BYTES) { "Backup exceeds 50 MiB." }

        val archive = File.createTempFile("padel-backup-", ".zip", cacheDir)
        try {
            var totalBytes = json.size.toLong()
            ZipOutputStream(archive.outputStream().buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(JSON_FILE))
                zip.write(json)
                zip.closeEntry()

                snapshot.zip(portableCourts).forEach { (court, portableCourt) ->
                    val originalUri = court.imageUri
                    val path = portableCourt.imageUri
                    if (originalUri != null && path != null) {
                        zip.putNextEntry(ZipEntry(path))
                        openImage(originalUri).use { input ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var imageBytes = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                totalBytes += count
                                imageBytes += count
                                if (totalBytes > MAX_BACKUP_BYTES) {
                                    throw IOException("Backup exceeds 50 MiB.")
                                }
                                zip.write(buffer, 0, count)
                            }
                            if (imageBytes == 0L) throw IOException("Court image is empty.")
                        }
                        zip.closeEntry()
                    }
                }
            }
            // ZIP overhead can make the archive larger than the uncompressed limit.
            if (archive.length() > MAX_BACKUP_BYTES) {
                throw IOException("Backup exceeds 50 MiB.")
            }
            return archive
        } catch (e: Exception) {
            archive.delete()
            throw e
        }
    }

    // Run off the UI thread. The caller owns the downloaded ZIP and deletes it
    // after restoration. Restored images are private files, not old content URIs.
    fun restoreArchive(context: Context, archive: File, store: PadelCourtStore): Int {
        return restoreArchive(archive, context.filesDir, store) { file ->
            Uri.fromFile(file).toString()
        }
    }

    internal fun restoreArchive(
        archive: File,
        filesDir: File,
        store: PadelCourtStore,
        imageUri: (File) -> String
    ): Int {
        require(archive.isFile && archive.length() in 1L..MAX_BACKUP_BYTES) {
            "Backup is missing, empty or exceeds 50 MiB."
        }

        // Unique directory: existing image files are never overwritten.
        val staging = Files.createTempDirectory(filesDir.toPath(), "restored-courts-").toFile()
        var committed = false
        try {
            val restored = ZipFile(archive).use { zip ->
                val entries = mutableMapOf<String, ZipEntry>()
                val enumeration = zip.entries()
                while (enumeration.hasMoreElements()) {
                    val entry = enumeration.nextElement()
                    require(!entry.isDirectory && (entry.name == JSON_FILE ||
                        entry.name.matches(Regex("images/court--?[0-9]+")))) {
                        "Unexpected file in backup."
                    }
                    require(entries.put(entry.name, entry) == null) {
                        "Duplicate file in backup."
                    }
                }

                var totalBytes = 0L
                // Count actual decompressed bytes, rather than trusting ZIP metadata.
                fun extract(entry: ZipEntry, destination: File) {
                    var entryBytes = 0L
                    val crc = CRC32()
                    zip.getInputStream(entry).use { input ->
                        destination.outputStream().buffered().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                entryBytes += count
                                totalBytes += count
                                if (totalBytes > MAX_BACKUP_BYTES) {
                                    throw IOException("Backup exceeds 50 MiB when extracted.")
                                }
                                crc.update(buffer, 0, count)
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    require(entryBytes > 0 && entryBytes == entry.size && crc.value == entry.crc) {
                        "Empty or damaged backup file."
                    }
                }

                val jsonEntry = entries.remove(JSON_FILE)
                    ?: throw IOException("Backup does not contain court records.")
                val jsonFile = File(staging, JSON_FILE)
                extract(jsonEntry, jsonFile)
                val courts = jsonFile.reader(Charsets.UTF_8).use { reader ->
                    gsonBuilder.fromJson<List<PadelCourt>>(reader, listType)
                        ?: throw IOException("Backup does not contain valid court records.")
                }
                require(courts.map { it.id }.distinct().size == courts.size) {
                    "Court IDs must be unique."
                }
                courts.forEach { it.validate() }

                // Only exact ID-based archive paths are accepted. Never use arbitrary
                // paths from ZIP entries or JSON as local file destinations.
                val result = courts.map { court ->
                    if (court.imageUri == null) {
                        court
                    } else {
                        val expected = "images/court-${court.id}"
                        require(court.imageUri == expected) { "Invalid image path in backup." }
                        val entry = entries.remove(expected)
                            ?: throw IOException("Backup is missing a court image.")
                        val image = File(staging, "court-${court.id}")
                        extract(entry, image)
                        court.copy(imageUri = imageUri(image))
                    }
                }
                require(entries.isEmpty()) { "Unexpected images in backup." }
                jsonFile.delete()
                result
            }

            // All data has been read and validated before replacing the local store.
            store.replaceAll(restored)
            committed = true
            if (restored.none { it.imageUri != null }) staging.deleteRecursively()
            return restored.size
        } finally {
            if (!committed) staging.deleteRecursively()
        }
    }

}
