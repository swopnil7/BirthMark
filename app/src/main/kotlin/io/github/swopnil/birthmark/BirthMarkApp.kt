package io.github.swopnil.birthmark

import android.app.Application
import io.github.swopnil.birthmark.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class BirthMarkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        System.setProperty(
            "net.time4j.base.ResourceLoader",
            "io.github.swopnil.birthmark.core.calendar.Time4JResourceLoader",
        )
        startKoin {
            androidContext(this@BirthMarkApp)
            modules(appModule)
        }
    }
}
