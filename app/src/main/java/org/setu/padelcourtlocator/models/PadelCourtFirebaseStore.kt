package org.setu.padelcourtlocator.models

import android.content.Context
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import org.setu.padelcourtlocator.helpers.BackupHelpers
import java.io.File
import java.io.IOException

/** Transfers backup archives without changing the local court store. */
class PadelCourtFirebaseStore(context: Context) {

    private val cacheDir = context.applicationContext.cacheDir

    // Reuse the same account on subsequent operations. Do not sign out after a backup.
    private fun withBackupReference(callback: (Result<StorageReference>) -> Unit) {
        val auth = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            callback(Result.failure(e))
            return
        }

        fun referenceFor(uid: String) {
            callback(runCatching {
                FirebaseStorage.getInstance().reference
                    .child("users")
                    .child(uid)
                    .child(BackupHelpers.BACKUP_FILE_NAME)
            })
        }

        val currentUser = auth.currentUser
        if (currentUser != null) {
            referenceFor(currentUser.uid)
            return
        }

        auth.signInAnonymously().addOnCompleteListener { task ->
            val uid = if (task.isSuccessful) task.result?.user?.uid else null
            if (uid != null) {
                referenceFor(uid)
            } else {
                callback(Result.failure(task.exception ?: IOException("Unable to sign in to Firebase.")))
            }
        }
    }

    // The caller owns the archive and must delete it after this callback completes.
    fun uploadBackup(archive: File, callback: (Result<Unit>) -> Unit) {
        if (!archive.isFile || archive.length() !in 1L..BackupHelpers.MAX_BACKUP_BYTES) {
            callback(Result.failure(IOException("Backup file is missing, empty or exceeds 50 MiB.")))
            return
        }

        withBackupReference { result ->
            val reference = result.getOrElse {
                callback(Result.failure(it))
                return@withBackupReference
            }

            val metadata = StorageMetadata.Builder()
                .setContentType("application/zip")
                .build()

            val upload = runCatching { reference.putFile(Uri.fromFile(archive), metadata) }
                .getOrElse {
                    callback(Result.failure(it))
                    return@withBackupReference
                }

            upload.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    callback(Result.success(Unit))
                } else {
                    callback(Result.failure(task.exception ?: IOException("Cloud upload did not complete.")))
                }
            }
        }
    }

    // Download to a temporary file, not to the existing JSON store.
    // On success the caller owns the ZIP and is responsible for deleting it.
    fun downloadBackup(callback: (Result<File>) -> Unit) {
        withBackupReference { result ->
            val reference = result.getOrElse {
                callback(Result.failure(it))
                return@withBackupReference
            }

            val metadataTask = runCatching { reference.metadata }.getOrElse {
                callback(Result.failure(it))
                return@withBackupReference
            }

            metadataTask.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    callback(Result.failure(task.exception ?: IOException("Unable to find cloud backup.")))
                    return@addOnCompleteListener
                }

                val size = task.result.sizeBytes
                if (size !in 1L..BackupHelpers.MAX_BACKUP_BYTES) {
                    callback(Result.failure(IOException("Cloud backup is empty or exceeds 50 MiB.")))
                    return@addOnCompleteListener
                }

                downloadToCache(reference, callback)
            }
        }
    }

    private fun downloadToCache(reference: StorageReference, callback: (Result<File>) -> Unit) {
        val archive = runCatching { File.createTempFile("padel-restore-", ".zip", cacheDir) }
            .getOrElse {
                callback(Result.failure(it))
                return
            }

        val download = runCatching { reference.getFile(archive) }.getOrElse {
            archive.delete()
            callback(Result.failure(it))
            return
        }

        download.addOnCompleteListener { task ->
            if (task.isSuccessful && archive.length() in 1L..BackupHelpers.MAX_BACKUP_BYTES) {
                callback(Result.success(archive))
            } else {
                archive.delete()
                callback(Result.failure(task.exception ?: IOException("Cloud download failed or has an invalid size.")))
            }
        }
    }
}
