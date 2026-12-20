package com.example.acceltest

import android.app.Application
import android.content.Context
import com.example.acceltest.di.AppContainer

/**
 * Application entry point; owns the app-wide dependency container.
 */
class AccelTestApplication : Application() {

    /** App-wide dependency container, created once for the process lifetime. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Convenience accessor for the app-wide dependency container. */
val Context.appContainer: AppContainer
    get() = (applicationContext as AccelTestApplication).container
