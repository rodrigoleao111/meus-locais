package com.rodrigoleao.meuslocais.feature.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.IconPicker
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTopBar

/** Tela de escolha do ícone: tocar em um deles já confirma e volta para o formulário. */
@Composable
fun IconSelectionScreen(
    selectedId: String,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        PixelTopBar(title = stringResource(R.string.icons_title), onBack = onBack)
        IconPicker(
            selectedId = selectedId,
            onSelect = onSelect,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
        )
    }
}
