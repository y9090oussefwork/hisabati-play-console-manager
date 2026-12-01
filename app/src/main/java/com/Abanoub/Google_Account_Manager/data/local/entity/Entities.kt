package com.Abanoub.Google_Account_Manager.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.UUID

enum class AccountType(val labelAr: String) {
    NEW("حساب جديد (يخضع للاختبار)"),
    OLD("حساب قديم (نشر مباشر)")
}

enum class AccountStatus(val labelAr: String) {
    ACTIVE("نشط"),
    TESTING("قيد الاختبار"),
    SOLD("تم بيعه"),
    DELETED("محذوف"),
    SUSPENDED("موقوف"),
    REVIEW("قيد المراجعة")
}

enum class AppStatus(val labelAr: String) {
    DRAFT("مسودة"),
    CLOSED_TEST("اختبار مغلق"),
    IN_REVIEW("في المراجعة"),
    PRODUCTION("مرحلة الإنتاج"),
    PUBLISHED("منشور"),
    UNPUBLISHED("ملغي نشره"),
    DELETED("محذوف"),
    REMOVED_BY_GOOGLE("تمت إزالته من قبل جوجل"),
    REJECTED("مرفوض")
}

enum class TestStatus(val labelAr: String) {
    NOT_STARTED("لم يبدأ"),
    IN_PROGRESS("قيد الاختبار"),
    COMPLETED("مكتمل")
}

enum class UpdateIntervalType(val labelAr: String, val days: Int?) {
    THREE_DAYS("بعد 3 أيام", 3),
    FIVE_DAYS("بعد 5 أيام", 5),
    ONE_WEEK("بعد أسبوع", 7),
    ONE_MONTH("بعد شهر", 30),
    MANUAL("تحديد موعد يدوي", null)
}

enum class UpdateScheduleStatus(val labelAr: String) {
    PENDING("قيد الانتظار"),
    COMPLETED("تم التحديث"),
    POSTPONED("مؤجل"),
    IGNORED("تم التجاهل")
}

enum class NotificationType(val labelAr: String) {
    UPDATE_DUE("موعد تحديث التطبيق"),
    TEST_ONE_DAY_LEFT("تنبيه قبل انتهاء الاختبار بيوم"),
    TEST_COMPLETED("انتهاء الاختبار 14 يوماً"),
    UPCOMING_REMINDER("تذكير بالموعد القادم")
}

enum class TransactionType(val labelAr: String) {
    EXPENSE("مصروفات"),
    INCOME("دخل / أرباح")
}

enum class TransactionCategory(val labelAr: String, val type: TransactionType) {
    ACCOUNT_PURCHASE("شراء الحساب", TransactionType.EXPENSE),
    SIM_PURCHASE("شراء الخط / الشريحة", TransactionType.EXPENSE),
    TOP_UP("شحن رصيد", TransactionType.EXPENSE),
    PHONE_COST("تكلفة الهاتف", TransactionType.EXPENSE),
    OTHER_EXPENSE("مصروفات أخرى", TransactionType.EXPENSE),
    APP_REVENUE("أرباح التطبيقات", TransactionType.INCOME),
    ACCOUNT_SALE("بيع الحساب", TransactionType.INCOME),
    PHONE_SALE("بيع الهاتف", TransactionType.INCOME),
    OTHER_INCOME("دخل آخر", TransactionType.INCOME)
}

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["accountUid"], unique = true)]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountUid: String = UUID.randomUUID().toString(),
    val accountType: String = AccountType.NEW.name,
    val email: String = "",
    val encryptedPassword: String = "",
    val developerName: String = "",
    val developerImagePath: String? = null,
    val developerUrl: String = "",
    val phoneNumber: String = "",
    val ownerName: String = "",
    val accountCreatedDate: Long? = null,
    val phoneType: String = "",
    val idCardFrontImagePath: String? = null,
    val idCardBackImagePath: String? = null,
    val notes: String = "",
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "apps",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId")]
)
data class AppEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val appName: String,
    val appImagePath: String? = null,
    val appUrl: String = "",
    val publishDate: Long? = null,
    val lastUpdatedAt: Long? = null,
    val appStatus: String = AppStatus.CLOSED_TEST.name,
    val statusNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "test_sessions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AppEntity::class,
            parentColumns = ["id"],
            childColumns = ["appId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("accountId"), Index("appId")]
)
data class TestSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val appId: Long? = null,
    val appNameSnapshot: String = "",
    val startDate: Long,
    val endDate: Long,
    val status: String = TestStatus.IN_PROGRESS.name,
    val notifiedBeforeEnd: Boolean = false,
    val notifiedCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "update_schedules",
    foreignKeys = [
        ForeignKey(
            entity = AppEntity::class,
            parentColumns = ["id"],
            childColumns = ["appId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("appId"), Index("accountId")]
)
data class UpdateScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val appId: Long,
    val accountId: Long,
    val intervalType: String = UpdateIntervalType.THREE_DAYS.name,
    val trackingStartDate: Long,
    val nextUpdateDate: Long,
    val status: String = UpdateScheduleStatus.PENDING.name,
    val lastNotifiedAt: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "notification_logs",
    indices = [Index("accountId"), Index("appId")]
)
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val appId: Long? = null,
    val title: String,
    val message: String,
    val type: String,
    val scheduledTime: Long,
    val isRead: Boolean = false,
    val actionState: String = "ACTIVE", // ACTIVE, DONE, IGNORED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "account_transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId")]
)
data class AccountTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val type: String, // EXPENSE or INCOME
    val category: String,
    val amount: Double,
    val quantity: Int = 1, // e.g., number of recharges
    val notes: String = "",
    val date: Long = System.currentTimeMillis()
)

data class AppWithSchedule(
    @Embedded val app: AppEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "appId"
    )
    val schedules: List<UpdateScheduleEntity>
) {
    val activeSchedule: UpdateScheduleEntity?
        get() = schedules.firstOrNull {
            it.status != UpdateScheduleStatus.COMPLETED.name &&
                it.status != UpdateScheduleStatus.IGNORED.name
        } ?: schedules.maxByOrNull { it.nextUpdateDate }
}

data class AccountWithDetails(
    @Embedded val account: AccountEntity,
    @Relation(
        entity = AppEntity::class,
        parentColumn = "id",
        entityColumn = "accountId"
    )
    val apps: List<AppWithSchedule>,
    @Relation(
        parentColumn = "id",
        entityColumn = "accountId"
    )
    val testSessions: List<TestSessionEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "accountId"
    )
    val transactions: List<AccountTransactionEntity> = emptyList()
) {
    val latestTestSession: TestSessionEntity?
        get() = testSessions.maxByOrNull { it.createdAt }

    val totalExpenses: Double
        get() = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

    val totalIncome: Double
        get() = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }

    val netProfit: Double
        get() = totalIncome - totalExpenses
}
