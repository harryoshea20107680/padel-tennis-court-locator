package org.setu.padelcourtlocator.views.home

import android.os.Handler
import android.os.Looper
import org.setu.padelcourtlocator.helpers.BackupHelpers
import org.setu.padelcourtlocator.helpers.ThemePreferences
import org.setu.padelcourtlocator.main.AppData
import timber.log.Timber
import java.util.concurrent.Executors

class MainPresenter(private val view: MainView) {

    companion object {
        // One operation per app process, even if the Activity is recreated.
        // State and UI notifications are accessed only on the main thread.
        private val worker = Executors.newSingleThreadExecutor()
        private val main = Handler(Looper.getMainLooper())
        private var busyMessage: String? = null
        private var pendingMessage: String? = null
        private var activePresenter: MainPresenter? = null

        private fun finishOperation(message: String) {
            busyMessage = null
            pendingMessage = message
            activePresenter?.renderCloudState()
        }

        private fun failOperation(action: String, error: Throwable) {
            Timber.e(error, "Cloud %s failed", action)
            finishOperation("$action failed: ${error.localizedMessage ?: "Unknown error"}")
        }
    }

    fun doResume() {
        activePresenter = this
        renderCloudState()
    }

    fun doPause() {
        if (activePresenter === this) activePresenter = null
    }

    private fun renderCloudState() {
        view.showCloudBusy(busyMessage)
        doRefreshCourtCount()
        pendingMessage?.let { message ->
            pendingMessage = null
            view.showMessage(message)
        }
    }

    fun doRefreshCourtCount() {
        val count = AppData.courts.findAll().size
        view.showCourtCount(count)
    }

    fun doAddCourt() {
        if (busyMessage == null) view.navigateToAddCourt()
    }

    fun doViewCourts() {
        if (busyMessage == null) view.navigateToCourtList()
    }

    fun doViewMap() {
        if (busyMessage == null) view.navigateToMap()
    }

    fun doToggleTheme(isDark: Boolean) {
        if (busyMessage == null) {
            ThemePreferences.setDarkMode(view.applicationContext, !isDark)
        }
    }

    fun doRequestBackup() {
        if (busyMessage == null) view.showBackupConfirmation()
    }

    fun doRequestRestore() {
        if (busyMessage == null) view.showRestoreConfirmation()
    }

    fun doBackupCourts() {
        if (busyMessage != null) return
        val context = view.applicationContext
        val snapshot = AppData.courts.findAll().toList()
        val cloud = AppData.cloudStore
        busyMessage = "Backing up courts and images…"
        renderCloudState()

        // ZIP creation is disk I/O. Only transfer callbacks and rendering run on main.
        worker.execute {
            val result = runCatching { BackupHelpers.createArchive(context, snapshot) }
            main.post {
                result.fold(onSuccess = { archive ->
                    try {
                        cloud.uploadBackup(archive) { upload ->
                            main.post {
                                archive.delete()
                                upload.fold(
                                    onSuccess = { finishOperation("Backed up ${snapshot.size} courts to the cloud.") },
                                    onFailure = { failOperation("Backup", it) }
                                )
                            }
                        }
                    } catch (e: Exception) {
                        archive.delete()
                        failOperation("Backup", e)
                    }
                }, onFailure = { failOperation("Backup", it) })
            }
        }
    }

    fun doRestoreCourts() {
        if (busyMessage != null) return
        val context = view.applicationContext
        val store = AppData.courts
        val cloud = AppData.cloudStore
        busyMessage = "Restoring courts and images…"
        renderCloudState()

        try {
            cloud.downloadBackup { download ->
                main.post {
                    download.fold(onSuccess = { archive ->
                        worker.execute {
                            val result = try {
                                runCatching { BackupHelpers.restoreArchive(context, archive, store) }
                            } finally {
                                archive.delete()
                            }
                            main.post {
                                result.fold(
                                    onSuccess = { count -> finishOperation("Restored $count courts from the cloud.") },
                                    onFailure = { failOperation("Restore", it) }
                                )
                            }
                        }
                    }, onFailure = { failOperation("Restore", it) })
                }
            }
        } catch (e: Exception) {
            failOperation("Restore", e)
        }
    }
}
