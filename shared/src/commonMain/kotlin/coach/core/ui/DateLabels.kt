package coach.core.ui

/** Fechas ISO («2026-11-26») para leer. Cada plataforma usa su formateador local; en web, Intl en español. */
interface DateLabels {
    /** «jue, 26 nov» */
    fun day(iso: String): String

    /** «26 nov» */
    fun shortDay(iso: String): String
}
