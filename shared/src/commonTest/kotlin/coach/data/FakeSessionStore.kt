package coach.data

class FakeSessionStore(var stored: SessionToken? = null) : SessionStore {
    var clears = 0
    override suspend fun load(): SessionToken? = stored
    override suspend fun save(token: SessionToken) {
        stored = token
    }
    override suspend fun clear() {
        clears++
        stored = null
    }
}
