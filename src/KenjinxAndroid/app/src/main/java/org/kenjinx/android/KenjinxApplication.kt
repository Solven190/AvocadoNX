package org.kenjinx.android

import android.app.Application
import android.content.Context
import java.io.File

class KenjinxApplication : Application() {
    init {
        instance = this
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        AppLocale.applySavedLocale(this)
    }

    fun getPublicFilesDir(): File = getExternalFilesDir(null) ?: filesDir

    companion object {
        lateinit var instance: KenjinxApplication
            private set

        val context: Context get() = instance.applicationContext
    }
}
