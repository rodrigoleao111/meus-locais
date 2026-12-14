package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError

enum class NameError {
    EMPTY,
    TOO_LONG,
}

/** Resultado de cadastrar ou editar um local. */
sealed interface SaveLocationResult {
    data class Success(val id: Long) : SaveLocationResult

    /** Pelo menos um campo é inválido; o campo válido vem como `null`. */
    data class Invalid(val nameError: NameError?, val linkError: MapsLinkError?) : SaveLocationResult

    /** Só na edição: o local não existe mais (foi excluído). */
    data object NotFound : SaveLocationResult
}
