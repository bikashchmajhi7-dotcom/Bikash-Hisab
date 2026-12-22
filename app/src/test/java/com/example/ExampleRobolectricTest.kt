package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.ExpenseEntity
import com.example.data.repository.ExpenseRepository
import com.example.util.AppFormatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: ExpenseRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ExpenseRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Bikash Hisab", appName)
    }

    @Test
    fun `AppFormatters handles payment normalization, escaping, and date bounds`() {
        assertEquals("UPI", AppFormatters.normalizePaymentMethodKey("UPI (GPay/PhonePe...)"))
        assertEquals("UPI", AppFormatters.normalizePaymentMethodKey("bKash / Nagad / UPI"))
        assertEquals("Cash", AppFormatters.normalizePaymentMethodKey("Cash"))

        assertEquals("&lt;b&gt;A &amp; B&lt;/b&gt;", AppFormatters.escapeHtml("<b>A & B</b>"))
        assertEquals("Tea \"\"Special\"\"", AppFormatters.escapeCsv("Tea \"Special\""))

        val swappedBounds = AppFormatters.getDateBounds("custom", "2026-10-30", "2026-10-01")
        assertEquals("2026-10-01", swappedBounds.startDate)
        assertEquals("2026-10-30", swappedBounds.endDate)

        assertEquals(1, AppFormatters.getPeriodDayCount("today"))
        assertTrue(AppFormatters.getPeriodDayCount("last_month") in 28..31)

        assertEquals(2, AppFormatters.dayOfWeekSun0(2026, 10, 20))
        assertTrue(AppFormatters.isWeekendIsoDate("2026-10-17"))
        assertTrue(AppFormatters.isWeekendIsoDate("2026-10-18"))
        assertFalse(AppFormatters.isWeekendIsoDate("2026-10-20"))
        assertEquals("2026-02-28", AppFormatters.minusDaysIso("2026-03-01", 1))
        assertEquals("2024-02-29", AppFormatters.minusDaysIso("2024-03-01", 1))
        assertEquals("03/05/2026", AppFormatters.formatDateDisplay("2026-05-03"))
        assertEquals("03/05", AppFormatters.formatDateShort("2026-05-03"))
        assertEquals("01:05 PM", AppFormatters.formatTime12h("13:05"))
        assertEquals("12:15 AM", AppFormatters.formatTime12h("00:15"))
        assertEquals("₹ 1,250", AppFormatters.formatAmount(1250.0, "₹"))
    }

    @Test
    fun `repository ensures categories, deduplicates notifications, and clears all data`() = runBlocking {
        repository.ensureDefaultCategories()
        val categories = repository.allCategories.first()
        assertTrue(categories.isNotEmpty())

        repository.insertExpense(
            ExpenseEntity(
                amount = 250.0,
                categoryId = categories.first().id,
                description = "Lunch",
                expenseDate = "2026-10-20",
                expenseTime = "13:00",
                paymentMethod = "UPI (GPay/PhonePe...)"
            )
        )
        repository.insertBudget(
            BudgetEntity(
                budgetType = "monthly",
                amount = 5000.0,
                periodStart = "2026-10-01",
                periodEnd = "2026-10-31",
                warningThreshold = 75
            )
        )

        val firstInsert = repository.insertNotificationIfNew(
            title = "Budget Alert",
            message = "Reached 75%",
            type = "budget_warning",
            dedupeKey = "budget_1_warn_75"
        )
        val duplicateInsert = repository.insertNotificationIfNew(
            title = "Budget Alert",
            message = "Reached 75%",
            type = "budget_warning",
            dedupeKey = "budget_1_warn_75"
        )
        assertTrue(firstInsert)
        assertFalse(duplicateInsert)

        repository.clearAllData()
        assertTrue(repository.allExpenses.first().isEmpty())
        assertTrue(repository.allBudgets.first().isEmpty())
        assertTrue(repository.allNotifications.first().isEmpty())
    }

    @Test
    fun `AppStrings language_setting omits parenthesis suffix`() {
        assertEquals("App Language", com.example.util.AppStrings.t("language_setting", "en"))
        assertEquals("অ্যাপের ভাষা পরিবর্তন", com.example.util.AppStrings.t("language_setting", "bn"))
    }

    @Test
    fun `NotesStore persists attachments and text formatting options`() {
        val store = com.example.data.preferences.NotesStore(context)
        store.clearAll()

        val note = com.example.data.preferences.UserNote(
            id = "rich_note_1",
            title = "Dokan",
            content = "11/12 -- 130",
            imagePaths = listOf("/tmp/photo1.jpg", "/tmp/note_sketch_1.png"),
            audioClips = listOf(
                com.example.data.preferences.NoteAudioClip(
                    id = "clip_1",
                    filePath = "/tmp/note_audio_1.m4a",
                    durationMs = 12_500L
                )
            ),
            bodyFontSize = "LG",
            bodyBold = true,
            bodyItalic = true,
            bodyAlign = "CENTER"
        )
        store.saveNotes(listOf(note))

        val loaded = store.loadNotes().firstOrNull { it.id == "rich_note_1" }
        assertEquals(listOf("/tmp/photo1.jpg", "/tmp/note_sketch_1.png"), loaded?.imagePaths)
        assertEquals(1, loaded?.audioClips?.size)
        assertEquals(12_500L, loaded?.audioClips?.firstOrNull()?.durationMs)
        assertEquals("LG", loaded?.bodyFontSize)
        assertEquals(true, loaded?.bodyBold)
        assertEquals(true, loaded?.bodyItalic)
        assertEquals("CENTER", loaded?.bodyAlign)
        assertEquals("00:12", com.example.util.NoteMediaHelper.formatDuration(12_500L))

        store.addCustomCategory("Dokan")
        store.addCustomCategory("Medical")
        store.addCustomCategory("dokan") // case-insensitive deduplication
        assertEquals(listOf("Dokan", "Medical"), store.loadCustomCategories())
        store.renameCustomCategory("Dokan", "My Shop")
        assertEquals(listOf("My Shop", "Medical"), store.loadCustomCategories())
        store.removeCustomCategory("Medical")
        assertEquals(listOf("My Shop"), store.loadCustomCategories())
        store.saveCustomCategories(emptyList())

        store.clearAll()
    }

    @Test
    fun `RecentlyDeletedStore preserves payloads, expires items after 30 days, and removes cleanly`() {
        val trash = com.example.data.preferences.RecentlyDeletedStore(context)
        com.example.data.preferences.RecentlyDeletedStore.clearInMemoryCacheForTest()
        trash.clearAll()

        val now = 1_700_000_000_000L
        val exp = ExpenseEntity(
            id = 42L,
            amount = 320.0,
            currency = "INR",
            categoryId = "cat_food",
            description = "Evening snacks",
            expenseDate = "2026-12-16",
            expenseTime = "18:30",
            paymentMethod = "UPI",
            photoPath = "/tmp/receipt_42.jpg"
        )
        val note = com.example.data.preferences.UserNote(
            id = "note_trash_1",
            title = "Shop Dues",
            content = "Milk 60",
            imagePaths = listOf("/tmp/note_1.jpg")
        )
        val freshExpItem = com.example.data.preferences.RecentlyDeletedItem(
            id = "trash_fresh_exp",
            type = com.example.data.preferences.DeletedItemType.EXPENSE,
            title = exp.description,
            subtitle = exp.expenseDate,
            amount = exp.amount,
            currencySymbol = "₹",
            payloadJson = com.example.data.preferences.RecentlyDeletedStore.encodeExpense(exp),
            deletedAtMs = now - 2L * 86_400_000L
        )
        val expiredNoteItem = com.example.data.preferences.RecentlyDeletedItem(
            id = "trash_old_note",
            type = com.example.data.preferences.DeletedItemType.NOTE,
            title = note.title,
            subtitle = note.content,
            payloadJson = com.example.data.preferences.RecentlyDeletedStore.encodeNote(note),
            deletedAtMs = now - com.example.data.preferences.RecentlyDeletedStore.RETENTION_MS - 1_000L
        )

        trash.saveItems(listOf(freshExpItem, expiredNoteItem))
        val loadResult = trash.loadWithExpiredCleanup(nowMs = now)
        assertEquals(1, loadResult.activeItems.size)
        assertEquals(1, loadResult.expiredItems.size)
        assertEquals("trash_fresh_exp", loadResult.activeItems.first().id)

        val decodedExp = com.example.data.preferences.RecentlyDeletedStore.decodeExpense(loadResult.activeItems.first().payloadJson)
        assertEquals(320.0, decodedExp?.amount ?: 0.0, 0.01)
        assertEquals("/tmp/receipt_42.jpg", decodedExp?.photoPath)
        assertEquals(28, com.example.data.preferences.RecentlyDeletedStore.daysRemaining(freshExpItem.deletedAtMs, now))

        val (removed, remaining) = trash.removeItem("trash_fresh_exp", nowMs = now)
        assertEquals("trash_fresh_exp", removed?.id)
        assertTrue(remaining.isEmpty())

        // Self Attendance items must never be stored in Recently Deleted
        val attendanceTrashItem = com.example.data.preferences.RecentlyDeletedItem(
            id = "trash_att_1",
            type = com.example.data.preferences.DeletedItemType.ATTENDANCE,
            title = "Attendance · 2026-12-16",
            subtitle = "Present",
            payloadJson = "[{\"date\":\"2026-12-16\",\"status\":\"P\"}]",
            deletedAtMs = now
        )
        val salaryTrashItem = com.example.data.preferences.RecentlyDeletedItem(
            id = "trash_sal_1",
            type = com.example.data.preferences.DeletedItemType.SALARY_ADJUSTMENT,
            title = "Advance",
            subtitle = "Advance",
            amount = 500.0,
            payloadJson = "{\"id\":\"s1\",\"type\":\"ADVANCE\",\"amount\":500,\"date\":\"2026-12-16\"}",
            deletedAtMs = now
        )
        assertTrue(trash.addItem(attendanceTrashItem).isEmpty())
        assertTrue(trash.addItem(salaryTrashItem).isEmpty())
        assertTrue(trash.saveItems(listOf(attendanceTrashItem, salaryTrashItem, freshExpItem)).map { it.id } == listOf("trash_fresh_exp"))
        trash.clearAll()

        val audioFile = com.example.util.NoteMediaHelper.createAudioClipFile(context)
        assertTrue(audioFile.name.endsWith(".m4a"))
        assertTrue(audioFile.parentFile?.exists() == true)

        assertEquals("Recently Deleted", com.example.util.AppStrings.t("recently_deleted", "en"))
        assertEquals("সম্প্রতি মুছে ফেলা", com.example.util.AppStrings.t("recently_deleted", "bn"))
    }

    @Test
    fun `UserPreferences persists offline pending backup queue and sync timestamp across restarts`() {
        val prefsA = com.example.data.preferences.UserPreferences(context)
        prefsA.clearPendingAutoBackupFlags()
        prefsA.updateLastSyncedMillis(null)

        assertFalse(prefsA.getPendingAutoBackupFlags().hasAny)
        assertEquals(null, prefsA.getLastSyncedMillis())

        prefsA.updatePendingAutoBackupFlags(full = false, attendance = true, notes = true)
        prefsA.updateLastSyncedMillis(1_765_900_000_000L)

        // Simulate reading from a fresh ViewModel/process restart
        val prefsB = com.example.data.preferences.UserPreferences(context)
        val loadedFlags = prefsB.getPendingAutoBackupFlags()
        assertFalse(loadedFlags.fullBackup)
        assertTrue(loadedFlags.attendanceBackup)
        assertTrue(loadedFlags.notesBackup)
        assertTrue(loadedFlags.hasAny)
        assertEquals(1_765_900_000_000L, prefsB.getLastSyncedMillis())

        prefsB.clearPendingAutoBackupFlags()
        prefsB.updateLastSyncedMillis(null)
        assertFalse(com.example.data.preferences.UserPreferences(context).getPendingAutoBackupFlags().hasAny)

        // Generation-safe clear: if a new edit happens while a snapshot is uploading, keep that flag pending
        val snap1 = prefsB.markPendingAutoBackup(notesOnly = true)
        assertTrue(snap1.notesBackup)
        prefsB.markPendingAutoBackup(selfAttendanceOnly = true)
        val snapWithNewNoteEdit = prefsB.markPendingAutoBackup(notesOnly = true)
        assertTrue(snapWithNewNoteEdit.notesGen > snap1.notesGen)

        val remainingAfterFirstUpload = prefsB.clearPendingBackupIfUnchanged(
            clearedFull = false,
            clearedAtt = false,
            clearedNotes = true,
            snapshot = snap1
        )
        // Notes had a newer generation so notesBackup stays true; attendance also stays true
        assertTrue(remainingAfterFirstUpload.notesBackup)
        assertTrue(remainingAfterFirstUpload.attendanceBackup)

        val remainingAfterFullUpload = prefsB.clearPendingBackupIfUnchanged(
            clearedFull = true,
            clearedAtt = false,
            clearedNotes = true,
            snapshot = snapWithNewNoteEdit
        )
        assertFalse(remainingAfterFullUpload.hasAny)
        prefsB.clearPendingAutoBackupFlags()
    }

    @Test
    fun `UserPreferences enforces salted password setup and verification for data wipe`() {
        val prefs = com.example.data.preferences.UserPreferences(context)
        prefs.clearWipePasswordForTest()

        assertFalse(prefs.hasWipePassword())
        assertFalse(prefs.verifyWipePassword(""))
        assertFalse(prefs.verifyWipePassword("anything"))

        // Rejects too-short passwords
        assertFalse(prefs.setWipePassword("123"))
        assertFalse(prefs.hasWipePassword())

        // Accepts valid password & persists across instances
        assertTrue(prefs.setWipePassword("Bikash@2026"))
        val reloadedPrefs = com.example.data.preferences.UserPreferences(context)
        assertTrue(reloadedPrefs.hasWipePassword())
        assertTrue(reloadedPrefs.settings.value.hasWipePassword)

        // Blocks empty and wrong passwords
        assertFalse(reloadedPrefs.verifyWipePassword(""))
        assertFalse(reloadedPrefs.verifyWipePassword("wrong_pass"))

        // Allows matching password
        assertTrue(reloadedPrefs.verifyWipePassword("Bikash@2026"))

        // Password change rejects wrong current password and accepts matching one
        assertFalse(reloadedPrefs.changeWipePassword("wrong_old", "NewPass#99"))
        assertTrue(reloadedPrefs.changeWipePassword("Bikash@2026", "NewPass#99"))
        assertFalse(reloadedPrefs.verifyWipePassword("Bikash@2026"))
        assertTrue(reloadedPrefs.verifyWipePassword("NewPass#99"))

        reloadedPrefs.clearWipePasswordForTest()
    }

    @Test
    fun `NotesStore persists per-photo and per-voice captions and sums all rupee amounts accurately`() {
        val store = com.example.data.preferences.NotesStore(context)
        store.clearAll()

        val note = com.example.data.preferences.UserNote(
            id = "rupee_sum_note_1",
            title = "Dokan ₹100 advance",
            content = "11/12 -- ₹130\n14/12 -- ₹ 135.50",
            imagePaths = listOf("/tmp/photo_1.jpg", "/tmp/photo_2.jpg"),
            imageCaptions = mapOf(
                "/tmp/photo_1.jpg" to "Bill 1 ₹800",
                "/tmp/photo_2.jpg" to "Bill 2 ₹450.25"
            ),
            imageSizes = mapOf(
                "/tmp/photo_1.jpg" to "SM",
                "/tmp/photo_2.jpg" to "LG"
            ),
            audioClips = listOf(
                com.example.data.preferences.NoteAudioClip(
                    id = "v1",
                    filePath = "/tmp/voice_1.m4a",
                    durationMs = 5_000L,
                    caption = "Voice balance ₹৫০.২৫ and ₹.50"
                )
            ),
            checklistItems = listOf(
                com.example.data.preferences.NoteChecklistItem(id = "c1", text = "Milk ₹45", checked = false),
                com.example.data.preferences.NoteChecklistItem(id = "c2", text = "11/12 -- 999 (no symbol)", checked = true)
            ),
            photoSize = "SM"
        )
        store.saveNotes(listOf(note))

        val loaded = store.loadNotes().firstOrNull { it.id == "rupee_sum_note_1" }!!
        assertEquals("SM", loaded.photoSize)
        assertEquals("SM", loaded.imageSizes["/tmp/photo_1.jpg"])
        assertEquals("LG", loaded.imageSizes["/tmp/photo_2.jpg"])
        assertEquals("Bill 1 ₹800", loaded.imageCaptions["/tmp/photo_1.jpg"])
        assertEquals("Bill 2 ₹450.25", loaded.imageCaptions["/tmp/photo_2.jpg"])
        assertEquals("Voice balance ₹৫০.২৫ and ₹.50", loaded.audioClips.first().caption)

        val sumResult = com.example.data.preferences.computeUserNoteRupeeSum(loaded)
        // 100 + 130 + 135.50 + 800 + 450.25 + 50.25 + 0.50 + 45 = 1711.50
        assertEquals(8, sumResult.matchCount)
        assertEquals(1711.50, sumResult.total, 0.0001)

        // Numbers without ₹ symbol must not be included
        val noRupee = com.example.data.preferences.computeNoteRupeeSum("11/12 -- 130\n14/12 -- 135\nBudget ₹")
        assertEquals(0, noRupee.matchCount)
        assertEquals(0.0, noRupee.total, 0.0001)

        store.clearAll()
    }

    @Test
    fun `NoteUndoHistory restores deleted photos, voice clips, checklist items, and erased text`() {
        val undo = com.example.data.preferences.NoteUndoHistory()
        assertFalse(undo.canUndo)

        val initialSnapshot = com.example.data.preferences.NoteEditorSnapshot(
            title = "Dokan",
            content = "Milk ₹50",
            category = "Personal",
            colorKey = "DEFAULT",
            isPinned = false,
            isChecklist = true,
            checklistItems = listOf(
                com.example.data.preferences.NoteChecklistItem(id = "c1", text = "Sugar ₹45", checked = false)
            ),
            imagePaths = listOf("/tmp/p1.jpg", "/tmp/p2.jpg"),
            imageCaptions = mapOf("/tmp/p1.jpg" to "Bill ₹300"),
            imageSizes = mapOf("/tmp/p1.jpg" to "SM", "/tmp/p2.jpg" to "LG"),
            audioClips = listOf(
                com.example.data.preferences.NoteAudioClip(id = "v1", filePath = "/tmp/v1.m4a", durationMs = 4000L, caption = "Voice ₹20")
            ),
            photoSize = "SM"
        )

        // 1. Delete text chunk
        val bannerText = undo.recordTextEdit(
            beforeSnapshot = initialSnapshot,
            fieldKey = "body",
            oldText = "Milk ₹50",
            newText = "Milk",
            nowMs = 1_000L
        )
        assertTrue(bannerText != null && bannerText.showBanner)

        // 2. Delete photo + its caption
        val afterTextSnap = initialSnapshot.copy(content = "Milk")
        undo.pushStructural(afterTextSnap.copy(actionLabel = "Photo removed"))

        // 3. Delete voice clip
        val afterPhotoSnap = afterTextSnap.copy(
            imagePaths = listOf("/tmp/p2.jpg"),
            imageCaptions = emptyMap(),
            imageSizes = mapOf("/tmp/p2.jpg" to "LG")
        )
        undo.pushStructural(afterPhotoSnap.copy(actionLabel = "Voice note removed"))

        assertEquals(3, undo.count)

        val undoVoice = undo.popUndo()!!
        assertEquals("Voice note removed", undoVoice.actionLabel)
        assertEquals(1, undoVoice.audioClips.size)

        val undoPhoto = undo.popUndo()!!
        assertEquals("Photo removed", undoPhoto.actionLabel)
        assertEquals(listOf("/tmp/p1.jpg", "/tmp/p2.jpg"), undoPhoto.imagePaths)
        assertEquals("Bill ₹300", undoPhoto.imageCaptions["/tmp/p1.jpg"])
        assertEquals("SM", undoPhoto.imageSizes["/tmp/p1.jpg"])

        val undoText = undo.popUndo()!!
        assertEquals("Milk ₹50", undoText.content)
        assertFalse(undo.canUndo)
    }

    @Test
    fun `Complete backup serialization restores system theme, salted wipe password, trash, notes categories, AI memory, and Room data`() = kotlinx.coroutines.runBlocking {
        // 1. Settings & System theme + Salted Wipe Password export/restore
        val prefs = com.example.data.preferences.UserPreferences(context)
        prefs.clearWipePasswordForTest()
        prefs.updateTheme(isDark = true, isSystem = true)
        prefs.updateLanguage("bn")
        prefs.updateCurrency("BDT", "৳")
        assertTrue(prefs.setWipePassword("Secr3t#99"))

        val exportedSettings = prefs.exportSettingsJson()
        val exportedPassword = prefs.exportWipePasswordCredentials()
        assertTrue(!exportedPassword.saltHex.isNullOrBlank())
        assertEquals(64, exportedPassword.hashHex?.length)

        // Reset local prefs to simulate fresh install
        prefs.clearWipePasswordForTest()
        prefs.updateTheme(isDark = false, isSystem = false)
        prefs.updateLanguage("en")
        prefs.updateCurrency("INR", "₹")
        assertFalse(prefs.verifyWipePassword("Secr3t#99"))

        // Import from backup
        prefs.importSettingsJson(exportedSettings)
        prefs.restoreWipePasswordCredentials(exportedPassword.saltHex, exportedPassword.hashHex)
        assertTrue(prefs.settings.value.isSystemTheme)
        assertEquals("bn", prefs.settings.value.language)
        assertEquals("BDT", prefs.settings.value.currencyCode)
        assertTrue(prefs.hasWipePassword())
        assertTrue(prefs.verifyWipePassword("Secr3t#99"))
        prefs.clearWipePasswordForTest()

        // 2. Recently Deleted export & import
        val trashStore = com.example.data.preferences.RecentlyDeletedStore(context)
        trashStore.clearAll()
        val trashedExp = com.example.data.local.ExpenseEntity(
            id = 7,
            amount = 99.0,
            currency = "INR",
            categoryId = "cat_food",
            description = "Tea",
            expenseDate = "2026-12-18",
            expenseTime = "09:00",
            paymentMethod = "Cash"
        )
        trashStore.addItem(
            com.example.data.preferences.RecentlyDeletedItem(
                id = "trash_backup_1",
                type = com.example.data.preferences.DeletedItemType.EXPENSE,
                title = "Tea",
                subtitle = "2026-12-18 · Cash",
                amount = 99.0,
                currencySymbol = "₹",
                payloadJson = com.example.data.preferences.RecentlyDeletedStore.encodeExpense(trashedExp),
                deletedAtMs = System.currentTimeMillis()
            )
        )
        val trashBackup = trashStore.exportBackupSnapshot()
        trashStore.clearAll()
        assertEquals(0, trashStore.loadItems().size)
        val restoredTrash = trashStore.importBackupSnapshot(trashBackup)
        assertEquals(1, restoredTrash.size)
        assertEquals("Tea", restoredTrash.first().title)
        trashStore.clearAll()

        // 3. Notes + Custom Categories export & import
        val notesStore = com.example.data.preferences.NotesStore(context)
        notesStore.clearAll()
        notesStore.saveCustomCategories(listOf("Dokan", "Medical"))
        notesStore.saveNotes(
            listOf(
                com.example.data.preferences.UserNote(
                    id = "n_backup_1",
                    title = "Shop List",
                    content = "Rice ₹200",
                    category = "Dokan"
                )
            )
        )
        val notesBackup = notesStore.exportBackupSnapshot()
        notesStore.clearAll()
        notesStore.saveCustomCategories(emptyList())
        val restoredNotes = notesStore.importBackupSnapshot(notesBackup)
        assertEquals(1, restoredNotes.size)
        assertEquals(listOf("Dokan", "Medical"), notesStore.loadCustomCategories())
        notesStore.clearAll()
        notesStore.saveCustomCategories(emptyList())

        // 4. AI Memory export & import
        val aiMemory = com.example.data.preferences.AiMemoryStore(context)
        aiMemory.clearAll()
        aiMemory.saveHistory(
            listOf(com.example.data.preferences.AiChatTurn(isUser = true, text = "Hello!", emotion = "happy")),
            mood = "cheerful"
        )
        aiMemory.mergeLearnedFacts(emptyList(), listOf("Likes dark mode"))
        val memBackup = aiMemory.exportBackupSnapshot()
        aiMemory.clearAll()
        val restoredMem = aiMemory.importBackupSnapshot(memBackup)
        assertEquals(1, restoredMem.history.size)
        assertEquals("Hello!", restoredMem.history.first().text)
        assertEquals(listOf("Likes dark mode"), restoredMem.learnedFacts)
        assertEquals("cheerful", restoredMem.recentMood)
        aiMemory.clearAll()

        // 5. Full Room restore (categories, recurring, notifications, expenses, budgets)
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.local.AppDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = com.example.data.repository.ExpenseRepository(db)
            val customCat = com.example.data.local.CategoryEntity(
                id = "cat_dokan",
                name = "Dokan",
                nameBn = "দোকান",
                icon = "ShoppingBag",
                colorHex = "#10B981",
                subcategoriesJson = "[]"
            )
            val rec = com.example.data.local.RecurringEntity(
                title = "Rent",
                amount = 5000.0,
                categoryId = "cat_dokan"
            )
            val notif = com.example.data.local.NotificationEntity(
                title = "Alert",
                message = "Test alert",
                type = "system"
            )
            repo.restoreFullCloudBackup(
                expenses = listOf(trashedExp.copy(id = 0, categoryId = "cat_dokan")),
                budgets = listOf(
                    com.example.data.local.BudgetEntity(
                        budgetType = "monthly",
                        amount = 10000.0,
                        periodStart = "2026-12-01",
                        periodEnd = "2026-12-31",
                        warningThreshold = 80
                    )
                ),
                categories = listOf(customCat),
                recurring = listOf(rec),
                notifications = listOf(notif)
            )
            assertEquals(1, repo.allCategories.first().size)
            assertEquals("cat_dokan", repo.allCategories.first().first().id)
            assertEquals(1, repo.allRecurring.first().size)
            assertEquals(1, repo.allNotifications.first().size)
            assertEquals(1, repo.allExpenses.first().size)
            assertEquals(1, repo.allBudgets.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `ReminderRescheduleReceiver schedules daily alarm on boot when enabled and skips when disabled`() {
        val prefs = com.example.data.preferences.UserPreferences(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val shadowAlarmManager = org.robolectric.Shadows.shadowOf(alarmManager)
        val receiver = com.example.util.ReminderRescheduleReceiver()

        com.example.util.NotificationHelper.cancelDailyReminder(context)
        prefs.updateDailyReminder(enabled = false)
        receiver.onReceive(context, android.content.Intent(android.content.Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(shadowAlarmManager.scheduledAlarms.isEmpty())

        prefs.updateNotificationsEnabled(true)
        prefs.updateDailyReminder(enabled = true, hour = 20, minute = 30)
        receiver.onReceive(context, android.content.Intent(android.content.Intent.ACTION_BOOT_COMPLETED))
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())

        com.example.util.NotificationHelper.cancelDailyReminder(context)
        prefs.updateDailyReminder(enabled = false)
    }
}



