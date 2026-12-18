@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

/** Fecha ISO -> «jue, 26 nov» ([long]) o «26 nov», con Intl del navegador en español. */
@Suppress("UnusedParameter") // los parámetros se usan dentro de js("...")
internal fun dateLabelEs(iso: String, long: Boolean): String = js(
    "new Date(iso.slice(0, 10) + 'T12:00:00').toLocaleDateString('es-ES', long ? " +
        "{ weekday: 'short', day: 'numeric', month: 'short' } : { day: 'numeric', month: 'short' })",
)
