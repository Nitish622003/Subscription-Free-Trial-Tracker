package com.app.myapplication

import android.app.Application
import android.util.Log
import androidx.work.Configuration

/**
 * WorkManager is initialized on demand from [workManagerConfiguration]: the manifest
 * removes the eager `androidx.startup` initializer so scheduling never races startup.
 */
class RenewalsApplication : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()
}
