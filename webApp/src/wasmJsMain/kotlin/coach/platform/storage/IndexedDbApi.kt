@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.storage

import org.w3c.dom.events.Event

// Declaraciones tipadas de la parte de IndexedDB que usa la app (solo lo que se llama).

internal external interface IDBFactory : JsAny {
    fun open(name: String, version: Int): IDBOpenDBRequest
}

internal external interface IDBRequest : JsAny {
    val result: JsAny?
    var onsuccess: ((Event) -> Unit)?
    var onerror: ((Event) -> Unit)?
}

internal external interface IDBOpenDBRequest : IDBRequest {
    var onupgradeneeded: ((Event) -> Unit)?
}

internal external interface DOMStringList : JsAny {
    fun contains(name: String): Boolean
}

internal external interface IDBDatabase : JsAny {
    val objectStoreNames: DOMStringList
    fun createObjectStore(name: String): JsAny
    fun deleteObjectStore(name: String)
    fun transaction(storeName: String, mode: String): IDBTransaction
    fun close()
}

internal external interface IDBTransaction : JsAny {
    fun objectStore(name: String): IDBObjectStore
}

internal external interface IDBObjectStore : JsAny {
    fun get(key: String): IDBRequest
    fun put(value: JsAny, key: String): IDBRequest
    fun delete(key: String): IDBRequest
    fun clear(): IDBRequest
}

/** IndexedDB del navegador; null si no existe (algunos modos privados). */
internal fun globalIndexedDb(): IDBFactory? = js("globalThis.indexedDB ?? null")

/** Única conversión sin comprobar: IndexedDB devuelve `result` sin tipo. */
internal fun <T : JsAny> JsAny.assumeType(): T = unsafeCast()
