package com.rodrigoleao.meuslocais.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.AppRelease
import com.rodrigoleao.meuslocais.domain.usecase.CheckForUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DownloadUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.UpdateCheckResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Em que ponto está a atualização. [Idle] é "nada para mostrar": o diálogo está fechado. */
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data object CheckFailed : UpdateUiState
    data class Available(val release: AppRelease) : UpdateUiState

    /** [total] é 0 enquanto o servidor não informa o tamanho. */
    data class Downloading(val release: AppRelease, val downloaded: Long, val total: Long) : UpdateUiState
    data class ReadyToInstall(val release: AppRelease, val apk: File) : UpdateUiState
    data class DownloadFailed(val release: AppRelease) : UpdateUiState
}

/**
 * Conduz "Verificar atualizações": procura a release, avisa, baixa o APK e entrega o arquivo para a
 * tela abrir o instalador. Só age quando a tela pede; nada acontece sozinho nem em segundo plano.
 */
@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val checkForUpdate: CheckForUpdateUseCase,
    private val downloadUpdate: DownloadUpdateUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    /** A verificação ou o download em curso; só um de cada vez. */
    private var job: Job? = null

    fun check() {
        if (job?.isActive == true) return
        _state.value = UpdateUiState.Checking
        job = viewModelScope.launch {
            _state.value = when (val result = checkForUpdate()) {
                UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
                UpdateCheckResult.Failed -> UpdateUiState.CheckFailed
                is UpdateCheckResult.Available -> UpdateUiState.Available(result.release)
            }
        }
    }

    /** Baixa a release avisada (ou tenta de novo depois de uma falha). Nos outros estados não faz nada. */
    fun download() {
        val release = when (val current = _state.value) {
            is UpdateUiState.Available -> current.release
            is UpdateUiState.DownloadFailed -> current.release
            else -> return
        }
        if (job?.isActive == true) return
        _state.value = UpdateUiState.Downloading(release, downloaded = 0, total = 0)
        job = viewModelScope.launch {
            val apk = downloadUpdate(release) { downloaded, total ->
                // O andamento chega de outra thread: só vale se ainda estamos baixando (o usuário pode ter cancelado).
                _state.update { if (it is UpdateUiState.Downloading) it.copy(downloaded = downloaded, total = total) else it }
            }
            _state.value = if (apk != null) UpdateUiState.ReadyToInstall(release, apk) else UpdateUiState.DownloadFailed(release)
        }
    }

    /** Fecha o diálogo; se estava procurando ou baixando, cancela (o download pela metade é apagado). */
    fun dismiss() {
        job?.cancel()
        job = null
        _state.value = UpdateUiState.Idle
    }
}
