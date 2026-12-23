package com.crossthreads.bible

import android.app.Application
import com.crossthreads.bible.di.AppContainer

class CrossThreadsApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
