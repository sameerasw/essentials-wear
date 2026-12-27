package com.sameerasw.essentials

import android.app.Application
import com.sameerasw.essentials.services.GlanceUpdater

class EssentialsWearApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GlanceUpdater.start(this)
    }
}
