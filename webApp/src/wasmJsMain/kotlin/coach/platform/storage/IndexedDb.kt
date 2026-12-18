@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.storage

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Base IndexedDB de la app (contrato: no cambies nombres ni versión sin migración).
 * Versión 3: almacén «s» (token de sesión) y «nb» (cuaderno: copia, cola y casillas).
 * Si IndexedDB falla (modo privado, bloqueado), se comporta como vacía: nunca rompe la app.
 */
internal object IndexedDb {
    const val SESSION_STORE = "s"
    const val NOTEBOOK_STORE = "nb"
    const val READ_ONLY = "readonly"
    const val READ_WRITE = "readwrite"

    private const val NAME = "claudecoach"
    private const val VERSION = 3

    /** Almacén de la clave AES de versiones antiguas: se borra al migrar. */
    private const val LEGACY_KEY_STORE = "k"

    /** Una operación en un almacén; null si no hay resultado o algo falla. */
    suspend fun withStore(store: String, mode: String, operation: (IDBObjectStore) -> IDBRequest): JsAny? {
        val db = open() ?: return null
        return try {
            suspendCancellableCoroutine { continuation ->
                val request = try {
                    operation(db.transaction(store, mode).objectStore(store))
                } catch (e: Throwable) {
                    continuation.resume(null)
                    return@suspendCancellableCoroutine
                }
                request.onsuccess = { continuation.resume(request.result) }
                request.onerror = { continuation.resume(null) }
            }
        } finally {
            db.close()
        }
    }

    private suspend fun open(): IDBDatabase? {
        val factory = globalIndexedDb() ?: return null
        return suspendCancellableCoroutine { continuation ->
            val request = try {
                factory.open(NAME, VERSION)
            } catch (e: Throwable) {
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }
            request.onupgradeneeded = { request.result?.assumeType<IDBDatabase>()?.let(::migrate) }
            request.onsuccess = { continuation.resume(request.result?.assumeType<IDBDatabase>()) }
            request.onerror = { continuation.resume(null) }
        }
    }

    private fun migrate(db: IDBDatabase) {
        for (store in listOf(SESSION_STORE, NOTEBOOK_STORE)) {
            if (!db.objectStoreNames.contains(store)) db.createObjectStore(store)
        }
        if (db.objectStoreNames.contains(LEGACY_KEY_STORE)) db.deleteObjectStore(LEGACY_KEY_STORE)
    }
}
