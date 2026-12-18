@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

/** Id nuevo para un bloque o ejercicio creado aquí (también sin red): UUID aleatorio. */
internal fun randomId(): String = js("globalThis.crypto.randomUUID()")
