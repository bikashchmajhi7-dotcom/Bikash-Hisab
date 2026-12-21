package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["isRead"], name = "idx_notif_read"),
        Index(value = ["dedupeKey"], name = "idx_notif_dedupe"),
        Index(value = ["createdAt", "id"], name = "idx_notif_created_id")
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val message: String,
    val type: String = "system", // budget_warning, budget_exceeded, daily_reminder, system
    val dedupeKey: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
