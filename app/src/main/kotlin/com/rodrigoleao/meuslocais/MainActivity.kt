package com.rodrigoleao.meuslocais

import android.content.Intent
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

        // Só na primeira criação: ao girar a tela o mesmo intent volta, e não deve abrir o cadastro de novo.
        if (savedInstanceState == null) handleSharedText(intent)

        setContent {
            val mode by viewModel.themeMode.collectAsStateWithLifecycle()
            val sharedText by viewModel.sharedText.collectAsStateWithLifecycle()
            MeusLocaisTheme(mode ?: ThemeMode.NIGHT) {
                AppRoot(sharedText = sharedText, onSharedTextHandled = viewModel::onSharedTextHandled)
            }
        }
    }

    /** O app já estava aberto e o usuário compartilhou outro local pelo Maps. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedText(intent)
    }

    private fun handleSharedText(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isNotEmpty()) viewModel.onSharedText(text)
    }
}
