package com.Abanoub.Google_Account_Manager.util

import android.content.Context
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import com.Abanoub.Google_Account_Manager.data.repository.AppDraft
import com.Abanoub.Google_Account_Manager.security.SecureImageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class ScrapedDeveloperData(
    val developerName: String,
    val developerImagePath: String?,
    val apps: List<AppDraft>
)

/**
 * Fetches public developer profile info & published apps from a Google Play Store developer URL.
 */
object PlayStoreScraper {

    suspend fun fetchDeveloperPage(
        context: Context,
        rawUrl: String
    ): Result<ScrapedDeveloperData> = withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = rawUrl.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            require(urlStr.contains("play.google.com")) {
                "يرجى إدخال رابط صحيح من متجر Google Play"
            }

            val html = downloadText(urlStr)
            val ogTitle = extractMeta(html, "og:title")
                ?: extractTitle(html)
                ?: ""
            val cleanDevName = ogTitle
                .replace(" - Apps on Google Play", "")
                .replace(" - تطبيقات على Google Play", "")
                .replace(" - التطبيقات على Google Play", "")
                .replace("تطبيقات Android بواسطة ", "")
                .replace(" على Google Play", "")
                .replace("Android Apps by ", "")
                .trim()

            val ogImageUrl = extractMeta(html, "og:image")
            val devImagePath = ogImageUrl?.let { imgUrl ->
                downloadBytes(imgUrl)?.let { bytes ->
                    SecureImageStorage.saveFromBytes(context, bytes, "dev")
                }
            }

            // Extract app links: /store/apps/details?id=...
            val appPackageRegex = Regex("""/store/apps/details\?id=([a-zA-Z0-9_.]+)""")
            val packageIds = appPackageRegex.findAll(html)
                .map { it.groupValues[1] }
                .distinct()
                .take(15)
                .toList()

            val scrapedApps = mutableListOf<AppDraft>()
            for (pkgId in packageIds) {
                val appUrl = "https://play.google.com/store/apps/details?id=$pkgId"
                try {
                    val appHtml = downloadText(appUrl)
                    val appTitle = extractMeta(appHtml, "og:title")
                        ?.replace(" - Apps on Google Play", "")
                        ?.replace(" - تطبيقات على Google Play", "")
                        ?.replace(" - التطبيقات على Google Play", "")
                        ?.replace(" على Google Play", "")
                        ?.trim()
                        ?: pkgId
                    val appIconUrl = extractMeta(appHtml, "og:image")
                    val appIconPath = appIconUrl?.let { img ->
                        downloadBytes(img)?.let { bytes ->
                            SecureImageStorage.saveFromBytes(context, bytes, "app")
                        }
                    }
                    scrapedApps.add(
                        AppDraft(
                            appName = appTitle,
                            appImagePath = appIconPath,
                            appUrl = appUrl,
                            appStatus = AppStatus.PUBLISHED,
                            updateIntervalType = UpdateIntervalType.ONE_MONTH,
                            hasUpdateSchedule = true
                        )
                    )
                } catch (_: Exception) {
                    scrapedApps.add(
                        AppDraft(
                            appName = pkgId,
                            appUrl = appUrl,
                            appStatus = AppStatus.PUBLISHED,
                            updateIntervalType = UpdateIntervalType.ONE_MONTH,
                            hasUpdateSchedule = true
                        )
                    )
                }
            }

            ScrapedDeveloperData(
                developerName = cleanDevName,
                developerImagePath = devImagePath,
                apps = scrapedApps
            )
        }
    }

    private fun downloadText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36"
            )
            setRequestProperty("Accept-Language", "ar,en-US;q=0.9,en;q=0.8")
        }
        return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun downloadBytes(urlString: String): ByteArray? {
        return try {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }
            conn.inputStream.use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractMeta(html: String, property: String): String? {
        val regex = Regex(
            """<meta[^>]+(?:property|name)=["']$property["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        return regex.find(html)?.groupValues?.getOrNull(1)?.unescapeHtml()
            ?: Regex(
                """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$property["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1)?.unescapeHtml()
    }

    private fun extractTitle(html: String): String? {
        val regex = Regex("""<title>([^<]+)</title>""", RegexOption.IGNORE_CASE)
        return regex.find(html)?.groupValues?.getOrNull(1)?.unescapeHtml()
    }

    private fun String.unescapeHtml(): String = this
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}
