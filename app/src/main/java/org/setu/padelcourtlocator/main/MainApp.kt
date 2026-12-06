package org.setu.padelcourtlocator.main

import android.app.Application
import org.setu.padelcourtlocator.helpers.ThemePreferences
import org.setu.padelcourtlocator.models.PadelCourtJSONStore
import org.setu.padelcourtlocator.models.PadelCourtFirebaseStore
import timber.log.Timber

class MainApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ThemePreferences.applySavedMode(this)
        Timber.plant(Timber.DebugTree())
        AppData.courts = PadelCourtJSONStore(applicationContext)
        AppData.cloudStore = PadelCourtFirebaseStore(applicationContext)
        Timber.i("Padel Court Locator started")
    }
}
