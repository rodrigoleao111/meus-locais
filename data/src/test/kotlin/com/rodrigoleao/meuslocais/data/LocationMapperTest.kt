package com.rodrigoleao.meuslocais.data

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.data.mapper.toDomain
import com.rodrigoleao.meuslocais.data.mapper.toEntity
import com.rodrigoleao.meuslocais.domain.model.Location
import org.junit.Test

class LocationMapperTest {

    private val full = Location(
        id = 7,
        name = "Academia",
        mapsUrl = "https://maps.app.goo.gl/abc",
        destination = "Academia Central",
        latitude = -23.55,
        longitude = -46.63,
        iconId = "gym",
        isFavorite = true,
        sortOrder = 3,
        createdAt = 100,
        updatedAt = 200,
    )

    @Test
    fun `ida e volta entre dominio e entidade preserva todos os campos`() {
        assertThat(full.toEntity().toDomain()).isEqualTo(full)
    }

    @Test
    fun `campos opcionais nulos sao preservados`() {
        val sparse = full.copy(destination = null, latitude = null, longitude = null)

        assertThat(sparse.toEntity().toDomain()).isEqualTo(sparse)
    }
}
