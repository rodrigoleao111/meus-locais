package com.rodrigoleao.meuslocais

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.test.platform.app.InstrumentationRegistry

/** Texto de um recurso do app (os testes conferem o que o usuário lê, sem copiar strings). */
fun str(@StringRes id: Int, vararg args: Any): String =
    InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

/** O rótulo que o PixelButton exibe (sempre em caixa alta). */
fun button(@StringRes id: Int): String = str(id).uppercase()

/** Alvos de toque que só têm `onClickLabel` (estrela e "i" do card, botões de ícone). */
fun hasClickLabel(label: String) = SemanticsMatcher("onClickLabel == \"$label\"") {
    it.config.getOrNull(SemanticsActions.OnClick)?.label == label
}

/** Um texto dentro de um diálogo — o mesmo rótulo pode existir também na tela por trás. */
fun hasTextInDialog(text: String) = hasText(text) and hasAnyAncestor(isDialog())
