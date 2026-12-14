package com.rodrigoleao.meuslocais.core.designsystem.sprites

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.domain.model.Location

/** Um ícone que o usuário pode escolher. O [id] é o que fica salvo em `Location.iconId`. */
@Immutable
class IconOption(val id: String, @StringRes val label: Int, val sprite: Sprite)

/** Biblioteca inicial de ícones, na ordem em que aparecem no seletor. */
object IconCatalog {

    val all: List<IconOption> = listOf(
        IconOption("home", R.string.icon_home, SpriteArt.HOME),
        IconOption("work", R.string.icon_work, SpriteArt.WORK),
        IconOption("restaurant", R.string.icon_restaurant, SpriteArt.RESTAURANT),
        IconOption("gym", R.string.icon_gym, SpriteArt.GYM),
        IconOption("shopping", R.string.icon_shopping, SpriteArt.SHOPPING),
        IconOption("hospital", R.string.icon_hospital, SpriteArt.HOSPITAL),
        IconOption("fuel", R.string.icon_fuel, SpriteArt.FUEL),
        IconOption("airport", R.string.icon_airport, SpriteArt.AIRPORT),
        IconOption("school", R.string.icon_school, SpriteArt.SCHOOL),
        IconOption("university", R.string.icon_university, SpriteArt.UNIVERSITY),
        IconOption("park", R.string.icon_park, SpriteArt.PARK),
        IconOption("beach", R.string.icon_beach, SpriteArt.BEACH),
        IconOption("market", R.string.icon_market, SpriteArt.MARKET),
        IconOption("pharmacy", R.string.icon_pharmacy, SpriteArt.PHARMACY),
        IconOption("bank", R.string.icon_bank, SpriteArt.BANK),
        IconOption("hotel", R.string.icon_hotel, SpriteArt.HOTEL),
        IconOption(Location.DEFAULT_ICON_ID, R.string.icon_other, SpriteArt.OTHER),
    )

    private val byId = all.associateBy { it.id }

    /** Um id desconhecido (ex.: de uma versão futura) cai no ícone "Outros" em vez de quebrar. */
    fun optionFor(id: String): IconOption = byId[id] ?: byId.getValue(Location.DEFAULT_ICON_ID)
}
