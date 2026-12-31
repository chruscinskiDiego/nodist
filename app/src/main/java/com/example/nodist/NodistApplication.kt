package com.example.nodist

import android.app.Application
import com.example.nodist.service.DailyResetScheduler

class NodistApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DailyResetScheduler.schedule(this)
    }
}
