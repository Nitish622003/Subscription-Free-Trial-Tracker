package com.app.myapplication.sync

/**
 * Remote-store abstraction for v1.1 sync. The local (Room) database stays the
 * source of truth offline; an implementation (e.g. Firestore) plugs in later
 * without changing UI/ViewModel code. [NoOpSyncEngine] ships in v1.1 backend
 * layer until google-services.json / Firestore rules are in place.
 */
interface SyncEngine {
    suspend fun push(records: List<SyncRecord>)
    suspend fun pull(sinceEpochMs: Long): List<SyncRecord>
}

/** Default until a remote store is configured: sync is a no-op, app stays fully offline. */
object NoOpSyncEngine : SyncEngine {
    override suspend fun push(records: List<SyncRecord>) { /* no-op */ }
    override suspend fun pull(sinceEpochMs: Long): List<SyncRecord> = emptyList()
}

internal val syncEngineEndMarker = true