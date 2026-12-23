package com.crossthreads.bible.data.model

data class CommunityTrailReflection(
    val reflectionId: String,
    val trailId: String,
    val canonicalKey: String,
    val authorName: String,
    val contentText: String,
    val upvoteCount: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val syncMeta: CloudSyncMeta = CloudSyncMeta()
)
