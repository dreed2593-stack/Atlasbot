package com.atlasbot

import android.app.Application
import org.opencv.android.OpenCVLoader

class BotApp : Application() {
    override fun onCreate() {
        super.onCreate()
        OpenCVLoader.initLocal()
    }
}
