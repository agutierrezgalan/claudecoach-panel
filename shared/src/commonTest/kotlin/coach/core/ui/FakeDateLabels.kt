package coach.core.ui

/** Fechas legibles de mentira y deterministas: «día 2026-11-26» y «11-26». */
object FakeDateLabels : DateLabels {
    override fun day(iso: String): String = "día $iso"

    override fun shortDay(iso: String): String = iso.substring(5)
}
