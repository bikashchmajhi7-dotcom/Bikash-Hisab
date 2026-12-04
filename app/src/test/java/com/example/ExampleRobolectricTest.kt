package com.example

import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.ExpenseEntity
import com.example.data.remote.configureAppCheck
import com.example.data.repository.ExpenseRepository
import com.example.util.AppFormatters
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        context.getSharedPreferences("bikash_appcheck_meta", Context.MODE_PRIVATE)
            .edit().clear().commit()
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
    fun `configureAppCheck clears stale debug token when launched standalone`() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        debugPrefs.edit()
            .putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", "stale-random-uuid")
            .commit()

        configureAppCheck(context, Intent())

        assertNull(debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))
    }

    @Test
    fun `configureAppCheck persists harness debug token synchronously`() {
        val expectedToken = "11111111-2222-3333-4444-555555555555"
        val launchIntent = Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", expectedToken)

        configureAppCheck(context, launchIntent)

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = context.getSharedPreferences("bikash_appcheck_meta", Context.MODE_PRIVATE)
        assertEquals(
            expectedToken,
            debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
        )
        assertTrue(metaPrefs.getBoolean("has_intent_debug_token", false))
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
    fun `BengaliVoiceAnnouncer builds natural Bengali Boss confirmation phrases`() {
        val single = com.example.util.BengaliVoiceAnnouncer.buildExpenseAddedMessage(
            description = "দুপুরের খাবার",
            categoryNameBn = "খাবার",
            amount = 150.0,
            currencyCode = "INR"
        )
        assertEquals("আরে বস, দুপুরের খাবার, ১৫০ টাকা অ্যাড করে দিয়েছি!", single)

        val defaultPlaceholder = com.example.util.BengaliVoiceAnnouncer.buildExpenseAddedMessage(
            description = "Daily Expense",
            categoryNameBn = "যাতায়াত",
            amount = 80.0,
            currencyCode = "BDT"
        )
        assertEquals("আরে বস, যাতায়াত, ৮০ টাকা অ্যাড করে দিয়েছি!", defaultPlaceholder)

        val multi = com.example.util.BengaliVoiceAnnouncer.buildMultipleExpensesAddedMessage(
            items = listOf("চা" to 30.0, "নাশতা" to 120.0),
            currencyCode = "BDT"
        )
        assertEquals("আরে বস, চা ৩০ টাকা, নাশতা ১২০ টাকা, মোট ১৫০ টাকা অ্যাড করে দিয়েছি!", multi)

        val budget = com.example.util.BengaliVoiceAnnouncer.buildBudgetAddedMessage(
            budgetType = "monthly",
            categoryNameBn = null,
            amount = 5000.0,
            currencyCode = "INR"
        )
        assertEquals("আরে বস, মাসিক বাজেট ৫০০০ টাকা অ্যাড করে দিয়েছি!", budget)

        val category = com.example.util.BengaliVoiceAnnouncer.buildCategoryAddedMessage("চিকিৎসা")
        assertEquals("আরে বস, নতুন ক্যাটাগরি চিকিৎসা অ্যাড করে দিয়েছি!", category)

        val recurring = com.example.util.BengaliVoiceAnnouncer.buildRecurringAddedMessage("বাসা ভাড়া", 12000.0, "BDT")
        assertEquals("আরে বস, নিয়মিত খরচ বাসা ভাড়া, ১২০০০ টাকা অ্যাড করে দিয়েছি!", recurring)
    }

    @Test
    fun `BabyWakeWordListener detects Baby wake word and extracts command`() {
        assertTrue(com.example.util.BabyWakeWordListener.containsWakeWord("বেবী"))
        assertNull(com.example.util.BabyWakeWordListener.extractCommandAfterWakeWord("বেবী"))

        assertTrue(com.example.util.BabyWakeWordListener.containsWakeWord("হেই বেবী আজকে চা ৩০ টাকা"))
        assertEquals(
            "আজকে চা ৩০ টাকা",
            com.example.util.BabyWakeWordListener.extractCommandAfterWakeWord("হেই বেবী আজকে চা ৩০ টাকা")
        )

        assertTrue(com.example.util.BabyWakeWordListener.containsWakeWord("Baby open reports"))
        assertEquals(
            "open reports",
            com.example.util.BabyWakeWordListener.extractCommandAfterWakeWord("Baby open reports")
        )

        assertFalse(com.example.util.BabyWakeWordListener.containsWakeWord("আজকে চা ৩০ টাকা"))
    }
}

