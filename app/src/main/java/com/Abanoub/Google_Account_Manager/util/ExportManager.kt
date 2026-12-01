package com.Abanoub.Google_Account_Manager.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountType
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exports accounts, decrypted passwords, apps, and financial summary
 * to styled Excel (.xlsx) and formatted PDF (.pdf) reports.
 */
object ExportManager {

    private fun getExportsDir(context: Context): File {
        return File(context.filesDir, "exports").apply {
            if (!exists()) mkdirs()
        }
    }

    fun exportToPdf(context: Context, accounts: List<AccountWithDetails>): File {
        val file = File(getExportsDir(context), "Hisabati_Accounts_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E4E8C")
            style = Paint.Style.FILL
        }
        val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val bannerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE8FF")
            textSize = 10.5f
            textAlign = Paint.Align.RIGHT
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E4E8C")
            textSize = 10.5f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
            textAlign = Paint.Align.RIGHT
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        // Top Banner on Page 1
        canvas.drawRoundRect(
            RectF(margin, 26f, pageWidth - margin, 86f),
            12f,
            12f,
            bannerPaint
        )
        canvas.drawText(
            "تقرير حسابات Google Play Console",
            pageWidth - margin - 14f,
            52f,
            bannerTitlePaint
        )
        val totalApps = accounts.sumOf { it.apps.size }
        canvas.drawText(
            "تاريخ التصدير: ${DateUtils.formatDateTime(System.currentTimeMillis())}  •  الحسابات: ${accounts.size}  •  التطبيقات: $totalApps",
            pageWidth - margin - 14f,
            72f,
            bannerSubPaint
        )

        var y = 104f

        accounts.forEachIndexed { index, item ->
            val acc = item.account
            val estimatedHeight = 112f + (item.apps.size * 16f) + if (acc.notes.isNotBlank()) 16f else 0f
            if (y + estimatedHeight > pageHeight - 44f) {
                canvas.drawText("صفحة $pageNumber", pageWidth / 2f, pageHeight - 18f, footerPaint)
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 34f
            }

            val cardTop = y
            val cardBottom = y + estimatedHeight - 8f
            val cardRect = RectF(margin, cardTop, pageWidth - margin, cardBottom)
            canvas.drawRoundRect(cardRect, 10f, 10f, cardBgPaint)
            canvas.drawRoundRect(cardRect, 10f, 10f, cardBorderPaint)

            val rightX = pageWidth - margin - 12f
            var rowY = cardTop + 20f

            val typeAr = runCatching { AccountType.valueOf(acc.accountType) }
                .getOrDefault(AccountType.NEW)
                .let { if (it == AccountType.OLD) "قديم" else "جديد" }
            val statusAr = runCatching { AccountStatus.valueOf(acc.accountStatus).labelAr }
                .getOrDefault(acc.accountStatus)
            val passwordPlain = CryptoManager.decrypt(acc.encryptedPassword).ifBlank { "-" }

            canvas.drawText(
                "${index + 1}. ${acc.ownerName.ifBlank { "بدون اسم" }}  •  المطور: ${acc.developerName.ifBlank { "-" }}  ($typeAr - $statusAr)",
                rightX,
                rowY,
                headerPaint
            )
            rowY += 18f

            canvas.drawText(
                "البريد: ${acc.email.ifBlank { "-" }}   |   كلمة المرور: $passwordPlain",
                rightX,
                rowY,
                bodyPaint
            )
            rowY += 16f

            canvas.drawText(
                "الهاتف: ${acc.phoneNumber.ifBlank { "-" }}   |   نوع الجهاز: ${acc.phoneType.ifBlank { "-" }}   |   تاريخ الإنشاء: ${DateUtils.formatDate(acc.accountCreatedDate)}",
                rightX,
                rowY,
                bodyPaint
            )
            rowY += 16f

            canvas.drawText(
                "المصروفات: ${"%.2f".format(item.totalExpenses)}  |  الدخل: ${"%.2f".format(item.totalIncome)}  |  الصافي: ${"%.2f".format(item.netProfit)}",
                rightX,
                rowY,
                labelPaint
            )
            rowY += 16f

            if (acc.notes.isNotBlank()) {
                canvas.drawText("ملاحظات: ${acc.notes.take(80)}", rightX, rowY, bodyPaint)
                rowY += 16f
            }

            if (item.apps.isNotEmpty()) {
                item.apps.forEach { appWithSchedule ->
                    val app = appWithSchedule.app
                    val appSt = runCatching { AppStatus.valueOf(app.appStatus).labelAr }
                        .getOrDefault(app.appStatus)
                    val nextUpdate = appWithSchedule.activeSchedule?.nextUpdateDate
                    canvas.drawText(
                        "   • ${app.appName} ($appSt)  —  التحديث القادم: ${DateUtils.formatDate(nextUpdate)}",
                        rightX,
                        rowY,
                        bodyPaint
                    )
                    rowY += 16f
                }
            } else {
                canvas.drawText("   • لا توجد تطبيقات مسجلة", rightX, rowY, bodyPaint)
            }

            y = cardBottom + 12f
        }

        canvas.drawText("صفحة $pageNumber", pageWidth / 2f, pageHeight - 18f, footerPaint)
        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    fun exportToExcel(context: Context, accounts: List<AccountWithDetails>): File {
        val file = File(getExportsDir(context), "Hisabati_Accounts_${System.currentTimeMillis()}.xlsx")
        val rows = mutableListOf<List<String>>()
        rows.add(
            listOf(
                "#",
                "نوع الحساب",
                "اسم صاحب الحساب",
                "اسم المطور",
                "البريد الإلكتروني",
                "كلمة المرور",
                "رقم الهاتف",
                "نوع الهاتف",
                "حالة الحساب",
                "تاريخ الإنشاء",
                "عدد التطبيقات",
                "أسماء التطبيقات",
                "حالة الاختبار",
                "أقرب موعد تحديث",
                "المصروفات",
                "الدخل",
                "صافي الربح"
            )
        )

        accounts.forEachIndexed { idx, item ->
            val acc = item.account
            val typeAr = runCatching { AccountType.valueOf(acc.accountType) }
                .getOrDefault(AccountType.NEW)
                .let { if (it == AccountType.OLD) "حساب قديم" else "حساب جديد" }
            val statusAr = runCatching { AccountStatus.valueOf(acc.accountStatus).labelAr }
                .getOrDefault(acc.accountStatus)
            val testAr = item.latestTestSession?.let {
                runCatching { TestStatus.valueOf(it.status).labelAr }.getOrDefault(it.status)
            } ?: "لم يبدأ"
            val appNames = item.apps.joinToString(" | ") { it.app.appName }.ifBlank { "-" }
            val nearestUpdate = item.apps.mapNotNull { it.activeSchedule?.nextUpdateDate }
                .minOrNull()
                ?.let { DateUtils.formatDate(it) } ?: "-"
            val passwordPlain = CryptoManager.decrypt(acc.encryptedPassword).ifBlank { "-" }

            rows.add(
                listOf(
                    (idx + 1).toString(),
                    typeAr,
                    acc.ownerName.ifBlank { "-" },
                    acc.developerName.ifBlank { "-" },
                    acc.email.ifBlank { "-" },
                    passwordPlain,
                    acc.phoneNumber.ifBlank { "-" },
                    acc.phoneType.ifBlank { "-" },
                    statusAr,
                    DateUtils.formatDate(acc.accountCreatedDate),
                    item.apps.size.toString(),
                    appNames,
                    testAr,
                    nearestUpdate,
                    "%.2f".format(item.totalExpenses),
                    "%.2f".format(item.totalIncome),
                    "%.2f".format(item.netProfit)
                )
            )
        }

        writeStyledXlsx(file, rows)
        return file
    }

    private fun writeStyledXlsx(file: File, rows: List<List<String>>) {
        fun esc(text: String): String = text
            .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 0x20 }
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        fun colName(index: Int): String {
            var n = index
            val sb = StringBuilder()
            while (n >= 0) {
                sb.insert(0, ('A' + (n % 26)))
                n = n / 26 - 1
            }
            return sb.toString()
        }

        val colWidths = listOf(6, 14, 22, 22, 28, 18, 16, 16, 14, 16, 14, 34, 16, 18, 13, 13, 13)
        val colsXml = buildString {
            append("<cols>")
            colWidths.forEachIndexed { i, w ->
                append("""<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>""")
            }
            append("</cols>")
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("""<sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews>""")
            append(colsXml)
            append("<sheetData>")
            rows.forEachIndexed { rIdx, row ->
                val height = if (rIdx == 0) 28 else 22
                val styleId = when {
                    rIdx == 0 -> 1 // Header style
                    rIdx % 2 == 0 -> 2 // Even row soft tint
                    else -> 3 // Odd row white
                }
                append("""<row r="${rIdx + 1}" ht="$height" customHeight="1">""")
                row.forEachIndexed { cIdx, cellVal ->
                    val cellRef = "${colName(cIdx)}${rIdx + 1}"
                    append("""<c r="$cellRef" s="$styleId" t="inlineStr"><is><t>${esc(cellVal)}</t></is></c>""")
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1E4E8C"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
  </cellXfs>
  <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="الحسابات" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rels)
            addEntry("xl/workbook.xml", workbook)
            addEntry("xl/_rels/workbook.xml.rels", workbookRels)
            addEntry("xl/styles.xml", stylesXml)
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
