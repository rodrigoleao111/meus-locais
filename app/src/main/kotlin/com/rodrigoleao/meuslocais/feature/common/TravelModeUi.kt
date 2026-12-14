package com.rodrigoleao.meuslocais.feature.common

import androidx.annotation.StringRes
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.Sprite
import com.rodrigoleao.meuslocais.domain.model.TravelMode

/** O texto que a interface mostra para cada modo de transporte (o mesmo na seleção e nos detalhes). */
@StringRes
fun TravelMode.labelRes(): Int = when (this) {
    TravelMode.DRIVING -> R.string.travel_driving
    TravelMode.WALKING -> R.string.travel_walking
    TravelMode.TRANSIT -> R.string.travel_transit
    TravelMode.BICYCLING -> R.string.travel_bicycling
}

/** O glifo 9x9 de cada modo. */
fun TravelMode.glyph(): Sprite = when (this) {
    TravelMode.DRIVING -> GlyphArt.CAR
    TravelMode.WALKING -> GlyphArt.WALK
    TravelMode.TRANSIT -> GlyphArt.BUS
    TravelMode.BICYCLING -> GlyphArt.BIKE
}
