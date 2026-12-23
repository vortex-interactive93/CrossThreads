package com.crossthreads.bible.data.repository

import android.content.Context
import com.crossthreads.bible.data.model.PerspectiveLens
import com.crossthreads.bible.data.model.StudyNote

class GuidedPerspectivesRepository(
    context: Context,
    private val studyNoteRepo: StudyNoteRepository = StudyNoteRepository(context)
) {

    fun getNotesForLens(lens: PerspectiveLens): List<StudyNote> {
        val list = mutableListOf<StudyNote>()
        lens.sampleKeys.forEach { key ->
            val note = studyNoteRepo.getStudyNote(key)
            if (note != null) {
                list.add(note)
            }
        }
        return list
    }

    fun getTopNoteForLens(lens: PerspectiveLens): StudyNote? {
        return getNotesForLens(lens).firstOrNull()
    }
}
