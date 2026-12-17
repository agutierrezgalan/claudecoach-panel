@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform

import coach.data.DeviceClock
/** Hora y fecha local del dispositivo. */
object BrowserClock : DeviceClock {
    override fun now(): Long = nowMillis().toLong()
    override fun today(): String = localToday()
}

private fun localToday(): String = js(
    "(() => { const d = new Date(); return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + " +
        "String(d.getDate()).padStart(2, '0'); })()",
)

/** Id nuevo para un bloque o ejercicio creado aquí (también sin red): UUID aleatorio. */
fun randomId(): String = js("globalThis.crypto.randomUUID()")

/** ¿Hay red? Y aviso cuando cambia (eventos online/offline del navegador). */
object Connectivity {
    fun online(): Boolean = navigatorOnLine()

    fun onChange(listener: (Boolean) -> Unit) {
        addConnectivityListener { online -> listener(online) }
    }
}

private fun navigatorOnLine(): Boolean = js("globalThis.navigator?.onLine ?? true")

private fun addConnectivityListener(cb: (Boolean) -> Unit) {
    js("globalThis.addEventListener('online', () => cb(true)); globalThis.addEventListener('offline', () => cb(false));")
}

/**
 * Service worker (resources/sw.js): guarda la app para abrirla sin red. Solo en https o localhost; si el
 * navegador no lo admite o falla, la app funciona igual (solo con red).
 */
fun registerServiceWorker() {
    js(
        "(() => { const n = globalThis.navigator; if (!n || !n.serviceWorker || !globalThis.isSecureContext) return; " +
            "n.serviceWorker.register('sw.js', { scope: './' }).catch(() => {}); })()",
    )
}

/** Ejecuta [action] dentro de [ms] milisegundos (temporizador del navegador). */
fun later(ms: Int, action: () -> Unit) {
    kotlinx.browser.window.setTimeout({
        action()
        null
    }, ms)
}
