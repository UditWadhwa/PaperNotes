package com.uditw.papernotes

import android.app.Application
import androidx.work.Configuration
import com.uditw.papernotes.di.AppContainer
import com.uditw.papernotes.sync.SyncWorker

class PaperNotesApp : Application(), Configuration.Provider {

    override fun onCreate() {
        super.onCreate()
        AppContainer.get(this)
        // Schedule the periodic sync; KEEP policy means we don't displace an existing schedule.
        SyncWorker.schedule(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
