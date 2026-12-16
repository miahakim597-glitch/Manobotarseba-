package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Beneficiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReliefTokenGenerator {

    fun reliefTokenCode(b: Beneficiary): String {
        val idPart = b.id.filter { it.isLetterOrDigit() }.take(6).uppercase().ifBlank { "BENEF" }
        return "REL-$idPart-${b.aidCount}"
    }

    fun reliefQrPayload(b: Beneficiary): String =
        "CUMILLA_SHEBA_RELIEF|ID:${b.id}|TOK:${reliefTokenCode(b)}|NAME:${b.name}|PHONE:${b.phone}|NID:${b.nidOrId}|AREA:${b.area}|FAM:${b.familyMembers}|AID:${b.aidType}|DATE:${b.lastAidDate}|COUNT:${b.aidCount}"

    suspend fun shareReliefTokenHdPng(context: Context, beneficiary: Beneficiary) {
        val tokenCode = reliefTokenCode(beneficiary)
        val file = withContext(Dispatchers.IO) {
            val logoBitmap = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
            }.getOrNull()
            val sheet = renderReliefSlipBitmap(beneficiary, logoBitmap)
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val outFile = File(dir, "relief_token_${tokenCode}.png")
            FileOutputStream(outFile).use { out ->
                sheet.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            sheet.recycle()
            logoBitmap?.recycle()
            outFile
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${beneficiary.name} — ত্রাণ টোকেন স্লিপ ($tokenCode)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "HD ত্রাণ টোকেন স্লিপ শেয়ার / সেভ করুন"))
    }

    suspend fun generateReliefTokenPdf(context: Context, beneficiary: Beneficiary) {
        val tokenCode = reliefTokenCode(beneficiary)
        val file = withContext(Dispatchers.IO) {
            val logoBitmap = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
            }.getOrNull()
            val slip = renderReliefSlipBitmap(beneficiary, logoBitmap)
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val outFile = File(dir, "relief_token_${tokenCode}.pdf")
            val doc = PdfDocument()
            val pageW = 1190
            val pageH = 1684
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val availW = pageW - 96f
            val availH = pageH - 96f
            val scale = minOf(availW / slip.width.toFloat(), availH / slip.height.toFloat())
            val drawW = slip.width * scale
            val drawH = slip.height * scale
            val left = (pageW - drawW) / 2f
            val top = (pageH - drawH) / 2f
            canvas.drawBitmap(
                slip,
                null,
                RectF(left, top, left + drawW, top + drawH),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )

            doc.finishPage(page)
            FileOutputStream(outFile).use { out -> doc.writeTo(out) }
            doc.close()
            slip.recycle()
            logoBitmap?.recycle()
            outFile
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${beneficiary.name} — প্রিন্টেবল ত্রাণ টোকেন ($tokenCode)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "ত্রাণ টোকেন PDF প্রিন্ট / শেয়ার করুন"))
    }

    private fun renderReliefSlipBitmap(b: Beneficiary, logoBitmap: Bitmap?): Bitmap {
        val width = 1200
        val height = 1680
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val emerald = Color.parseColor("#0A7D3B")
        val emeraldDark = Color.parseColor("#065A2A")
        val trustBlue = Color.parseColor("#0D47A1")
        val goldAccent = Color.parseColor("#D97706")
        val slateInk = Color.parseColor("#0F172A")
        val slateMuted = Color.parseColor("#475569")

        canvas.drawColor(Color.parseColor("#F1F5F9"))

        val cardBounds = RectF(56f, 56f, width - 56f, height - 56f)
        val radius = 34f
        canvas.drawRoundRect(
            RectF(cardBounds.left + 4f, cardBounds.top + 8f, cardBounds.right + 4f, cardBounds.bottom + 12f),
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#180F172A") }
        )
        canvas.drawRoundRect(cardBounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(cardBounds, radius, radius, Path.Direction.CW) })

        // Header Ribbon
        val headerH = 210f
        val headerRect = RectF(cardBounds.left, cardBounds.top, cardBounds.right, cardBounds.top + headerH)
        canvas.drawRect(
            headerRect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    headerRect.left, headerRect.top, headerRect.right, headerRect.bottom,
                    emeraldDark, trustBlue, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRect(
            RectF(cardBounds.left, cardBounds.top + headerH, cardBounds.right, cardBounds.top + headerH + 8f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent }
        )

        val logoCx = cardBounds.left + 110f
        val logoCy = cardBounds.top + 105f
        val logoRadius = 60f
        canvas.drawCircle(logoCx, logoCy, logoRadius + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        if (logoBitmap != null) {
            drawCircularBitmap(canvas, logoBitmap, logoCx, logoCy, logoRadius)
        }

        val textStartX = cardBounds.left + 196f
        canvas.drawText(
            AppConstants.APP_TITLE,
            textStartX,
            cardBounds.top + 78f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 38f
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        canvas.drawText(
            AppConstants.ORGANIZATION_NAME,
            textStartX,
            cardBounds.top + 118f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DCFCE7")
                textSize = 26f
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        canvas.drawText(
            "ত্রাণ / মানবিক সহায়তা বিতরণ টোকেন স্লিপ (RELIEF TOKEN)",
            textStartX,
            cardBounds.top + 158f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DBEAFE")
                textSize = 21f
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        // Token & Anti-Duplicate Strip
        val pad = 48f
        val innerLeft = cardBounds.left + pad
        val innerRight = cardBounds.right - pad
        var curY = cardBounds.top + headerH + 40f

        val tokenCode = reliefTokenCode(b)
        val badgeW = (innerRight - innerLeft - 24f) / 2f
        val tokBox = RectF(innerLeft, curY, innerLeft + badgeW, curY + 104f)
        canvas.drawRoundRect(tokBox, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") })
        canvas.drawRoundRect(tokBox, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trustBlue
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })
        canvas.drawText(
            "টোকেন নম্বর (TOKEN ID)",
            tokBox.centerX(),
            tokBox.top + 36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateMuted
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )
        canvas.drawText(
            tokenCode,
            tokBox.centerX(),
            tokBox.top + 80f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = trustBlue
                textSize = 32f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        val dupBox = RectF(tokBox.right + 24f, curY, innerRight, curY + 104f)
        val isRepeat = b.aidCount > 1L
        val dupBg = if (isRepeat) Color.parseColor("#FEF3C7") else Color.parseColor("#EAF7EF")
        val dupInk = if (isRepeat) Color.parseColor("#B45309") else emeraldDark
        canvas.drawRoundRect(dupBox, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dupBg })
        canvas.drawRoundRect(dupBox, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dupInk
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })
        canvas.drawText(
            "ডুপ্লিকেট সুরক্ষা (AID COUNT)",
            dupBox.centerX(),
            dupBox.top + 36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateMuted
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )
        canvas.drawText(
            "সহায়তা ক্রম: #${b.aidCount} বার",
            dupBox.centerX(),
            dupBox.top + 80f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dupInk
                textSize = 31f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        curY += 132f

        // Beneficiary Details Box
        val infoBox = RectF(innerLeft, curY, innerRight, curY + 460f)
        canvas.drawRoundRect(infoBox, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") })
        canvas.drawRoundRect(infoBox, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })

        var lineY = infoBox.top + 48f
        val infoPadX = infoBox.left + 32f
        val infoTextWidth = (infoBox.width() - 64f).toInt()

        fun drawRow(label: String, value: String, highlightColor: Int = slateInk) {
            if (value.isBlank()) return
            val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateMuted
                textSize = 21f
            }
            val valTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = highlightColor
                textSize = 27f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(label, infoPadX, lineY, lblP)
            lineY += 10f
            val layout = StaticLayout.Builder.obtain(value, 0, value.length, valTp, infoTextWidth)
                .setMaxLines(2)
                .build()
            canvas.save()
            canvas.translate(infoPadX, lineY)
            layout.draw(canvas)
            canvas.restore()
            lineY += layout.height + 20f
        }

        drawRow("উপকারভোগী / পরিবার প্রধানের নাম", b.name, slateInk)
        drawRow(
            "মোবাইল ও এনআইডি",
            buildString {
                append(b.phone.ifBlank { "নেই" })
                if (b.nidOrId.isNotBlank()) append("   •   NID/ID: ${b.nidOrId}")
            },
            trustBlue
        )
        drawRow("এলাকা / ওয়ার্ড ও পরিবার সদস্য", "${b.area}  •  পরিবার সদস্য: ${b.familyMembers} জন")
        drawRow("সহায়তার ধরন ও বিতরণের তারিখ", "${b.aidType}  (${b.lastAidDate})", emeraldDark)
        if (b.notes.isNotBlank()) {
            drawRow("অতিরিক্ত তথ্য / মন্তব্য", b.notes, slateMuted)
        }

        curY = infoBox.bottom + 36f

        // Crisp HD QR Verification Section
        val qrSectionRect = RectF(innerLeft, curY, innerRight, curY + 420f)
        canvas.drawRoundRect(qrSectionRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(qrSectionRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        })

        val qrSize = 310f
        val qrLeft = qrSectionRect.centerX() - qrSize / 2f
        val qrTop = qrSectionRect.top + 28f
        val qrBitmap = QrAndPdfGenerator.generateQrBitmap(reliefQrPayload(b), 680)
        if (qrBitmap != null) {
            val crispPaint = Paint().apply {
                isAntiAlias = false
                isFilterBitmap = false
            }
            canvas.drawBitmap(qrBitmap, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), crispPaint)
            qrBitmap.recycle()
        }
        canvas.drawText(
            "QR স্ক্যান করে যাচাই করুন • ডুপ্লিকেট বিতরণ প্রতিরোধ টোকেন",
            qrSectionRect.centerX(),
            qrSectionRect.bottom - 26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emeraldDark
                textSize = 23f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        // Signature Strip
        val sigY = cardBounds.bottom - 146f
        val halfW = (innerRight - innerLeft - 40f) / 2f
        val linePaint = Paint().apply {
            color = Color.parseColor("#64748B")
            strokeWidth = 2f
        }
        canvas.drawLine(innerLeft + 24f, sigY, innerLeft + halfW - 24f, sigY, linePaint)
        canvas.drawText(
            "উপকারভোগীর স্বাক্ষর / টিপসই",
            innerLeft + halfW / 2f,
            sigY + 34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateMuted
                textSize = 21f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        val rightSigStart = innerLeft + halfW + 40f
        canvas.drawLine(rightSigStart + 24f, sigY, innerRight - 24f, sigY, linePaint)
        canvas.drawText(
            "বিতরণকারীর স্বাক্ষর ও সিল",
            rightSigStart + halfW / 2f,
            sigY + 34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emeraldDark
                textSize = 21f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        // Bottom Footer Bar
        val footerTop = cardBounds.bottom - 68f
        canvas.drawRect(
            RectF(cardBounds.left, footerTop, cardBounds.right, cardBounds.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk }
        )
        canvas.drawText(
            "OFFICIAL RELIEF DISTRIBUTION SLIP  •  ${AppConstants.ORGANIZATION_NAME}",
            cardBounds.centerX(),
            cardBounds.bottom - 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#86EFAC")
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        canvas.restore()

        canvas.drawRoundRect(
            cardBounds,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        return bmp
    }

    private fun drawCircularBitmap(canvas: Canvas, bitmap: Bitmap, cx: Float, cy: Float, radius: Float) {
        val size = (radius * 2f).toInt().coerceAtLeast(2)
        val scaled = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = android.graphics.Matrix().apply {
            setTranslate(cx - radius, cy - radius)
        }
        shader.setLocalMatrix(matrix)
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
    }
}
