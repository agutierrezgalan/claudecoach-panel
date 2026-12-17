@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Base IndexedDB de la app. Versión 3: «s» (token de sesión) y «nb» (cuaderno: copia, cola y casillas).
 * Todos los almacenes abren la base con la misma versión y la misma migración.
 * Si IndexedDB falla (modo privado, bloqueado), se comporta como vacía: nunca rompe la app.
 */
internal object IndexedDb {
    private const val NAME = "claudecoach"
    private const val VERSION = 3
    const val SESSION = "s"
    const val NOTEBOOK = "nb"

    private suspend fun open(): IDBDatabase? {
        val factory = globalIndexedDb() ?: return null
        return suspendCancellableCoroutine { cont ->
            val req = try {
                factory.open(NAME, VERSION)
            } catch (e: Throwable) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }
            req.onupgradeneeded = {
                val db = req.result?.assumeType<IDBDatabase>()
                if (db != null) {
                    for (s in listOf(SESSION, NOTEBOOK)) if (!db.objectStoreNames.contains(s)) db.createObjectStore(s)
                    if (db.objectStoreNames.contains("k")) db.deleteObjectStore("k") // clave AES antigua
                }
            }
            req.onsuccess = { cont.resume(req.result?.assumeType<IDBDatabase>()) }
            req.onerror = { cont.resume(null) }
        }
    }

    /** Una operación en un almacén; null si no hay resultado o algo falla. */
    suspend fun withStore(store: String, mode: String, op: (IDBObjectStore) -> IDBRequest): JsAny? {
        val db = open() ?: return null
        return try {
            suspendCancellableCoroutine { cont ->
                val request = try {
                    op(db.transaction(store, mode).objectStore(store))
                } catch (e: Throwable) {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }
                request.onsuccess = { cont.resume(request.result) }
                request.onerror = { cont.resume(null) }
            }
        } finally {
            db.close()
        }
    }
}
