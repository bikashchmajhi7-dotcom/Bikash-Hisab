package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        RecurringEntity::class,
        NotificationEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringDao(): RecurringDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_5 = object : Migration(3, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema matches v3 directly; preserves 100% of existing user data.
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `idx_expenses_date`")
                db.execSQL("DROP INDEX IF EXISTS `idx_expenses_category`")
                db.execSQL("DROP INDEX IF EXISTS `idx_expenses_date_time`")
                db.execSQL("DROP INDEX IF EXISTS `idx_expenses_created_at`")
                db.execSQL("DROP INDEX IF EXISTS `idx_budgets_type`")
                db.execSQL("DROP INDEX IF EXISTS `idx_budgets_category`")
                db.execSQL("DROP INDEX IF EXISTS `idx_notifications_dedupe`")
                db.execSQL("DROP INDEX IF EXISTS `idx_notifications_read`")
                db.execSQL("DROP INDEX IF EXISTS `idx_notifications_created_at`")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_expenses_date_time_id` ON `expenses` (`expenseDate`, `expenseTime`, `id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_expenses_cat_id` ON `expenses` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_budgets_type_cat` ON `budgets` (`budgetType`, `categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_notif_read` ON `notifications` (`isRead`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_notif_dedupe` ON `notifications` (`dedupeKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_notif_created_id` ON `notifications` (`createdAt`, `id`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `upiAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `cashAmount` REAL NOT NULL DEFAULT 0.0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bikash_hisab_db"
                )
                    .addMigrations(MIGRATION_3_5, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
