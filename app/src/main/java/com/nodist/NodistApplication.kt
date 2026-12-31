package com.nodist

import android.app.Application
import com.nodist.di.AppContainer
import com.nodist.service.DailyResetWorker

class NodistApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DailyResetWorker.schedule(this)
    }
}
