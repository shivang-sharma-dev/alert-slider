package com.alertslider.macro

import android.app.Application
import com.alertslider.macro.di.AppContainer

class AlertSliderApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
