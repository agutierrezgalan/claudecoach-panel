@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.storage

import coach.data.notebook.CuadernoStore
import coach.data.notebook.LocalKey

/** Copia del cuaderno, cola sin conexión y casillas de hoy en IndexedDB (texto JSON; la clave es el nombre de [LocalKey]). */
internal class IndexedDbCuadernoStore : CuadernoStore {
    override suspend fun read(key: LocalKey): String? =
        IndexedDb.withStore(IndexedDb.NOTEBOOK_STORE, IndexedDb.READ_ONLY) { it.get(key.name) }?.assumeType<JsString>()?.toString()

    override suspend fun write(key: LocalKey, value: String) {
        IndexedDb.withStore(IndexedDb.NOTEBOOK_STORE, IndexedDb.READ_WRITE) { it.put(value.toJsString(), key.name) }
    }

    override suspend fun clear() {
        IndexedDb.withStore(IndexedDb.NOTEBOOK_STORE, IndexedDb.READ_WRITE) { it.clear() }
    }
}
