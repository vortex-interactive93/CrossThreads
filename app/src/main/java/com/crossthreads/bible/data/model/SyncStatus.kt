package com.crossthreads.bible.data.model

enum class SyncState {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED,
    SYNC_FAILED
}

data class CloudSyncMeta(
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val lastSyncedEpochMs: Long? = null,
    val remoteId: String? = null,
    val authorDisplayName: String? = null,
    val shareCode: String? = null
)
