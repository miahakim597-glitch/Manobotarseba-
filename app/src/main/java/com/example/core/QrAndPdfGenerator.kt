package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.BloodRequest
import com.example.data.model.DonationRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.FinancialSummary
import com.example.data.model.MemberContribution
import com.example.data.model.Volunteer
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

object QrAndPdfGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.parseColor("#0F172A") else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun shareBloodRequestText(context: Context, req: BloodRequest) {
        val urgencyBn = when (req.urgency) {
            "critical" -> "অতি জরুরি"
            "urgent" -> "জরুরি"
            else -> "সাধারণ"
        }
        val text = buildString {
            appendLine("🩸 জরুরি রক্তের প্রয়োজন ($urgencyBn)")
            appendLine("রক্তের গ্রুপ: ${req.bloodGroup} (${req.units} ব্যাগ)")
            appendLine("রোগীর নাম: ${req.patientName}")
            appendLine("হাসপাতাল: ${req.hospital}")
            appendLine("স্থান: ${req.location}")
            appendLine("প্রয়োজনের তারিখ: ${req.requiredDate}")
            appendLine("যোগাযোগ: ${req.contact}")
            appendLine()
            append("— ${AppConstants.APP_TITLE} (${AppConstants.ORGANIZATION_NAME})")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "জরুরি রক্তের প্রয়োজন (${req.bloodGroup})")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "রক্তের অনুরোধ শেয়ার করুন"))
    }

    private fun saveAndSharePdf(
        context: Context,
        fileName: String,
        chooserTitle: String,
        draw: (Canvas, Int, Int) -> Unit
    ) {
        val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
        val file = File(dir, fileName)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        draw(page.canvas, pageInfo.pageWidth, pageInfo.pageHeight)
        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    private fun titlePaint(colorHex: String = "#0F9D58", size: Float = 20f) = Paint().apply {
        color = Color.parseColor(colorHex)
        textSize = size
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }

    private fun bodyPaint(colorHex: String = "#0F172A", size: Float = 13f, bold: Boolean = false) = Paint().apply {
        color = Color.parseColor(colorHex)
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        isAntiAlias = true
    }

    private fun linePaint(colorHex: String = "#CBD5E1") = Paint().apply {
        color = Color.parseColor(colorHex)
        strokeWidth = 1.2f
    }

    private fun drawOrgHeader(canvas: Canvas, width: Int, docTitle: String) {
        val border = Paint().apply {
            color = Color.parseColor("#0F9D58")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRect(28f, 28f, width - 28f, 814f, border)
        canvas.drawText(AppConstants.APP_TITLE, 52f, 70f, titlePaint("#0F9D58", 22f))
        canvas.drawText(AppConstants.ORGANIZATION_NAME, 52f, 94f, bodyPaint("#0F172A", 14f, true))
        canvas.drawText(AppConstants.TAGLINE, 52f, 114f, bodyPaint("#64748B", 11f))
        canvas.drawLine(48f, 130f, width - 48f, 130f, linePaint())
        canvas.drawText(docTitle, 52f, 162f, titlePaint("#1D4ED8", 16f))
    }

    fun generateIdCardPdf(
        context: Context,
        name: String,
        roleOrPosition: String,
        bloodGroup: String,
        phone: String,
        memberCode: String,
        statusLabel: String,
        extraLine: String = ""
    ) {
        val qrPayload = "CUMILLA_SHEBA|ID:$memberCode|NAME:$name|POS:$roleOrPosition|BG:$bloodGroup|STATUS:$statusLabel"
        val qrBitmap = generateQrBitmap(qrPayload, 220)
        saveAndSharePdf(
            context = context,
            fileName = "id_card_${memberCode.take(12)}.pdf",
            chooserTitle = "ডিজিটাল আইডি কার্ড শেয়ার করুন"
        ) { canvas, width, _ ->
            drawOrgHeader(canvas, width, "ডিজিটাল সদস্য / স্বেচ্ছাসেবক পরিচয়পত্র")
            var y = 205f
            val step = 30f
            canvas.drawText("নাম: $name", 52f, y, bodyPaint("#0F172A", 15f, true)); y += step
            canvas.drawText("পদবী / ভূমিকা: $roleOrPosition", 52f, y, bodyPaint()); y += step
            canvas.drawText("আইডি নম্বর: ${memberCode.take(16)}", 52f, y, bodyPaint()); y += step
            canvas.drawText("ফোন: ${phone.ifBlank { "প্রযোজ্য নয়" }}", 52f, y, bodyPaint()); y += step
            canvas.drawText("রক্তের গ্রুপ: ${bloodGroup.ifBlank { "প্রযোজ্য নয়" }}", 52f, y, bodyPaint("#DC2626", 14f, true)); y += step
            canvas.drawText("অবস্থা: $statusLabel", 52f, y, bodyPaint("#0F9D58", 13f, true)); y += step
            if (extraLine.isNotBlank()) {
                canvas.drawText(extraLine, 52f, y, bodyPaint()); y += step
            }
            if (qrBitmap != null) {
                canvas.drawBitmap(qrBitmap, (width - qrBitmap.width) / 2f, 440f, null)
                canvas.drawText("যাচাই করতে QR কোড স্ক্যান করুন", 190f, 685f, bodyPaint("#64748B", 11f))
            }
        }
    }

    fun generateContributionReceiptPdf(context: Context, c: MemberContribution) {
        saveAndSharePdf(
            context = context,
            fileName = "receipt_${c.id.take(10)}.pdf",
            chooserTitle = "সদস্য চাঁদার রসিদ শেয়ার করুন"
        ) { canvas, width, _ ->
            drawOrgHeader(canvas, width, "সদস্য মাসিক চাঁদা রসিদ (Contribution Receipt)")
            var y = 210f
            val step = 32f
            canvas.drawText("রসিদ নম্বর: ${c.id.take(14)}", 52f, y, bodyPaint(bold = true)); y += step
            canvas.drawText("সদস্যের নাম: ${c.memberName}", 52f, y, bodyPaint()); y += step
            canvas.drawText("মাস: ${c.month}", 52f, y, bodyPaint()); y += step
            canvas.drawText("নির্ধারিত পরিমাণ: ৳${c.expectedAmount.toInt()}", 52f, y, bodyPaint()); y += step
            canvas.drawText("পরিশোধিত পরিমাণ: ৳${c.paidAmount.toInt()}", 52f, y, bodyPaint("#0F9D58", 15f, true)); y += step
            canvas.drawText("বকেয়া পরিমাণ: ৳${c.dueAmount.toInt()}", 52f, y, bodyPaint(if (c.dueAmount > 0) "#DC2626" else "#0F172A", 14f, true)); y += step
            canvas.drawText("পরিশোধের তারিখ: ${c.paymentDate}", 52f, y, bodyPaint()); y += step
            canvas.drawText("পেমেন্ট মাধ্যম: ${c.paymentMethod}", 52f, y, bodyPaint()); y += step + 18f
            canvas.drawLine(48f, y, width - 48f, y, linePaint())
            y += 28f
            canvas.drawText("মানবতার সেবায় আপনার অবদানের জন্য আন্তরিক ধন্যবাদ।", 52f, y, bodyPaint("#64748B", 12f))
        }
    }

    fun generateDonationReceiptPdf(context: Context, d: DonationRecord) {
        saveAndSharePdf(
            context = context,
            fileName = "donation_${d.id.take(10)}.pdf",
            chooserTitle = "অনুদানের রসিদ শেয়ার করুন"
        ) { canvas, width, _ ->
            drawOrgHeader(canvas, width, "মানবিক অনুদান রসিদ (Donation Receipt)")
            var y = 210f
            val step = 32f
            canvas.drawText("রসিদ নম্বর: ${d.id.take(14)}", 52f, y, bodyPaint(bold = true)); y += step
            canvas.drawText("দাতার নাম: ${d.donorName}", 52f, y, bodyPaint(size = 15f, bold = true)); y += step
            canvas.drawText("অনুদানের পরিমাণ: ৳${d.amount.toInt()}", 52f, y, bodyPaint("#0F9D58", 16f, true)); y += step
            canvas.drawText("উদ্দেশ্য: ${d.purpose}", 52f, y, bodyPaint()); y += step
            canvas.drawText("তারিখ: ${d.donationDate}", 52f, y, bodyPaint()); y += step
            canvas.drawText("মাধ্যম: ${d.paymentMethod}", 52f, y, bodyPaint()); y += step + 18f
            canvas.drawLine(48f, y, width - 48f, y, linePaint())
            y += 28f
            canvas.drawText("মানুষের পাশে দাঁড়ানোর জন্য কুমিল্লা সেবামূলক সংগঠনের পক্ষ থেকে কৃতজ্ঞতা।", 52f, y, bodyPaint("#64748B", 12f))
        }
    }

    fun generateFinancialReportPdf(
        context: Context,
        summary: FinancialSummary,
        contributions: List<MemberContribution>,
        donations: List<DonationRecord>,
        expenses: List<ExpenseRecord>
    ) {
        saveAndSharePdf(
            context = context,
            fileName = "financial_transparency_report.pdf",
            chooserTitle = "আর্থিক স্বচ্ছতা রিপোর্ট শেয়ার করুন"
        ) { canvas, width, _ ->
            drawOrgHeader(canvas, width, "আর্থিক স্বচ্ছতা প্রতিবেদন (Financial Transparency Report)")
            var y = 200f
            canvas.drawText("মোট সদস্য চাঁদা: +৳${summary.totalContributions.toInt()}", 52f, y, bodyPaint("#0F9D58", 14f, true)); y += 24f
            canvas.drawText("মোট অনুদান: +৳${summary.totalDonations.toInt()}", 52f, y, bodyPaint("#1D4ED8", 14f, true)); y += 24f
            canvas.drawText("মোট ব্যয়: -৳${summary.totalExpenses.toInt()}", 52f, y, bodyPaint("#DC2626", 14f, true)); y += 26f
            canvas.drawText("বর্তমান নিট তহবিল: ৳${summary.currentBalance.toInt()}", 52f, y, titlePaint("#0F172A", 16f)); y += 26f
            canvas.drawLine(48f, y, width - 48f, y, linePaint()); y += 26f

            canvas.drawText("সাম্প্রতিক চাঁদা (${contributions.size}টি):", 52f, y, bodyPaint(bold = true)); y += 20f
            contributions.take(5).forEach { c ->
                canvas.drawText("• ${c.memberName} (${c.month}) — ৳${c.paidAmount.toInt()}", 62f, y, bodyPaint(size = 11f)); y += 18f
            }
            y += 10f
            canvas.drawText("সাম্প্রতিক অনুদান (${donations.size}টি):", 52f, y, bodyPaint(bold = true)); y += 20f
            donations.take(5).forEach { d ->
                canvas.drawText("• ${d.donorName} (${d.purpose}) — ৳${d.amount.toInt()}", 62f, y, bodyPaint(size = 11f)); y += 18f
            }
            y += 10f
            canvas.drawText("সাম্প্রতিক ব্যয় (${expenses.size}টি):", 52f, y, bodyPaint(bold = true)); y += 20f
            expenses.take(5).forEach { e ->
                canvas.drawText("• ${e.title} (${e.expenseDate}) — ৳${e.amount.toInt()}", 62f, y, bodyPaint(size = 11f)); y += 18f
            }
        }
    }

    fun generateVolunteerCertificatePdf(context: Context, v: Volunteer) {
        val qrPayload = "CUMILLA_SHEBA_CERT|VOL:${v.id}|NAME:${v.name}|EVENTS:${v.eventsParticipated}|HOURS:${v.totalHours}"
        val qr = generateQrBitmap(qrPayload, 160)
        saveAndSharePdf(
            context = context,
            fileName = "certificate_${v.id.take(10)}.pdf",
            chooserTitle = "স্বেচ্ছাসেবক প্রশংসাপত্র শেয়ার করুন"
        ) { canvas, width, _ ->
            drawOrgHeader(canvas, width, "স্বেচ্ছাসেবক সম্মাননা প্রশংসাপত্র (Certificate of Appreciation)")
            var y = 230f
            canvas.drawText("এই মর্মে প্রত্যয়ন করা যাচ্ছে যে,", 52f, y, bodyPaint("#64748B", 13f)); y += 36f
            canvas.drawText(v.name, 52f, y, titlePaint("#0F172A", 24f)); y += 36f
            canvas.drawText("দক্ষতা: ${v.skills} • স্বীকৃতি: ${v.badgeLevel.ifBlank { "সক্রিয় স্বেচ্ছাসেবক" }}", 52f, y, bodyPaint("#0F9D58", 13f, true)); y += 30f
            canvas.drawText("মোট অংশগ্রহণকৃত কার্যক্রম: ${v.eventsParticipated} টি", 52f, y, bodyPaint(size = 14f)); y += 26f
            canvas.drawText("মোট স্বেচ্ছাশ্রম: ${v.totalHours} ঘণ্টা", 52f, y, bodyPaint(size = 14f)); y += 40f
            canvas.drawText("কুমিল্লা সেবামূলক সংগঠনের মানবিক কার্যক্রমে নিষ্ঠা ও মানবসেবার জন্য", 52f, y, bodyPaint()); y += 22f
            canvas.drawText("সংগঠনের পক্ষ থেকে আন্তরিক সম্মাননা প্রদান করা হলো।", 52f, y, bodyPaint())
            if (qr != null) {
                canvas.drawBitmap(qr, width - 210f, 560f, null)
            }
            canvas.drawLine(52f, 700f, 220f, 700f, linePaint("#0F172A"))
            canvas.drawText("সংগঠন কর্তৃপক্ষ", 78f, 720f, bodyPaint("#64748B", 11f))
        }
    }
}
