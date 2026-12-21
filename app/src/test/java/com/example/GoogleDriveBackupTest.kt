package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BudgetEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.LocalBackupManager
import com.example.data.preferences.AiMemoryBackupSnapshot
import com.example.data.preferences.NotesBackupSnapshot
import com.example.data.preferences.RecentlyDeletedBackupSnapshot
import com.example.data.preferences.SelfAttendanceBackupSnapshot
import com.example.data.preferences.WipePasswordCredentials
import com.example.data.remote.AppStateBackupSnapshot
import com.example.data.remote.GmailAccountUser
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.GoogleDriveBackupRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleDriveBackupTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("bikash_gmail_session", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `GoogleAuthManager starts signed out and requires sign-in for Drive token`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val authManager = GoogleAuthManager(context)
        assertNull(authManager.currentUser())
        assertNull(authManager.observeAuthState().value)

        val tokenResult = authManager.obtainDriveAccessToken(allowInteractiveConsent = false)
        assertTrue(tokenResult.isFailure)
    }

    @Test
    fun `GoogleAuthManager restores saved Gmail session and clears on signOut`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        context.getSharedPreferences("bikash_gmail_session", Context.MODE_PRIVATE)
            .edit()
            .putString("uid", "google-sub-12345")
            .putString("email", "bikash.tester@gmail.com")
            .putString("display_name", "Bikash Tester")
            .putString("photo_url", "https://example.com/avatar.png")
            .commit()

        val authManager = GoogleAuthManager(context)
        val user = authManager.currentUser()
        assertNotNull(user)
        assertEquals("google-sub-12345", user?.uid)
        assertEquals("bikash.tester@gmail.com", user?.email)
        assertEquals("Bikash Tester", user?.displayName)
        assertEquals(Uri.parse("https://example.com/avatar.png"), user?.photoUrl)

        authManager.signOut(context)
        assertNull(authManager.currentUser())
        assertNull(authManager.observeAuthState().value)
    }

    @Test
    fun `LocalBackupManager exportToFile and importFromFile preserve full app state and wipe password`() {
        val backupManager = LocalBackupManager(context)
        val tempZip = File(context.cacheDir, "test_drive_archive.zip")
        if (tempZip.exists()) tempZip.delete()

        val expenses = listOf(
            ExpenseEntity(
                id = 10L,
                amount = 450.0,
                currency = "BDT",
                categoryId = "cat_food",
                description = "Iftar",
                expenseDate = "2026-12-20",
                expenseTime = "18:10",
                paymentMethod = "Cash"
            )
        )
        val budgets = listOf(
            BudgetEntity(
                id = 2L,
                budgetType = "monthly",
                categoryId = null,
                amount = 15000.0,
                periodStart = "2026-12-01",
                periodEnd = "2026-12-31"
            )
        )
        val appState = AppStateBackupSnapshot(
            aiMemory = AiMemoryBackupSnapshot(recentMood = "happy"),
            settingsJson = """{"currencyCode":"BDT"}""",
            wipePassword = WipePasswordCredentials(saltHex = "abcd", hashHex = "1234")
        )

        val exportRes = backupManager.exportToFile(
            destZipFile = tempZip,
            expenses = expenses,
            budgets = budgets,
            selfAttendance = SelfAttendanceBackupSnapshot(title = "Office", dayCount = 4),
            notes = NotesBackupSnapshot(notesJson = "[]", noteCount = 2),
            recentlyDeleted = RecentlyDeletedBackupSnapshot(itemCount = 1),
            appState = appState
        )
        assertTrue(exportRes.isSuccess)
        assertTrue(tempZip.exists() && tempZip.length() > 0L)

        val importRes = backupManager.importFromFile(tempZip)
        assertTrue(importRes.isSuccess)
        val payload = importRes.getOrThrow()
        assertEquals(1, payload.expenses.size)
        assertEquals("Iftar", payload.expenses.first().description)
        assertEquals(1, payload.budgets.size)
        assertEquals("Office", payload.selfAttendanceSnapshot?.title)
        assertEquals("abcd", payload.wipePasswordSalt)
        assertEquals("1234", payload.wipePasswordHash)

        tempZip.delete()
    }

    @Test
    fun `GoogleDriveBackupRepository fails cleanly when signed out`() = runBlocking {
        val repo = GoogleDriveBackupRepository(context)
        val restoreRes = repo.restoreFromCloud(allowInteractiveConsent = false)
        assertTrue(restoreRes.isFailure)
        val statusRes = repo.fetchSyncStatus()
        assertTrue(statusRes.isFailure)
    }
}
