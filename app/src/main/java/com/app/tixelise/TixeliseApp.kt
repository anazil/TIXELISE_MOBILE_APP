package com.app.tixelise

import android.app.Application
import com.app.tixelise.di.ServiceLocator

class TixeliseApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
