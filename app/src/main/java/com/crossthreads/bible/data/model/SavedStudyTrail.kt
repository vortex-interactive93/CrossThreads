package com.crossthreads.bible.data.model

data class SavedStudyTrail(
    val id: String,
    val title: String,
    val createdAtEpochMs: Long,
    val stops: List<TrailStop>,
    val noteSummary: String = ""
) {
    val startStop: TrailStop?
        get() = stops.firstOrNull()

    val endStop: TrailStop?
        get() = stops.lastOrNull()

    val titleLabel: String
        get() = if (title.isNotBlank()) title else {
            if (stops.isNotEmpty()) {
                val first = stops.first()
                val last = stops.last()
                if (stops.size == 1) first.displayLabel else "${first.shortLabel} → ${last.shortLabel}"
            } else "Untitled Trail"
        }
}
