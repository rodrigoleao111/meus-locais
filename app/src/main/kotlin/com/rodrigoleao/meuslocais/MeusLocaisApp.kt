package com.rodrigoleao.meuslocais

import android.app.Application
import com.rodrigoleao.meuslocais.core.shortcuts.LauncherShortcutsSync
import com.rodrigoleao.meuslocais.core.widget.FavoritesWidgetSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MeusLocaisApp : Application() {

    @Inject lateinit var launcherShortcutsSync: LauncherShortcutsSync

    @Inject lateinit var favoritesWidgetSync: FavoritesWidgetSync

    override fun onCreate() {
        super.onCreate()
        launcherShortcutsSync.start()
        favoritesWidgetSync.start()
    }
}
