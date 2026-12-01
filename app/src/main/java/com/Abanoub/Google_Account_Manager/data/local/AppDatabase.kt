package com.Abanoub.Google_Account_Manager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.Abanoub.Google_Account_Manager.data.local.dao.AccountDao
import com.Abanoub.Google_Account_Manager.data.local.dao.AppDao
import com.Abanoub.Google_Account_Manager.data.local.dao.NotificationLogDao
import com.Abanoub.Google_Account_Manager.data.local.dao.TestSessionDao
import com.Abanoub.Google_Account_Manager.data.local.dao.TransactionDao
import com.Abanoub.Google_Account_Manager.data.local.dao.UpdateScheduleDao
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountTransactionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AppEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.TestSessionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity

@Database(
    entities = [
        AccountEntity::class,
        AppEntity::class,
        TestSessionEntity::class,
        UpdateScheduleEntity::class,
        NotificationLogEntity::class,
        AccountTransactionEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun appDao(): AppDao
    abstract fun testSessionDao(): TestSessionDao
    abstract fun updateScheduleDao(): UpdateScheduleDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN accountType TEXT NOT NULL DEFAULT 'NEW'")
                db.execSQL("ALTER TABLE accounts ADD COLUMN developerImagePath TEXT")
                db.execSQL("ALTER TABLE accounts ADD COLUMN developerUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE accounts ADD COLUMN idCardFrontImagePath TEXT")
                db.execSQL("ALTER TABLE accounts ADD COLUMN idCardBackImagePath TEXT")
                db.execSQL("UPDATE accounts SET idCardFrontImagePath = idCardImagePath")

                db.execSQL("ALTER TABLE apps ADD COLUMN appUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE apps ADD COLUMN lastUpdatedAt INTEGER")

                db.execSQL("ALTER TABLE notification_logs ADD COLUMN actionState TEXT NOT NULL DEFAULT 'ACTIVE'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS account_transactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        accountId INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        category TEXT NOT NULL,
                        amount REAL NOT NULL,
                        quantity INTEGER NOT NULL DEFAULT 1,
                        notes TEXT NOT NULL DEFAULT '',
                        date INTEGER NOT NULL,
                        FOREIGN KEY(accountId) REFERENCES accounts(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_account_transactions_accountId ON account_transactions(accountId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apps ADD COLUMN statusNote TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hisabati_play_console.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
