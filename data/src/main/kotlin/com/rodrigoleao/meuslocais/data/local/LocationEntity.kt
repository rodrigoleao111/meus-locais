package com.rodrigoleao.meuslocais.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Linha da tabela `locations`. Espelha o modelo de domínio `Location`, mas é um detalhe do Room. */
@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mapsUrl: String,
    val destination: String?,
    val latitude: Double?,
    val longitude: Double?,
    val iconId: String,
    val isFavorite: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    /** `TravelMode.id`. A migração 1→2 preenche `driving` nos locais que já existiam. */
    @ColumnInfo(defaultValue = "driving") val travelMode: String = "driving",
)
