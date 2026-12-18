@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

/** Aviso cuando vuelve o se va la red (eventos online/offline del navegador). */
internal object Connectivity {
    fun onChange(listener: (isOnline: Boolean) -> Unit) {
        addConnectivityListener { isOnline -> listener(isOnline) }
    }
}

@Suppress("UnusedParameter") // se usa dentro de js("...")
private fun addConnectivityListener(callback: (Boolean) -> Unit) {
    js(
        "globalThis.addEventListener('online', () => callback(true)); " +
            "globalThis.addEventListener('offline', () => callback(false));",
    )
}
