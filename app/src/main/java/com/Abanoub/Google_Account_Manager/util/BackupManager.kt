package com.Abanoub.Google_Account_Manager.util

import android.content.Context
import android.net.Uri
import com.Abanoub.Google_Account_Manager.data.local.AppDatabase
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountTransactionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AppEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.TestSessionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import com.Abanoub.Google_Account_Manager.security.SecureImageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Creates and restores AES-256-GCM encrypted backups (.gambak) containing all accounts,
 * decrypted->re-encrypted passwords, apps, test sessions, update schedules, and images.
 *
 * Version 2 ("GAM2") streams a ZIP archive through chunked AES-256-GCM encryption so large
 * image collections never cause OutOfMemoryError. Version 1 ("GAM1") remains supported on restore.
 */
object BackupManager {

    private data class PendingImageEntry(
        val entryName: String,
        val sourceFile: File
    )

    suspend fun exportEncryptedBackup(
        context: Context,
        db: AppDatabase,
        destUri: Uri,
        passphrase: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 4) { "كلمة مرور النسخة الاحتياطية يجب أن تكون 4 أحرف على الأقل" }
            val accounts = db.accountDao().getAllWithDetailsOnce()
            val pendingImages = mutableListOf<PendingImageEntry>()

            fun enqueueImage(path: String?, entryName: String): Any {
                if (path.isNullOrBlank()) return JSONObject.NULL
                val file = File(path)
                if (!file.exists() || !file.isFile) return JSONObject.NULL
                pendingImages.add(PendingImageEntry(entryName, file))
                return entryName
            }

            val root = JSONObject()
            root.put("version", 2)
            root.put("exportedAt", System.currentTimeMillis())

            val accountIdToUid = accounts.associate { it.account.id to it.account.accountUid }
            val accountsArray = JSONArray()
            accounts.forEachIndexed { accIdx, accWithDetails ->
                val acc = accWithDetails.account
                val accJson = JSONObject().apply {
                    put("accountUid", acc.accountUid)
                    put("accountType", acc.accountType)
                    put("email", acc.email)
                    put("plainPassword", CryptoManager.decrypt(acc.encryptedPassword))
                    put("developerName", acc.developerName)
                    put("developerImageEntry", enqueueImage(acc.developerImagePath, "images/acc_${accIdx}_dev.jpg"))
                    put("developerUrl", acc.developerUrl)
                    put("phoneNumber", acc.phoneNumber)
                    put("ownerName", acc.ownerName)
                    put("accountCreatedDate", acc.accountCreatedDate ?: JSONObject.NULL)
                    put("phoneType", acc.phoneType)
                    put("idCardFrontEntry", enqueueImage(acc.idCardFrontImagePath, "images/acc_${accIdx}_idfront.jpg"))
                    put("idCardBackEntry", enqueueImage(acc.idCardBackImagePath, "images/acc_${accIdx}_idback.jpg"))
                    put("notes", acc.notes)
                    put("accountStatus", acc.accountStatus)
                    put("createdAt", acc.createdAt)
                    put("updatedAt", acc.updatedAt)
                }

                val appsArray = JSONArray()
                accWithDetails.apps.forEachIndexed { appIdx, appWithSchedule ->
                    val app = appWithSchedule.app
                    val appJson = JSONObject().apply {
                        put("appName", app.appName)
                        put("appImageEntry", enqueueImage(app.appImagePath, "images/acc_${accIdx}_app_${appIdx}.jpg"))
                        put("appUrl", app.appUrl)
                        put("publishDate", app.publishDate ?: JSONObject.NULL)
                        put("lastUpdatedAt", app.lastUpdatedAt ?: JSONObject.NULL)
                        put("appStatus", app.appStatus)
                        put("statusNote", app.statusNote)
                        put("createdAt", app.createdAt)
                    }
                    val schedulesArray = JSONArray()
                    appWithSchedule.schedules.forEach { sch ->
                        schedulesArray.put(JSONObject().apply {
                            put("intervalType", sch.intervalType)
                            put("trackingStartDate", sch.trackingStartDate)
                            put("nextUpdateDate", sch.nextUpdateDate)
                            put("status", sch.status)
                            put("notes", sch.notes)
                        })
                    }
                    appJson.put("schedules", schedulesArray)
                    appsArray.put(appJson)
                }
                accJson.put("apps", appsArray)

                val testsArray = JSONArray()
                accWithDetails.testSessions.forEach { test ->
                    testsArray.put(JSONObject().apply {
                        put("appNameSnapshot", test.appNameSnapshot)
                        put("startDate", test.startDate)
                        put("endDate", test.endDate)
                        put("status", test.status)
                        put("notifiedBeforeEnd", test.notifiedBeforeEnd)
                        put("notifiedCompleted", test.notifiedCompleted)
                        put("createdAt", test.createdAt)
                    })
                }
                accJson.put("testSessions", testsArray)

                val transactionsArray = JSONArray()
                accWithDetails.transactions.forEach { tx ->
                    transactionsArray.put(JSONObject().apply {
                        put("type", tx.type)
                        put("category", tx.category)
                        put("amount", tx.amount)
                        put("quantity", tx.quantity)
                        put("notes", tx.notes)
                        put("date", tx.date)
                    })
                }
                accJson.put("transactions", transactionsArray)

                accountsArray.put(accJson)
            }
            root.put("accounts", accountsArray)

            val notificationsArray = JSONArray()
            db.notificationLogDao().getAllOnce().forEach { log ->
                notificationsArray.put(JSONObject().apply {
                    put("accountUid", accountIdToUid[log.accountId] ?: JSONObject.NULL)
                    put("type", log.type)
                    put("title", log.title)
                    put("message", log.message)
                    put("scheduledTime", log.scheduledTime)
                    put("isRead", log.isRead)
                    put("actionState", log.actionState)
                    put("createdAt", log.createdAt)
                })
            }
            root.put("notifications", notificationsArray)

            val rawOut = context.contentResolver.openOutputStream(destUri)
                ?: error("تعذر فتح ملف الوجهة")
            rawOut.use { stream ->
                BufferedOutputStream(stream, 64 * 1024).use { bufferedOut ->
                    CryptoManager.encryptStreamWithPassphrase(bufferedOut, passphrase) { encryptedSink ->
                        ZipOutputStream(encryptedSink).use { zipOut ->
                            // Write backup.json first so restore can inspect needed entries immediately
                            zipOut.putNextEntry(ZipEntry("backup.json"))
                            zipOut.write(root.toString().toByteArray(Charsets.UTF_8))
                            zipOut.closeEntry()

                            pendingImages.forEach { img ->
                                zipOut.putNextEntry(ZipEntry(img.entryName))
                                img.sourceFile.inputStream().use { input ->
                                    input.copyTo(zipOut, bufferSize = 32 * 1024)
                                }
                                zipOut.closeEntry()
                            }
                            zipOut.finish()
                        }
                    }
                }
            }

            accounts.size
        }
    }

    suspend fun restoreEncryptedBackup(
        context: Context,
        db: AppDatabase,
        sourceUri: Uri,
        passphrase: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rawIn = context.contentResolver.openInputStream(sourceUri)
                ?: error("تعذر قراءة ملف النسخة الاحتياطية")

            rawIn.use { stream ->
                BufferedInputStream(stream, 64 * 1024).use { bufferedIn ->
                    bufferedIn.mark(8)
                    val header = ByteArray(4)
                    val read = bufferedIn.read(header)
                    require(read == 4) { "صيغة ملف النسخة الاحتياطية غير صالحة" }
                    val magic = String(header, Charsets.US_ASCII)
                    bufferedIn.reset()

                    when (magic) {
                        "GAM2" -> restoreStreamingV2(context, db, bufferedIn, passphrase)
                        "GAM1" -> restoreLegacyV1(context, db, bufferedIn.readBytes(), passphrase)
                        else -> error("صيغة ملف النسخة الاحتياطية غير صالحة")
                    }
                }
            }
        }
    }

    private suspend fun restoreStreamingV2(
        context: Context,
        db: AppDatabase,
        input: BufferedInputStream,
        passphrase: String
    ): Int {
        var rootJson: JSONObject? = null
        val savedImagePaths = mutableMapOf<String, String>()

        CryptoManager.decryptStreamWithPassphrase(input, passphrase) { plainStream ->
            ZipInputStream(plainStream).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        when {
                            entry.name == "backup.json" -> {
                                val jsonText = zipIn.readBytes().toString(Charsets.UTF_8)
                                rootJson = JSONObject(jsonText)
                            }
                            entry.name.startsWith("images/") -> {
                                val prefix = when {
                                    entry.name.contains("_idfront") -> "idfront"
                                    entry.name.contains("_idback") -> "idback"
                                    entry.name.contains("_dev") -> "dev"
                                    else -> "app"
                                }
                                SecureImageStorage.saveFromStream(context, zipIn, prefix)?.let { path ->
                                    savedImagePaths[entry.name] = path
                                }
                            }
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        }

        val root = rootJson ?: error("ملف النسخة الاحتياطية لا يحتوي على بيانات الحسابات")
        return importAccountsFromJson(
            context = context,
            db = db,
            root = root,
            resolveImagePath = { json, entryKey, legacyBase64Key, legacyFallbackKey, prefix ->
                val entryName = json.optString(entryKey, "").takeIf { it.isNotBlank() && it != "null" }
                if (entryName != null) {
                    savedImagePaths.remove(entryName)
                } else {
                    val b64 = json.optString(
                        legacyBase64Key,
                        if (legacyFallbackKey != null) json.optString(legacyFallbackKey, "") else ""
                    ).takeIf { it.isNotBlank() && it != "null" }
                    b64?.let { SecureImageStorage.saveFromBase64(context, it, prefix) }
                }
            }
        ).also {
            // Delete any leftover images belonging to duplicate/skipped accounts
            savedImagePaths.values.forEach { SecureImageStorage.deleteFile(it) }
        }
    }

    private suspend fun restoreLegacyV1(
        context: Context,
        db: AppDatabase,
        encryptedBytes: ByteArray,
        passphrase: String
    ): Int {
        val plainBytes = CryptoManager.decryptWithPassphrase(encryptedBytes, passphrase)
        val root = JSONObject(String(plainBytes, Charsets.UTF_8))
        return importAccountsFromJson(
            context = context,
            db = db,
            root = root,
            resolveImagePath = { json, _, base64Key, fallbackKey, prefix ->
                val b64 = json.optString(
                    base64Key,
                    if (fallbackKey != null) json.optString(fallbackKey, "") else ""
                ).takeIf { it.isNotBlank() && it != "null" }
                b64?.let { SecureImageStorage.saveFromBase64(context, it, prefix) }
            }
        )
    }

    private suspend fun importAccountsFromJson(
        context: Context,
        db: AppDatabase,
        root: JSONObject,
        resolveImagePath: (
            json: JSONObject,
            entryKey: String,
            base64Key: String,
            fallbackKey: String?,
            prefix: String
        ) -> String?
    ): Int {
        val accountsArray = root.getJSONArray("accounts")
        var restoredCount = 0
        val restoredUidToId = mutableMapOf<String, Long>()

        for (i in 0 until accountsArray.length()) {
            val accJson = accountsArray.getJSONObject(i)
            val uid = accJson.getString("accountUid")
            val existing = db.accountDao().getByUidWithDetailsOnce(uid)
            if (existing != null) {
                restoredUidToId[uid] = existing.account.id
                continue
            }

            val idFrontPath = resolveImagePath(accJson, "idCardFrontEntry", "idCardFrontBase64", "idCardImageBase64", "idfront")
            val idBackPath = resolveImagePath(accJson, "idCardBackEntry", "idCardBackBase64", null, "idback")
            val devImgPath = resolveImagePath(accJson, "developerImageEntry", "developerImageBase64", null, "dev")

            val plainPass = accJson.optString("plainPassword", "")
            val accountId = db.accountDao().insert(
                AccountEntity(
                    accountUid = uid,
                    accountType = accJson.optString("accountType", "NEW"),
                    email = accJson.optString("email", ""),
                    encryptedPassword = CryptoManager.encrypt(plainPass),
                    developerName = accJson.optString("developerName", ""),
                    developerImagePath = devImgPath,
                    developerUrl = accJson.optString("developerUrl", ""),
                    phoneNumber = accJson.optString("phoneNumber", ""),
                    ownerName = accJson.optString("ownerName", ""),
                    accountCreatedDate = accJson.optLong("accountCreatedDate", 0L).takeIf { it > 0L },
                    phoneType = accJson.optString("phoneType", ""),
                    idCardFrontImagePath = idFrontPath,
                    idCardBackImagePath = idBackPath,
                    notes = accJson.optString("notes", ""),
                    accountStatus = accJson.optString("accountStatus", "ACTIVE"),
                    createdAt = accJson.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = accJson.optLong("updatedAt", System.currentTimeMillis())
                )
            )
            restoredUidToId[uid] = accountId

            val appsArray = accJson.optJSONArray("apps") ?: JSONArray()
            for (j in 0 until appsArray.length()) {
                val appJson = appsArray.getJSONObject(j)
                val appImgPath = resolveImagePath(appJson, "appImageEntry", "appImageBase64", null, "app")
                val appId = db.appDao().insert(
                    AppEntity(
                        accountId = accountId,
                        appName = appJson.getString("appName"),
                        appImagePath = appImgPath,
                        appUrl = appJson.optString("appUrl", ""),
                        publishDate = appJson.optLong("publishDate", 0L).takeIf { it > 0L },
                        lastUpdatedAt = appJson.optLong("lastUpdatedAt", 0L).takeIf { it > 0L },
                        appStatus = appJson.optString("appStatus", "CLOSED_TEST"),
                        statusNote = appJson.optString("statusNote", ""),
                        createdAt = appJson.optLong("createdAt", System.currentTimeMillis())
                    )
                )

                val schedulesArray = appJson.optJSONArray("schedules") ?: JSONArray()
                for (k in 0 until schedulesArray.length()) {
                    val schJson = schedulesArray.getJSONObject(k)
                    db.updateScheduleDao().insert(
                        UpdateScheduleEntity(
                            appId = appId,
                            accountId = accountId,
                            intervalType = schJson.optString("intervalType", "THREE_DAYS"),
                            trackingStartDate = schJson.getLong("trackingStartDate"),
                            nextUpdateDate = schJson.getLong("nextUpdateDate"),
                            status = schJson.optString("status", "PENDING"),
                            notes = schJson.optString("notes", "")
                        )
                    )
                }
            }

            val testsArray = accJson.optJSONArray("testSessions") ?: JSONArray()
            for (t in 0 until testsArray.length()) {
                val testJson = testsArray.getJSONObject(t)
                db.testSessionDao().insert(
                    TestSessionEntity(
                        accountId = accountId,
                        appId = null,
                        appNameSnapshot = testJson.optString("appNameSnapshot", ""),
                        startDate = testJson.getLong("startDate"),
                        endDate = testJson.getLong("endDate"),
                        status = testJson.optString("status", "COMPLETED"),
                        notifiedBeforeEnd = testJson.optBoolean("notifiedBeforeEnd", false),
                        notifiedCompleted = testJson.optBoolean("notifiedCompleted", false),
                        createdAt = testJson.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val transactionsArray = accJson.optJSONArray("transactions") ?: JSONArray()
            for (txIdx in 0 until transactionsArray.length()) {
                val txJson = transactionsArray.getJSONObject(txIdx)
                db.transactionDao().insert(
                    AccountTransactionEntity(
                        accountId = accountId,
                        type = txJson.getString("type"),
                        category = txJson.getString("category"),
                        amount = txJson.getDouble("amount"),
                        quantity = txJson.optInt("quantity", 1),
                        notes = txJson.optString("notes", ""),
                        date = txJson.optLong("date", System.currentTimeMillis())
                    )
                )
            }
            restoredCount++
        }

        val notificationsArray = root.optJSONArray("notifications") ?: JSONArray()
        if (restoredCount > 0 && notificationsArray.length() > 0) {
            val existingTimestamps = db.notificationLogDao().getAllOnce()
                .map { "${it.type}|${it.title}|${it.createdAt}" }
                .toHashSet()
            for (n in 0 until notificationsArray.length()) {
                val logJson = notificationsArray.getJSONObject(n)
                val type = logJson.getString("type")
                val title = logJson.getString("title")
                val createdAt = logJson.optLong("createdAt", System.currentTimeMillis())
                val key = "$type|$title|$createdAt"
                if (key in existingTimestamps) continue
                val accUid = logJson.optString("accountUid", "").takeIf { it.isNotBlank() && it != "null" }
                val mappedAccountId = accUid?.let { restoredUidToId[it] } ?: continue
                db.notificationLogDao().insert(
                    NotificationLogEntity(
                        accountId = mappedAccountId,
                        type = type,
                        title = title,
                        message = logJson.getString("message"),
                        scheduledTime = logJson.optLong("scheduledTime", createdAt),
                        isRead = logJson.optBoolean("isRead", false),
                        actionState = logJson.optString("actionState", "ACTIVE"),
                        createdAt = createdAt
                    )
                )
            }
        }
        return restoredCount
    }
}
