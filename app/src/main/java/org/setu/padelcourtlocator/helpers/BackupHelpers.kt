package org.setu.padelcourtlocator.helpers

import android.content.Context
import android.net.Uri
import org.setu.padelcourtlocator.models.JSON_FILE
import org.setu.padelcourtlocator.models.PadelCourt
import org.setu.padelcourtlocator.models.gsonBuilder
import org.setu.padelcourtlocator.models.listType
import java.io.File
import java.io.IOException
import java.io.InputStream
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
}
