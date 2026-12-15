package com.rodrigoleao.meuslocais.domain.model

/**
 * Uma release publicada do app, com o que é preciso para baixar o APK e conferir que chegou inteiro.
 *
 * @property sizeBytes tamanho do APK; 0 quando a release não informa.
 * @property sha256 resumo SHA-256 do APK em hexadecimal minúsculo; `null` quando a release não informa.
 */
data class AppRelease(
    val version: AppVersion,
    val apkUrl: String,
    val sizeBytes: Long = 0,
    val sha256: String? = null,
)
