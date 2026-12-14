package com.rodrigoleao.meuslocais

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.core.designsystem.theme.MeusLocaisTheme
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.navigation.AppRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Segura a abertura do sistema até o tema salvo ser lido, para não piscar no tema errado.
        splash.setKeepOnScreenCondition { viewModel.themeMode.value == null }
        enableEdgeToEdge()

        setContent {
            val mode by viewModel.themeMode.collectAsStateWithLifecycle()
            MeusLocaisTheme(mode ?: ThemeMode.NIGHT) {
                AppRoot()
            }
        }
    }
}
