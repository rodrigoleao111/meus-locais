package com.rodrigoleao.meuslocais.domain.model

/**
 * Número de versão no formato `major.minor.patch`, comparável.
 *
 * Lê tanto o `versionName` do app (`1.1.0`, `1.1.0-debug`) quanto a etiqueta de uma release (`v1.2.0`):
 * o que vier depois do número é ignorado, e as partes que faltam valem zero.
 */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

    override fun toString() = "$major.$minor.$patch"

    companion object {
        // Até 9 dígitos por parte, para o número sempre caber num Int; mais que isso não é versão.
        private val PATTERN = Regex("""^[vV]?(\d{1,9})(?!\d)(?:\.(\d{1,9})(?!\d))?(?:\.(\d{1,9})(?!\d))?""")

        /** @return a versão, ou `null` se o texto não começa com um número. */
        fun parse(raw: String): AppVersion? {
            val (major, minor, patch) = PATTERN.find(raw.trim())?.destructured ?: return null
            return AppVersion(major.toInt(), minor.toIntOrNull() ?: 0, patch.toIntOrNull() ?: 0)
        }
    }
}
