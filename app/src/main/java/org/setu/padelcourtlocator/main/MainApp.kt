package org.setu.padelcourtlocator.main

import android.app.Application
import org.setu.padelcourtlocator.models.PadelCourtJSONStore
import timber.log.Timber

class MainApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        AppData.courts = PadelCourtJSONStore(applicationContext)
        Timber.i("Padel Court Locator started")
    }
}
