package com.rodrigoleao.meuslocais

import android.app.Application
import com.rodrigoleao.meuslocais.core.shortcuts.LauncherShortcutsSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MeusLocaisApp : Application() {

    @Inject lateinit var launcherShortcutsSync: LauncherShortcutsSync

    override fun onCreate() {
        super.onCreate()
        launcherShortcutsSync.start()
    }
}
