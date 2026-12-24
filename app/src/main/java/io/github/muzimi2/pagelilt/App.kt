package io.github.muzimi2.pagelilt

import android.app.Application
import io.github.muzimi2.pagelilt.data.db.Db
import io.github.muzimi2.pagelilt.data.settings.CurrentBook
import io.github.muzimi2.pagelilt.data.settings.Settings
import io.github.muzimi2.pagelilt.data.settings.StartupSettings
import io.github.muzimi2.pagelilt.playback.Speech
import io.github.muzimi2.pagelilt.tts.ProviderRegistry
import io.github.muzimi2.pagelilt.tts.system.SystemTtsLog

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Db.init(this)
        SystemTtsLog.init(this)
        ProviderRegistry.init(this)
        Settings.init(this)
        StartupSettings.init(this)
        CurrentBook.init(this)
        Speech.init(this)
    }
}
