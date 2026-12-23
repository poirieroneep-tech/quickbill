package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.BusinessProfile
import com.example.data.ClientLead
import com.example.data.InvoiceDoc
import com.example.data.formatCurrency
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Rect
import android.graphics.RectF

object PdfInvoiceGenerator {

    fun generateAndSharePdf(
        context: Context,
        doc: InvoiceDoc,
        profile: BusinessProfile
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeFileName = doc.docNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "QuickBill" }
        val pdfFile = File(dir, "${safeFileName}_${doc.parsedType.name.lowercase()}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create() // US Letter 72dpi
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val emerald = Color.parseColor("#0B6B4F")
        val darkInk = Color.parseColor("#111C18")
        val muted = Color.parseColor("#52605A")
        val ruleColor = Color.parseColor("#D6DCD4")
        val lightTint = Color.parseColor("#F1F7F4")

        // Header Accent Bar
        val bgPaint = Paint().apply { color = emerald }
        canvas.drawRect(0f, 0f, 612f, 118f, bgPaint)

        val logoBitmap = LogoManager.loadLogoBitmap(context)
        val textStartX = if (logoBitmap != null) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(36f, 27f, 100f, 91f, 10f, 10f, badgePaint)
            val destRect = android.graphics.Rect(42, 33, 94, 85)
            canvas.drawBitmap(logoBitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            114f
        } else {
            40f
        }

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D2F3E4")
            textSize = 11f
        }
        val titleRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFEFC7")
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText(profile.businessName.ifBlank { "QuickBill Pro" }, textStartX, 52f, whiteBold)
        val contactLine = listOf(profile.ownerName, profile.phone, profile.email)
            .filter { it.isNotBlank() }
            .joinToString("  •  ")
        canvas.drawText(
            contactLine.ifBlank { profile.specialty },
            textStartX,
            76f,
            whiteRegular
        )
        canvas.drawText(doc.parsedType.label.uppercase(Locale.US), 572f, 50f, titleRight)
        canvas.drawText("#${doc.docNumber}  •  ${doc.parsedStatus.label.uppercase(Locale.US)}", 572f, 74f, subRight)

        val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        val issuedDate = doc.createdAt?.toDate() ?: Date()
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 11.5f
        }
        val rightRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
        }
        val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Client & Metadata block
        var y = 152f
        canvas.drawText("BILL TO", 40f, y, labelPaint)
        canvas.drawText("DETAILS", 380f, y, labelPaint)
        y += 20f
        canvas.drawText(doc.clientName, 40f, y, bodyBold)
        canvas.drawText("Issued: ${dateFmt.format(issuedDate)}", 380f, y, bodyRegular)
        y += 17f
        if (doc.clientEmail.isNotBlank()) {
            canvas.drawText(doc.clientEmail, 40f, y, bodyRegular)
        }
        canvas.drawText("Payment terms: Net ${doc.dueDays} days", 380f, y, bodyRegular)
        if (doc.clientPhone.isNotBlank()) {
            y += 17f
            canvas.drawText(doc.clientPhone, 40f, y, bodyRegular)
        }

        // Job Title Banner
        y += 32f
        val tintPaint = Paint().apply { color = lightTint }
        canvas.drawRoundRect(40f, y, 572f, y + 36f, 8f, 8f, tintPaint)
        canvas.drawText("Service: ${doc.serviceTitle}", 54f, y + 22f, bodyBold)
        y += 58f

        // Table header
        val linePaint = Paint().apply {
            color = ruleColor
            strokeWidth = 1f
        }
        canvas.drawText("DESCRIPTION", 40f, y, labelPaint)
        canvas.drawText("QTY", 370f, y, Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("RATE", 465f, y, Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("AMOUNT", 572f, y, Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT })
        y += 10f
        canvas.drawLine(40f, y, 572f, y, linePaint)
        y += 22f

        for (item in doc.lineItems) {
            if (y > 620f) break
            canvas.drawText(item.description.take(46), 40f, y, bodyRegular)
            val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else String.format(Locale.US, "%.1f", item.quantity)
            canvas.drawText(qtyStr, 370f, y, rightRegular)
            canvas.drawText(formatCurrency(item.unitPrice), 465f, y, rightRegular)
            canvas.drawText(formatCurrency(item.lineTotal), 572f, y, rightBold)
            y += 24f
        }

        y += 8f
        canvas.drawLine(40f, y, 572f, y, linePaint)
        y += 26f

        // Totals
        canvas.drawText("Subtotal", 380f, y, bodyRegular)
        canvas.drawText(formatCurrency(doc.subtotal), 572f, y, rightRegular)
        y += 20f
        if (doc.discountAmount > 0.0) {
            canvas.drawText("Discount", 380f, y, bodyRegular)
            canvas.drawText("-${formatCurrency(doc.discountAmount)}", 572f, y, rightRegular)
            y += 20f
        }
        if (doc.taxAmount > 0.0) {
            canvas.drawText("Tax (${String.format(Locale.US, "%.2f", doc.taxPercent)}%)", 380f, y, bodyRegular)
            canvas.drawText(formatCurrency(doc.taxAmount), 572f, y, rightRegular)
            y += 20f
        }
        y += 6f
        canvas.drawRoundRect(360f, y - 4f, 572f, y + 36f, 8f, 8f, bgPaint)
        val totalLabelPaint = Paint(whiteBold).apply { textSize = 14f }
        val totalValPaint = Paint(titleRight).apply { textSize = 17f }
        canvas.drawText("TOTAL DUE", 376f, y + 21f, totalLabelPaint)
        canvas.drawText(formatCurrency(doc.total), 558f, y + 22f, totalValPaint)

        // Materials Deposit Schedule (when requested)
        var footerY = y + 58f
        if (doc.depositPercent > 0.0) {
            val depositText = "Materials Deposit (${String.format(Locale.US, "%.0f", doc.depositPercent)}%): ${formatCurrency(doc.depositAmount)}"
            val balanceText = "Balance on Completion: ${formatCurrency(doc.balanceDue)}"
            canvas.drawText(depositText, 360f, footerY, bodyBold)
            footerY += 16f
            canvas.drawText(balanceText, 360f, footerY, bodyRegular)
            footerY += 18f
        }

        val leftYStart = y + 66f
        var leftY = leftYStart
        if (profile.paymentHandle.isNotBlank()) {
            canvas.drawText("HOW TO PAY", 40f, leftY, labelPaint)
            leftY += 17f
            canvas.drawText(profile.paymentHandle.take(46), 40f, leftY, bodyBold)
            leftY += 24f
        }
        if (doc.notes.isNotBlank()) {
            canvas.drawText("SCOPE NOTES & TERMS", 40f, leftY, labelPaint)
            leftY += 16f
            val chunks = doc.notes.chunked(52).take(4)
            for (chunk in chunks) {
                canvas.drawText(chunk, 40f, leftY, bodyRegular)
                leftY += 15f
            }
        }

        // Client Approval Signature Line on Quotes (with embedded on-screen signature if captured)
        val signatureRecord = SignatureManager.loadSignature(context, doc.id)
        if (doc.parsedType == com.example.data.DocType.QUOTE || signatureRecord != null) {
            val sigY = maxOf(leftY, footerY, 668f).coerceAtMost(706f)
            canvas.drawText("HOMEOWNER / CLIENT APPROVAL", 40f, sigY - 38f, labelPaint)
            if (signatureRecord != null) {
                val sigBmp = signatureRecord.bitmap
                val aspect = (sigBmp.width.toFloat() / sigBmp.height.coerceAtLeast(1).toFloat()).coerceIn(1.0f, 6.0f)
                val targetH = 34f
                val targetW = (targetH * aspect).coerceAtMost(240f)
                val destRect = RectF(42f, sigY - targetH - 2f, 42f + targetW, sigY - 2f)
                canvas.drawBitmap(sigBmp, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.drawText(signatureRecord.signedDate, 412f, sigY - 8f, bodyRegular)
            }
            canvas.drawLine(40f, sigY, 375f, sigY, linePaint)
            canvas.drawLine(410f, sigY, 572f, sigY, linePaint)
            val caption = if (signatureRecord != null && signatureRecord.signerName.isNotBlank()) {
                "Signed by ${signatureRecord.signerName}"
            } else {
                "Signature (approves scope & deposit)"
            }
            canvas.drawText(caption, 40f, sigY + 13f, labelPaint)
            canvas.drawText("Date", 410f, sigY + 13f, labelPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Generated with QuickBill • Handyman & Small Home Renos", 306f, 760f, footerPaint)

        pdf.finishPage(page)

        // Optional Page 2: Before & After Jobsite Photos
        val beforePhotos = JobPhotoManager.listPhotos(context, doc.id, PhotoStage.BEFORE)
        val afterPhotos = JobPhotoManager.listPhotos(context, doc.id, PhotoStage.AFTER)
        if (beforePhotos.isNotEmpty() || afterPhotos.isNotEmpty()) {
            val photoPageInfo = PdfDocument.PageInfo.Builder(612, 792, 2).create()
            val photoPage = pdf.startPage(photoPageInfo)
            val pc = photoPage.canvas
            pc.drawRect(0f, 0f, 612f, 68f, bgPaint)
            pc.drawText("JOBSITE PHOTO LOG", 40f, 34f, Paint(whiteBold).apply { textSize = 18f })
            pc.drawText("#${doc.docNumber} • ${doc.serviceTitle.take(44)}", 40f, 54f, whiteRegular)

            var py = 96f
            fun drawPhotoRow(title: String, photos: List<JobPhotoEntry>) {
                if (photos.isEmpty() || py > 640f) return
                pc.drawText(title.uppercase(Locale.US), 40f, py, labelPaint)
                py += 12f
                val cols = 3
                val boxW = 166f
                val boxH = 128f
                val gap = 17f
                photos.take(6).forEachIndexed { idx, entry ->
                    val col = idx % cols
                    val row = idx / cols
                    val left = 40f + col * (boxW + gap)
                    val top = py + row * (boxH + 14f)
                    if (top + boxH > 730f) return@forEachIndexed
                    val bmp = JobPhotoManager.decodeThumbnail(entry.file, maxDim = 500)
                    if (bmp != null) {
                        val framePaint = Paint().apply { color = lightTint }
                        pc.drawRoundRect(left, top, left + boxW, top + boxH, 6f, 6f, framePaint)
                        val src = Rect(0, 0, bmp.width, bmp.height)
                        val dst = RectF(left + 4f, top + 4f, left + boxW - 4f, top + boxH - 4f)
                        pc.drawBitmap(bmp, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                        bmp.recycle()
                    }
                }
                val rowCount = ((photos.take(6).size - 1) / cols) + 1
                py += rowCount * (boxH + 14f) + 22f
            }

            drawPhotoRow("Before Photos", beforePhotos)
            drawPhotoRow("After Photos", afterPhotos)
            pc.drawText("Generated with QuickBill • Handyman & Small Home Renos", 306f, 760f, footerPaint)
            pdf.finishPage(photoPage)
        }

        FileOutputStream(pdfFile).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${doc.parsedType.label} #${doc.docNumber} - ${profile.businessName}")
            putExtra(
                Intent.EXTRA_TEXT,
                buildDocumentSummaryText(doc, profile)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${doc.parsedType.label} PDF"))
    }

    fun shareTextSummary(context: Context, doc: InvoiceDoc, profile: BusinessProfile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${doc.parsedType.label} #${doc.docNumber} — ${doc.serviceTitle}")
            putExtra(Intent.EXTRA_TEXT, buildDocumentSummaryText(doc, profile))
        }
        context.startActivity(Intent.createChooser(intent, "Send ${doc.parsedType.label} Message"))
    }

    fun shareLeadFollowUp(context: Context, lead: ClientLead, profile: BusinessProfile, script: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Following up on ${lead.jobSummary}")
            putExtra(Intent.EXTRA_TEXT, script)
        }
        context.startActivity(Intent.createChooser(intent, "Send Follow-Up"))
    }

    private fun buildDocumentSummaryText(doc: InvoiceDoc, profile: BusinessProfile): String = buildString {
        appendLine("Hi ${doc.clientName},")
        appendLine()
        appendLine("Here is your ${doc.parsedType.label.lowercase()} #${doc.docNumber} from ${profile.businessName.ifBlank { "me" }}:")
        appendLine("Job: ${doc.serviceTitle}")
        appendLine("Total: ${formatCurrency(doc.total)} (Net ${doc.dueDays} days)")
        if (doc.depositPercent > 0.0) {
            appendLine("Materials deposit to schedule (${String.format(Locale.US, "%.0f", doc.depositPercent)}%): ${formatCurrency(doc.depositAmount)}")
            appendLine("Balance upon completion: ${formatCurrency(doc.balanceDue)}")
        }
        if (profile.paymentHandle.isNotBlank()) {
            appendLine("Pay via: ${profile.paymentHandle}")
        }
        if (doc.notes.isNotBlank()) {
            appendLine()
            appendLine(doc.notes)
        }
        appendLine()
        append("Reply to lock in your spot on the schedule — thank you!")
    }

    fun leadScripts(lead: ClientLead, profile: BusinessProfile): List<Pair<String, String>> {
        val sender = profile.ownerName.ifBlank { profile.businessName }
        return listOf(
            "Walkthrough & Bid Intro" to
                "Hi ${lead.clientName}! Thanks for reaching out about ${lead.jobSummary}. Based on what you described, my ballpark estimate is around ${formatCurrency(lead.estimatedValue)} including standard prep. Want me to stop by for a quick walkthrough or send a formal PDF quote?",
            "Materials & Schedule Follow-Up" to
                "Hey ${lead.clientName}, checking back in on ${lead.jobSummary}! I'm ordering materials for next week's jobs and have an open day to knock this out for you. Reply here if you'd like me to hold the slot. — $sender",
            "Estimate Approval Check-In" to
                "Hi ${lead.clientName}, wanted to make sure the ${formatCurrency(lead.estimatedValue)} estimate for ${lead.jobSummary} came through cleanly. Happy to adjust scope or materials if needed — just let me know!"
        )
    }
}
