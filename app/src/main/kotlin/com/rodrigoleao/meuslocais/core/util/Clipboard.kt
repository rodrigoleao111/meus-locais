package com.rodrigoleao.meuslocais.core.util

import android.content.ClipboardManager
import android.content.Context

/**
 * Texto atualmente na área de transferência, ou `null` se estiver vazia. Só deve ser chamado a
 * partir de um toque do usuário: desde o Android 10 apenas o app em primeiro plano pode ler.
 */
fun Context.readClipboardText(): String? {
    val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = manager.primaryClip?.takeIf { it.itemCount > 0 } ?: return null
    return clip.getItemAt(0).coerceToText(this)?.toString()
}
