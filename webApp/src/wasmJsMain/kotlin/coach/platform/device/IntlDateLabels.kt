@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

import coach.core.ui.DateLabels

/** Fechas con Intl del navegador, en español. */
internal object IntlDateLabels : DateLabels {
    override fun day(iso: String): String = dateLabelEs(iso, long = true)

    override fun shortDay(iso: String): String = dateLabelEs(iso, long = false)
}

/** Fecha ISO -> «jue, 26 nov» ([long]) o «26 nov». A mediodía, para que la zona horaria no cambie el día. */
@Suppress("UnusedParameter") // los parámetros se usan dentro de js("...")
private fun dateLabelEs(iso: String, long: Boolean): String = js(
    "new Date(iso.slice(0, 10) + 'T12:00:00').toLocaleDateString('es-ES', long ? " +
        "{ weekday: 'short', day: 'numeric', month: 'short' } : { day: 'numeric', month: 'short' })",
)
