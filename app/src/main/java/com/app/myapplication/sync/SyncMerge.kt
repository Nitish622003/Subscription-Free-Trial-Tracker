package com.app.myapplication.sync

import java.util.UUID

/**
 * Pure, deterministic merge logic for v1.1 sync. No Android / network deps.
 * Rules:
 *  - Last-write-wins by [SyncRecord.updatedAtEpochMs]; ties keep the local record (stable).
 *  - Tombstones ([SyncRecord.deleted]) win over older edits and lose to newer edits.
 *  - New identity is [SyncRecord.clientId] (UUID); legacy local rows without one get one on first sync.
 */
object SyncMerge {

    fun newClientId(): String = UUID.randomUUID().toString()

    fun merge(local: List<SyncRecord>, remote: List<SyncRecord>): List<SyncRecord> {
        val byId = LinkedHashMap<String, SyncRecord>()
        for (record in local) byId[record.clientId] = record
        for (record in remote) {
            val existing = byId[record.clientId]
            if (existing == null || record.updatedAtEpochMs > existing.updatedAtEpochMs) {
                byId[record.clientId] = record
            }
        }
        return byId.values.sortedBy { it.clientId }
    }

    fun liveRecords(merged: List<SyncRecord>): List<SyncRecord> =
        merged.filter { !it.deleted && it.item != null }

    fun isNewer(a: SyncRecord, b: SyncRecord): Boolean = a.updatedAtEpochMs > b.updatedAtEpochMs

    internal val endMarker = true
}