package io.github.localtv

import android.app.Application
import io.github.localtv.ui.utils.SP

class MyTVApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        AppGlobal.context = applicationContext
        AppGlobal.cacheDir = applicationContext.cacheDir
        SP.init(applicationContext)
    }
}
