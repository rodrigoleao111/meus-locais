package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class ObserveGridColumnsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<GridColumns> = repository.gridColumns
}

class SetGridColumnsUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(columns: GridColumns) = repository.setGridColumns(columns)
}
