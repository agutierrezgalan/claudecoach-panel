@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

import kotlinx.browser.window

/** Ejecuta [action] dentro de [ms] milisegundos (temporizador del navegador). */
internal fun later(ms: Int, action: () -> Unit) {
    window.setTimeout({
        action()
        null
    }, ms)
}
