package com.example

import com.example.data.preferences.NoteAudioClip
import com.example.data.preferences.NoteChecklistItem
import com.example.data.preferences.UserNote
import com.example.data.preferences.areNotesEquivalentIgnoringTimestamps
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesStoreTest {

    @Test
    fun identicalNoteWithDifferentTimestampsIsEquivalent() {
        val original = UserNote(
            id = "note-1",
            title = "Dokan",
            content = "11/12 -- ₹130",
            category = "Finance",
            colorKey = "MINT",
            isPinned = true,
            isChecklist = false,
            checklistItems = emptyList(),
            imagePaths = listOf("/tmp/photo1.jpg"),
            imageCaptions = mapOf("/tmp/photo1.jpg" to "Receipt"),
            imageSizes = mapOf("/tmp/photo1.jpg" to "MD"),
            audioClips = listOf(NoteAudioClip(id = "a1", filePath = "/tmp/a1.m4a", durationMs = 2000L, caption = "Voice")),
            photoSize = "MD",
            createdAtMs = 1_000L,
            updatedAtMs = 1_000L
        )
        val reopenedUnchanged = original.copy(
            title = "  Dokan  ",
            content = "11/12 -- ₹130   ",
            imageSizes = emptyMap(), // MD default when unset
            createdAtMs = 1_000L,
            updatedAtMs = 99_999L
        )

        assertTrue(areNotesEquivalentIgnoringTimestamps(original, reopenedUnchanged))
    }

    @Test
    fun legacyAfterPhotosAndVoiceMigrationWithoutUserEditIsEquivalent() {
        val legacyNote = UserNote(
            id = "note-2",
            title = "Legacy",
            content = "Main body",
            afterPhotosContent = "Below photo",
            afterVoiceContent = "Below voice",
            imagePaths = listOf("/tmp/p1.jpg"),
            audioClips = listOf(NoteAudioClip(id = "c1", filePath = "/tmp/c1.m4a", durationMs = 1500L)),
            createdAtMs = 500L,
            updatedAtMs = 500L
        )
        val migratedUnedited = legacyNote.copy(
            afterPhotosContent = "",
            afterVoiceContent = "",
            imageCaptions = mapOf("/tmp/p1.jpg" to "Below photo"),
            audioClips = listOf(
                NoteAudioClip(
                    id = "c1",
                    filePath = "/tmp/c1.m4a",
                    durationMs = 1500L,
                    caption = "Below voice"
                )
            ),
            updatedAtMs = 2_500L
        )

        assertTrue(areNotesEquivalentIgnoringTimestamps(legacyNote, migratedUnedited))
    }

    @Test
    fun blankChecklistItemsDoNotCountAsChangeWhenChecklistDisabled() {
        val original = UserNote(
            id = "note-3",
            title = "List",
            isChecklist = false,
            checklistItems = emptyList()
        )
        val withBlankRow = original.copy(
            isChecklist = true,
            checklistItems = listOf(NoteChecklistItem(id = "i1", text = "   ", checked = false))
        )

        assertTrue(areNotesEquivalentIgnoringTimestamps(original, withBlankRow))
    }

    @Test
    fun realContentOrPropertyChangesAreDetected() {
        val original = UserNote(
            id = "note-4",
            title = "Dokan",
            content = "Line 1",
            category = "Work",
            colorKey = "DEFAULT",
            isPinned = false,
            checklistItems = listOf(NoteChecklistItem(id = "c1", text = "Milk", checked = false)),
            isChecklist = true
        )

        assertFalse(areNotesEquivalentIgnoringTimestamps(original, original.copy(title = "Dokan 2")))
        assertFalse(areNotesEquivalentIgnoringTimestamps(original, original.copy(content = "Line 1\nLine 2")))
        assertFalse(areNotesEquivalentIgnoringTimestamps(original, original.copy(category = "Finance")))
        assertFalse(areNotesEquivalentIgnoringTimestamps(original, original.copy(colorKey = "MINT")))
        assertFalse(areNotesEquivalentIgnoringTimestamps(original, original.copy(isPinned = true)))
        assertFalse(
            areNotesEquivalentIgnoringTimestamps(
                original,
                original.copy(checklistItems = listOf(NoteChecklistItem(id = "c1", text = "Milk", checked = true)))
            )
        )
        assertFalse(
            areNotesEquivalentIgnoringTimestamps(
                original,
                original.copy(imagePaths = listOf("/tmp/new.jpg"))
            )
        )
    }
}
