@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform

import coach.data.SessionStore
import coach.data.SessionToken

/**
 * Guarda el token de sesión en IndexedDB (no en localStorage). Si IndexedDB falla (modo privado,
 * bloqueado), se comporta como «sin sesión»: se vuelve a pedir Face ID, nunca rompe la app.
 */
class IndexedDbSessionStore(private val entry: String = "session") : SessionStore {

    override suspend fun load(): SessionToken? =
        IndexedDb.withStore(IndexedDb.SESSION, "readonly") { it.get(entry) }?.let { SessionToken(it.assumeType<JsString>().toString()) }

    override suspend fun save(token: SessionToken) {
        IndexedDb.withStore(IndexedDb.SESSION, "readwrite") { it.put(token.value.toJsString(), entry) }
    }

    override suspend fun clear() {
        IndexedDb.withStore(IndexedDb.SESSION, "readwrite") { it.delete(entry) }
    }
}
