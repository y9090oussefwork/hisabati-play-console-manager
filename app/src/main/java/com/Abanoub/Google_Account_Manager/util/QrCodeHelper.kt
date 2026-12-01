package com.Abanoub.Google_Account_Manager.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object QrCodeHelper {
    const val QR_PREFIX = "GAM_ACC:"

    fun buildQrPayload(accountUid: String): String = "$QR_PREFIX$accountUid"

    fun parseAccountUid(rawValue: String): String? {
        val trimmed = rawValue.trim()
        return if (trimmed.startsWith(QR_PREFIX)) {
            trimmed.removePrefix(QR_PREFIX).trim().takeIf { it.isNotEmpty() }
        } else {
            null
        }
    }

    fun generateQrBitmap(accountUid: String, sizePx: Int = 600, margin: Int = 2): Bitmap {
        val payload = buildQrPayload(accountUid)
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to margin
        )
        val bitMatrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    fun createPrintableCardBitmap(
        accountUid: String,
        account: AccountEntity?,
        includeDetails: Boolean
    ): Bitmap {
        if (!includeDetails || account == null) {
            // QR-only crisp printable card (or blank account QR)
            val width = 800
            val height = 860
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            val borderPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 5f
            }
            canvas.drawRoundRect(24f, 24f, width - 24f, height - 24f, 28f, 28f, borderPaint)

            val qrBitmap = generateQrBitmap(accountUid, 660)
            canvas.drawBitmap(qrBitmap, (width - 660f) / 2f, 70f, null)

            if (account == null && includeDetails) {
                val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 36f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("حساب جديد (فارغ) - امسح لربط البيانات", width / 2f, 795f, hintPaint)
            }
            return bitmap
        }

        val width = 900
        val height = 1180
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(24f, 24f, width - 24f, height - 24f, 32f, 32f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("حساباتي – Play Console Manager", width / 2f, 95f, titlePaint)

        val qrBitmap = generateQrBitmap(accountUid, 580)
        canvas.drawBitmap(qrBitmap, (width - 580f) / 2f, 130f, null)

        // Large, bold, high-contrast text for crystal-clear printing
        val boldLargePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val devText = "المطور: ${account.developerName.ifBlank { "غير محدد" }}"
        val ownerText = "صاحب الحساب: ${account.ownerName.ifBlank { "غير محدد" }}"
        val phoneText = "الهاتف: ${account.phoneNumber.ifBlank { "غير محدد" }}"

        canvas.drawText(devText, width / 2f, 800f, boldLargePaint)
        canvas.drawText(ownerText, width / 2f, 885f, boldLargePaint)
        canvas.drawText(phoneText, width / 2f, 970f, boldLargePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("امسح الباركود لعرض تفاصيل الحساب", width / 2f, 1090f, footerPaint)

        return bitmap
    }

    fun saveCardToGallery(
        context: Context,
        accountUid: String,
        account: AccountEntity?,
        includeDetails: Boolean
    ): Boolean {
        val bitmap = createPrintableCardBitmap(accountUid, account, includeDetails)
        val fileName = "Hisabati_QR_${System.currentTimeMillis()}.png"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/HisabatiQR"
                    )
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "HisabatiQR"
                ).apply { if (!exists()) mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun shareCard(
        context: Context,
        accountUid: String,
        account: AccountEntity?,
        includeDetails: Boolean
    ) {
        val bitmap = createPrintableCardBitmap(accountUid, account, includeDetails)
        val cacheFile = File(context.cacheDir, "qr_share_${account?.id ?: "blank"}.png")
        FileOutputStream(cacheFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                if (account != null) "بطاقة حساب Play Console - المطور: ${account.developerName}"
                else "باركود حساب Play Console جديد (فارغ)"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "مشاركة باركود الحساب").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    fun printCard(
        context: Context,
        accountUid: String,
        account: AccountEntity?,
        includeDetails: Boolean
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val cardBitmap = createPrintableCardBitmap(accountUid, account, includeDetails)
        val jobName = "باركود_${account?.developerName?.ifBlank { account.id.toString() } ?: "حساب_فارغ"}"

        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                val destRect = android.graphics.RectF(48f, 48f, 547f, 710f)
                page.canvas.drawBitmap(cardBitmap, null, destRect, null)
                pdf.finishPage(page)

                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }, null)
    }

    /**
     * Generates a multi-page A4 PDF with a 4x8 sticker grid (32 stickers per page)
     * ready for PC or mobile printing. In blank mode, every sticker has a unique UUID.
     */
    fun exportStickerSheet4x8Pdf(
        context: Context,
        fixedAccountUid: String?,
        account: AccountEntity?,
        isBlankMode: Boolean,
        totalCount: Int,
        includeDetails: Boolean
    ): File {
        val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportsDir, "Hisabati_Stickers_4x8_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val cols = 4
        val rows = 8
        val perPage = cols * rows
        val marginX = 20f
        val marginY = 20f
        val cellW = (pageWidth - 2 * marginX) / cols
        val cellH = (pageHeight - 2 * marginY) / rows

        val borderPaint = Paint().apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val count = totalCount.coerceIn(1, 500)
        val totalPages = ((count + perPage - 1) / perPage).coerceAtLeast(1)

        var printed = 0
        for (pageNum in 1..totalPages) {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            val canvas = page.canvas

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (printed >= count) break
                    val uid = if (isBlankMode || fixedAccountUid.isNullOrBlank()) {
                        UUID.randomUUID().toString()
                    } else {
                        fixedAccountUid
                    }

                    val left = marginX + c * cellW
                    val top = marginY + r * cellH
                    val right = left + cellW
                    val bottom = top + cellH

                    canvas.drawRect(left + 2f, top + 2f, right - 2f, bottom - 2f, borderPaint)

                    val qrSize = if (includeDetails && account != null) {
                        (minOf(cellW, cellH) * 0.65f).toInt()
                    } else {
                        (minOf(cellW, cellH) * 0.80f).toInt()
                    }
                    val qrBmp = generateQrBitmap(uid, qrSize.coerceAtLeast(120))
                    val qrLeft = left + (cellW - qrSize) / 2f
                    val qrTop = top + 6f
                    canvas.drawBitmap(
                        qrBmp,
                        null,
                        android.graphics.RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                        null
                    )

                    if (includeDetails) {
                        val centerX = left + cellW / 2f
                        if (account != null) {
                            canvas.drawText(
                                account.developerName.ifBlank { account.ownerName }.take(18),
                                centerX,
                                qrTop + qrSize + 10f,
                                labelPaint
                            )
                            if (account.phoneNumber.isNotBlank()) {
                                canvas.drawText(
                                    account.phoneNumber.take(16),
                                    centerX,
                                    qrTop + qrSize + 20f,
                                    labelPaint
                                )
                            }
                        } else {
                            canvas.drawText(
                                "#${printed + 1} - حساب جديد",
                                centerX,
                                qrTop + qrSize + 10f,
                                labelPaint
                            )
                        }
                    }
                    printed++
                }
            }
            pdf.finishPage(page)
        }

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    /**
     * Generates a PDF formatted specifically for 4x8 cm (40mm x 80mm = 113 x 227 pt)
     * thermal barcode label printers. Ready to print directly without resizing.
     */
    fun exportBarcodeLabel4x8cmPdf(
        context: Context,
        fixedAccountUid: String?,
        account: AccountEntity?,
        isBlankMode: Boolean,
        totalCount: Int,
        includeDetails: Boolean
    ): File {
        val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportsDir, "Hisabati_Label_4x8cm_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        // 40mm x 80mm in PostScript points (1 mm = 2.83465 pt)
        val pageWidth = 113
        val pageHeight = 227

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val count = totalCount.coerceIn(1, 500)
        for (i in 1..count) {
            val uid = if (isBlankMode || fixedAccountUid.isNullOrBlank()) {
                UUID.randomUUID().toString()
            } else {
                fixedAccountUid
            }
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, i).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val qrSize = 96
            val qrBmp = generateQrBitmap(uid, 320)
            val qrLeft = (pageWidth - qrSize) / 2f
            val qrTop = if (includeDetails) 24f else (pageHeight - qrSize) / 2f

            if (includeDetails && account != null) {
                canvas.drawText("حساباتي – Play Console", pageWidth / 2f, 15f, titlePaint)
            }

            canvas.drawBitmap(
                qrBmp,
                null,
                android.graphics.RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                null
            )

            if (includeDetails) {
                if (account != null) {
                    canvas.drawText(
                        account.developerName.ifBlank { "غير محدد" }.take(20),
                        pageWidth / 2f,
                        qrTop + qrSize + 16f,
                        infoPaint
                    )
                    canvas.drawText(
                        account.ownerName.ifBlank { "" }.take(20),
                        pageWidth / 2f,
                        qrTop + qrSize + 28f,
                        infoPaint
                    )
                    canvas.drawText(
                        account.phoneNumber.ifBlank { "" }.take(18),
                        pageWidth / 2f,
                        qrTop + qrSize + 40f,
                        infoPaint
                    )
                } else {
                    canvas.drawText(
                        "حساب جديد #$i",
                        pageWidth / 2f,
                        qrTop + qrSize + 18f,
                        infoPaint
                    )
                }
            }
            pdf.finishPage(page)
        }

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    /**
     * Generates a PDF formatted specifically for 2x4 cm (40mm width x 20mm height = 113 x 57 pt)
     * thermal barcode label printers (e.g. Xprinter XP-233B). Ready to print directly on 1 sticker.
     */
    fun exportBarcodeLabel2x4CmPdf(
        context: Context,
        fixedAccountUid: String?,
        account: AccountEntity?,
        isBlankMode: Boolean,
        totalCount: Int,
        includeDetails: Boolean
    ): File {
        val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportsDir, "Hisabati_Label_2x4cm_40x20mm_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        // 48mm width x 25mm height in PostScript points (1 mm = 2.83465 pt)
        val pageWidth = 136
        val pageHeight = 71

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 6.5f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val count = totalCount.coerceIn(1, 500)
        for (i in 1..count) {
            val uid = if (isBlankMode || fixedAccountUid.isNullOrBlank()) {
                UUID.randomUUID().toString()
            } else {
                fixedAccountUid
            }
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, i).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val qrSize = 60f
            val qrBmp = generateQrBitmap(uid, 320, margin = 1)
            // Calibrated vertical offset (4pt top, 7pt bottom) to center perfectly on 48x25mm thermal rolls
            val qrTop = 4f

            if (includeDetails) {
                // Horizontal layout: large QR on left, details on right
                val qrLeft = 6f
                canvas.drawBitmap(
                    qrBmp,
                    null,
                    android.graphics.RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                    null
                )
                val textCenterX = qrLeft + qrSize + (pageWidth - (qrLeft + qrSize)) / 2f
                if (account != null) {
                    canvas.drawText(
                        account.developerName.ifBlank { "غير محدد" }.take(14),
                        textCenterX,
                        28f,
                        titlePaint
                    )
                    if (account.ownerName.isNotBlank()) {
                        canvas.drawText(
                            account.ownerName.take(14),
                            textCenterX,
                            44f,
                            infoPaint
                        )
                    }
                    if (account.phoneNumber.isNotBlank()) {
                        canvas.drawText(
                            account.phoneNumber.take(14),
                            textCenterX,
                            60f,
                            infoPaint
                        )
                    }
                } else {
                    canvas.drawText("حساباتي", textCenterX, 36f, titlePaint)
                    canvas.drawText("حساب #$i", textCenterX, 52f, infoPaint)
                }
            } else {
                // Large QR perfectly centered on the 50x30mm sticker
                val qrLeft = (pageWidth - qrSize) / 2f
                canvas.drawBitmap(
                    qrBmp,
                    null,
                    android.graphics.RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                    null
                )
            }
            pdf.finishPage(page)
        }

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }
}
