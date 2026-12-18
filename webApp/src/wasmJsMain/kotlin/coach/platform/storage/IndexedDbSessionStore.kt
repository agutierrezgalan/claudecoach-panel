@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.storage

import coach.data.SessionStore
import coach.data.SessionToken

/**
 * Guarda el token de sesión en IndexedDB (no en localStorage). Si IndexedDB falla (modo privado,
 * bloqueado), se comporta como «sin sesión»: se vuelve a pedir Face ID, nunca rompe la app.
 */
internal class IndexedDbSessionStore : SessionStore {
    override suspend fun load(): SessionToken? = IndexedDb.withStore(IndexedDb.SESSION_STORE, IndexedDb.READ_ONLY) { it.get(SESSION_KEY) }
        ?.let { SessionToken(it.assumeType<JsString>().toString()) }

    override suspend fun save(token: SessionToken) {
        IndexedDb.withStore(IndexedDb.SESSION_STORE, IndexedDb.READ_WRITE) { it.put(token.value.toJsString(), SESSION_KEY) }
    }

    override suspend fun clear() {
        IndexedDb.withStore(IndexedDb.SESSION_STORE, IndexedDb.READ_WRITE) { it.delete(SESSION_KEY) }
    }

    private companion object {
        /** Clave del token en el almacén «s» (contrato). */
        const val SESSION_KEY = "session"
    }
}
