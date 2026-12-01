package com.Abanoub.Google_Account_Manager.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountTransactionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.TestSessionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Transaction
    @Query("SELECT * FROM accounts ORDER BY updatedAt DESC")
    fun observeAllWithDetails(): Flow<List<AccountWithDetails>>

    @Transaction
    @Query("SELECT * FROM accounts WHERE id = :accountId")
    fun observeByIdWithDetails(accountId: Long): Flow<AccountWithDetails?>

    @Transaction
    @Query("SELECT * FROM accounts ORDER BY updatedAt DESC")
    suspend fun getAllWithDetailsOnce(): List<AccountWithDetails>

    @Transaction
    @Query("SELECT * FROM accounts WHERE id = :accountId")
    suspend fun getByIdWithDetailsOnce(accountId: Long): AccountWithDetails?

    @Transaction
    @Query("SELECT * FROM accounts WHERE accountUid = :uid LIMIT 1")
    suspend fun getByUidWithDetailsOnce(uid: String): AccountWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface AppDao {
    @Query("SELECT * FROM apps WHERE accountId = :accountId ORDER BY createdAt DESC")
    fun observeByAccount(accountId: Long): Flow<List<AppEntity>>

    @Query("SELECT * FROM apps WHERE id = :appId")
    suspend fun getById(appId: Long): AppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(app: AppEntity): Long

    @Update
    suspend fun update(app: AppEntity)

    @Delete
    suspend fun delete(app: AppEntity)

    @Query("DELETE FROM apps WHERE accountId = :accountId")
    suspend fun deleteByAccount(accountId: Long)
}

@Dao
interface TestSessionDao {
    @Query("SELECT * FROM test_sessions WHERE accountId = :accountId ORDER BY createdAt DESC")
    fun observeByAccount(accountId: Long): Flow<List<TestSessionEntity>>

    @Query("SELECT * FROM test_sessions WHERE status = 'IN_PROGRESS'")
    suspend fun getActiveSessions(): List<TestSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: TestSessionEntity): Long

    @Update
    suspend fun update(session: TestSessionEntity)
}

@Dao
interface UpdateScheduleDao {
    @Query("SELECT * FROM update_schedules WHERE status != 'COMPLETED' AND status != 'IGNORED' ORDER BY nextUpdateDate ASC")
    fun observePendingSchedules(): Flow<List<UpdateScheduleEntity>>

    @Query("SELECT * FROM update_schedules WHERE status != 'COMPLETED' AND status != 'IGNORED' ORDER BY nextUpdateDate ASC")
    suspend fun getPendingSchedulesOnce(): List<UpdateScheduleEntity>

    @Query("SELECT * FROM update_schedules WHERE appId = :appId")
    suspend fun getByAppId(appId: Long): List<UpdateScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: UpdateScheduleEntity): Long

    @Update
    suspend fun update(schedule: UpdateScheduleEntity)

    @Query("DELETE FROM update_schedules WHERE appId = :appId")
    suspend fun deleteByAppId(appId: Long)
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NotificationLogEntity>>

    @Query("SELECT * FROM notification_logs ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<NotificationLogEntity>

    @Query("SELECT COUNT(*) FROM notification_logs WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: NotificationLogEntity): Long

    @Query("UPDATE notification_logs SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE notification_logs SET isRead = 1, actionState = :actionState WHERE id = :id")
    suspend fun updateActionState(id: Long, actionState: String)

    @Query("UPDATE notification_logs SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("DELETE FROM notification_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notification_logs WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM notification_logs")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM account_transactions WHERE accountId = :accountId ORDER BY date DESC")
    fun observeByAccount(accountId: Long): Flow<List<AccountTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: AccountTransactionEntity): Long

    @Delete
    suspend fun delete(transaction: AccountTransactionEntity)
}
