package com.example.data.remote

data class AiParsedExpense(
    val amount: Double,
    val description: String,
    val categoryId: String,
    val paymentMethod: String = "Cash",
    val expenseDate: String? = null,
    val notes: String? = null
)

data class AiParsedBudget(
    val budgetType: String,
    val categoryId: String? = null,
    val amount: Double
)

data class AiParsedCategory(
    val name: String,
    val nameBn: String,
    val colorHex: String = "#00D4AA"
)

data class AiParsedRecurring(
    val title: String,
    val amount: Double,
    val categoryId: String = "cat_bills",
    val dayOfMonth: Int = 1
)

data class AiSelfAttendanceCommand(
    val operation: String,
    val dates: List<String> = emptyList(),
    val statusCode: String? = null,
    val otHours: Double? = null,
    val shift: String? = null,
    val workMode: String? = null,
    val inTime: String? = null,
    val outTime: String? = null,
    val note: String? = null,
    val leaveType: String? = null,
    val yearMonthPrefix: String? = null,
    val title: String? = null,
    val targetPercent: Int? = null,
    val hideInsights: Boolean? = null,
    val quotaPrivileged: Int? = null,
    val quotaCasual: Int? = null,
    val quotaSick: Int? = null,
    val quotaOther: Int? = null,
    val salaryPayType: String? = null,
    val salaryBasePay: Double? = null,
    val salaryOtRate: Double? = null,
    val salaryPaidLeave: Boolean? = null,
    val salaryPaidWeeklyOff: Boolean? = null,
    val salaryPaidHoliday: Boolean? = null,
    val salaryHalfDayPercent: Int? = null,
    val salaryCycleStartDay: Int? = null,
    val salaryLateRuleCount: Int? = null,
    val adjustmentType: String? = null,
    val adjustmentAmount: Double? = null,
    val adjustmentDate: String? = null,
    val adjustmentNote: String? = null
)

data class AiFriendResponse(
    val replyText: String,
    val detectedEmotion: String = "warm",
    val voiceStyleHint: String = "warm natural conversational human companion speaking face-to-face",
    val actionType: String = "NONE",
    val expenses: List<AiParsedExpense> = emptyList(),
    val budget: AiParsedBudget? = null,
    val category: AiParsedCategory? = null,
    val recurring: AiParsedRecurring? = null,
    val selfAttendance: AiSelfAttendanceCommand? = null,
    val targetTab: String? = null,
    val themeMode: String? = null,
    val languageCode: String? = null,
    val learnedFacts: List<String> = emptyList(),
    val shouldKeepListening: Boolean = true
)
