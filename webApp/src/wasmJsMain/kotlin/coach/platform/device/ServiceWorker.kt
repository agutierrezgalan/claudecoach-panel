@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

/**
 * Service worker (resources/sw.js): guarda la app para abrirla sin red. Solo en https o localhost; si el
 * navegador no lo admite o falla, la app funciona igual (solo con red).
 */
internal fun registerServiceWorker() {
    js(
        "(() => { const n = globalThis.navigator; if (!n || !n.serviceWorker || !globalThis.isSecureContext) return; " +
            "n.serviceWorker.register('sw.js', { scope: './' }).catch(() => {}); })()",
    )
}
