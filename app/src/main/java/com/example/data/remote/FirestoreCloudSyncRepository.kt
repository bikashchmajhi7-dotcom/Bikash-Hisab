package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.BudgetEntity
import com.example.data.local.ExpenseEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudSyncSummary(
    val syncedExpenseCount: Int = 0,
    val syncedBudgetCount: Int = 0,
    val lastSyncedMillis: Long? = null
)

data class CloudRestorePayload(
    val expenses: List<ExpenseEntity>,
    val budgets: List<BudgetEntity>
)

class FirestoreCloudSyncRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    private fun requireUserId(): String? {
        return try {
            Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun upsertUserProfile(currencyCode: String): Result<Long?> {
        val uid = requireUserId()
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val path = "users/$uid"

        return try {
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            val safeName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Bikash Hisab User"
            val safeCurrency = currencyCode.takeIf { it.isNotBlank() } ?: "INR"

            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName.take(120),
                    "currencyCode" to safeCurrency.take(10),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.email?.takeIf { it.isNotBlank() }?.let { updates["email"] = it.take(320) }
                user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { updates["photoUrl"] = it.take(1000) }
                docRef.update(updates).await()
                val lastSyncedTs = existingSnap.getTimestamp("lastSyncedAt")
                Result.success(lastSyncedTs?.toDate()?.time)
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "email" to user.email?.takeIf { it.isNotBlank() }?.take(320),
                    "displayName" to safeName.take(120),
                    "photoUrl" to user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(1000),
                    "currencyCode" to safeCurrency.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchSyncStatus(): Result<Long?> {
        val uid = requireUserId()
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            val ts = snap.getTimestamp("lastSyncedAt")
            Result.success(ts?.toDate()?.time)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun backupToCloud(
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        currencyCode: String
    ): Result<CloudSyncSummary> {
        val uid = requireUserId()
            ?: return Result.failure(IllegalStateException("Please sign in with Gmail first"))

        val userDocPath = "users/$uid"
        return try {
            upsertUserProfile(currencyCode).getOrThrow()

            val userRef = db.collection("users").document(uid)
            val expensesCol = userRef.collection("expenses")
            val budgetsCol = userRef.collection("budgets")

            // Clear stale cloud items that no longer exist locally
            val existingCloudExpenses = expensesCol.get().await()
            val localExpenseDocIds = expenses.map { "exp_${it.id}" }.toSet()
            for (doc in existingCloudExpenses.documents) {
                if (doc.id !in localExpenseDocIds) {
                    doc.reference.delete().await()
                }
            }

            val existingCloudExpenseMap = existingCloudExpenses.documents.associateBy { it.id }
            var syncedExpenses = 0
            for (exp in expenses) {
                if (exp.amount <= 0.0) continue
                val docId = "exp_${exp.id}"
                val existingDoc = existingCloudExpenseMap[docId]
                val docRef = expensesCol.document(docId)
                if (existingDoc != null && existingDoc.exists()) {
                    val updateMap = mutableMapOf<String, Any>(
                        "localId" to exp.id,
                        "amount" to exp.amount,
                        "currency" to exp.currency.ifBlank { currencyCode }.take(10),
                        "categoryId" to exp.categoryId.ifBlank { "cat_other" }.take(100),
                        "description" to exp.description.ifBlank { "Expense" }.take(500),
                        "expenseDate" to exp.expenseDate.take(20),
                        "expenseTime" to exp.expenseTime.ifBlank { "12:00" }.take(20),
                        "paymentMethod" to exp.paymentMethod.ifBlank { "Cash" }.take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    exp.subcategoryId?.takeIf { it.isNotBlank() }?.let { updateMap["subcategoryId"] = it.take(120) }
                    exp.notes?.takeIf { it.isNotBlank() }?.let { updateMap["notes"] = it.take(1000) }
                    docRef.update(updateMap).await()
                } else {
                    val createMap = mutableMapOf<String, Any?>(
                        "localId" to exp.id,
                        "userId" to uid,
                        "amount" to exp.amount,
                        "currency" to exp.currency.ifBlank { currencyCode }.take(10),
                        "categoryId" to exp.categoryId.ifBlank { "cat_other" }.take(100),
                        "subcategoryId" to exp.subcategoryId?.takeIf { it.isNotBlank() }?.take(120),
                        "description" to exp.description.ifBlank { "Expense" }.take(500),
                        "expenseDate" to exp.expenseDate.take(20),
                        "expenseTime" to exp.expenseTime.ifBlank { "12:00" }.take(20),
                        "paymentMethod" to exp.paymentMethod.ifBlank { "Cash" }.take(60),
                        "notes" to exp.notes?.takeIf { it.isNotBlank() }?.take(1000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(createMap).await()
                }
                syncedExpenses++
            }

            val existingCloudBudgets = budgetsCol.get().await()
            val localBudgetDocIds = budgets.map { "bud_${it.id}" }.toSet()
            for (doc in existingCloudBudgets.documents) {
                if (doc.id !in localBudgetDocIds) {
                    doc.reference.delete().await()
                }
            }

            val existingCloudBudgetMap = existingCloudBudgets.documents.associateBy { it.id }
            var syncedBudgets = 0
            for (b in budgets) {
                if (b.amount <= 0.0) continue
                val docId = "bud_${b.id}"
                val existingDoc = existingCloudBudgetMap[docId]
                val docRef = budgetsCol.document(docId)
                val safeType = if (b.budgetType == "category") "category" else "monthly"
                val safeThreshold = b.warningThreshold.coerceIn(0, 100)
                if (existingDoc != null && existingDoc.exists()) {
                    val updateMap = mutableMapOf<String, Any>(
                        "localId" to b.id,
                        "budgetType" to safeType,
                        "amount" to b.amount,
                        "periodStart" to b.periodStart.take(20),
                        "periodEnd" to b.periodEnd.take(20),
                        "warningThreshold" to safeThreshold,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    b.categoryId?.takeIf { it.isNotBlank() }?.let { updateMap["categoryId"] = it.take(100) }
                    docRef.update(updateMap).await()
                } else {
                    val createMap = mutableMapOf<String, Any?>(
                        "localId" to b.id,
                        "userId" to uid,
                        "budgetType" to safeType,
                        "categoryId" to b.categoryId?.takeIf { it.isNotBlank() }?.take(100),
                        "amount" to b.amount,
                        "periodStart" to b.periodStart.take(20),
                        "periodEnd" to b.periodEnd.take(20),
                        "warningThreshold" to safeThreshold,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(createMap).await()
                }
                syncedBudgets++
            }

            userRef.update(
                mapOf(
                    "lastSyncedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val nowMs = (userRef.get().await().get("lastSyncedAt") as? Timestamp)?.toDate()?.time
                ?: System.currentTimeMillis()
            Result.success(
                CloudSyncSummary(
                    syncedExpenseCount = syncedExpenses,
                    syncedBudgetCount = syncedBudgets,
                    lastSyncedMillis = nowMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    suspend fun restoreFromCloud(): Result<CloudRestorePayload> {
        val uid = requireUserId()
            ?: return Result.failure(IllegalStateException("Please sign in with Gmail first"))

        val expensesPath = "users/$uid/expenses"
        val budgetsPath = "users/$uid/budgets"

        return try {
            val expDocs = db.collection("users").document(uid).collection("expenses").get().await()
            val restoredExpenses = expDocs.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val amount = (data["amount"] as? Number)?.toDouble() ?: return@mapNotNull null
                if (amount <= 0.0) return@mapNotNull null
                ExpenseEntity(
                    id = 0,
                    amount = amount,
                    currency = (data["currency"] as? String) ?: "INR",
                    categoryId = (data["categoryId"] as? String) ?: "cat_other",
                    subcategoryId = data["subcategoryId"] as? String,
                    description = (data["description"] as? String) ?: "Expense",
                    expenseDate = (data["expenseDate"] as? String) ?: "",
                    expenseTime = (data["expenseTime"] as? String) ?: "12:00",
                    paymentMethod = (data["paymentMethod"] as? String) ?: "Cash",
                    notes = data["notes"] as? String
                )
            }

            val budgetDocs = db.collection("users").document(uid).collection("budgets").get().await()
            val restoredBudgets = budgetDocs.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val amount = (data["amount"] as? Number)?.toDouble() ?: return@mapNotNull null
                if (amount <= 0.0) return@mapNotNull null
                BudgetEntity(
                    id = 0,
                    budgetType = (data["budgetType"] as? String) ?: "monthly",
                    categoryId = data["categoryId"] as? String,
                    amount = amount,
                    periodStart = (data["periodStart"] as? String) ?: "",
                    periodEnd = (data["periodEnd"] as? String) ?: "",
                    warningThreshold = (data["warningThreshold"] as? Number)?.toInt() ?: 75
                )
            }

            Result.success(
                CloudRestorePayload(
                    expenses = restoredExpenses,
                    budgets = restoredBudgets
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "$expensesPath / $budgetsPath")
            Result.failure(e)
        }
    }
}
