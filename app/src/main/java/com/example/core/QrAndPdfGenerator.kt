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
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.BloodRequest
import com.example.data.model.DonationRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.FinancialSummary
import com.example.data.model.MemberContribution
import com.example.data.model.Volunteer
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object QrAndPdfGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 768): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 1
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            val darkInk = Color.parseColor("#0F172A")
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) darkInk else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    private suspend fun loadRemotePhotoBitmap(photoUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        if (photoUrl.isBlank()) return@withContext null
        runCatching {
            val conn = (URL(photoUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
            }
            conn.inputStream.use { input ->
                val raw = BitmapFactory.decodeStream(input) ?: return@runCatching null
                val maxDim = 512
                if (raw.width > maxDim || raw.height > maxDim) {
                    val scale = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * scale).toInt().coerceAtLeast(1),
                        (raw.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    raw
                }
            }
        }.getOrNull()
    }

    private fun loadLogoBitmap(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
    }.getOrNull()

    suspend fun renderIdCardSheetPreviewBitmap(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ): Bitmap = withContext(Dispatchers.IO) {
        val photoBitmap = loadRemotePhotoBitmap(data.photoUrl)
        val logoBitmap = loadLogoBitmap(context)
        renderIdCardSheetBitmap(
            data = data,
            logoBitmap = logoBitmap,
            photoBitmap = photoBitmap,
            signatureBitmap = signatureBitmap
        )
    }

    suspend fun shareIdCardHdPng(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ) {
        val file = withContext(Dispatchers.IO) {
            val photoBitmap = loadRemotePhotoBitmap(data.photoUrl)
            val logoBitmap = loadLogoBitmap(context)
            val sheet = renderIdCardSheetBitmap(
                data = data,
                logoBitmap = logoBitmap,
                photoBitmap = photoBitmap,
                signatureBitmap = signatureBitmap
            )
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val outFile = File(dir, "id_card_hd_${data.displayIdCode}.png")
            FileOutputStream(outFile).use { out ->
                sheet.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            sheet.recycle()
            outFile
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${data.name} — স্মার্ট আইডি কার্ড (HD)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "HD আইডি কার্ড শেয়ার / সেভ করুন")
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(viewIntent)
        }
    }

    private const val BD_NID_ASPECT_RATIO = 85.60f / 53.98f

    suspend fun generateIdCardPdf(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ) {
        val file = withContext(Dispatchers.IO) {
            val photoBitmap = loadRemotePhotoBitmap(data.photoUrl)
            val logoBitmap = loadLogoBitmap(context)
            val frontBmp = renderSingleIdCardBitmap(
                isFront = true,
                data = data,
                logoBitmap = logoBitmap,
                photoBitmap = photoBitmap,
                signatureBitmap = null
            )
            val backBmp = renderSingleIdCardBitmap(
                isFront = false,
                data = data,
                logoBitmap = logoBitmap,
                photoBitmap = null,
                signatureBitmap = signatureBitmap
            )
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val outFile = File(dir, "id_card_${data.displayIdCode}.pdf")
            val doc = PdfDocument()
            // Standard ISO A4 in PostScript points (210mm x 297mm = 595 x 842 pt)
            val pageW = 595
            val pageH = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            // Header
            canvas.drawText("${data.appTitle} — ${data.orgName}", 36f, 44f, titlePaint("#0A7D3B", 16f))
            canvas.drawText(
                "Bangladesh NID Print Size (85.60mm × 53.98mm • 1:1 Cut-Out) • ${data.displayIdCode}",
                36f,
                62f,
                bodyPaint("#475569", 9.5f)
            )
            canvas.drawLine(36f, 72f, pageW - 36f, 72f, linePaint("#CBD5E1"))

            // Exact 1:1 Physical Bangladesh Smart NID Size (85.60mm x 53.98mm -> 242.65pt x 153.01pt)
            val ptPerMm = 72f / 25.4f
            val nidW = 85.60f * ptPerMm
            val nidH = 53.98f * ptPerMm
            val gap11 = 22f
            val left11 = (pageW - (nidW * 2f + gap11)) / 2f
            val top11 = 104f

            val sectionLabelP = bodyPaint("#1241A8", 9f, bold = true)
            canvas.drawText("1:1 প্রিন্ট ও কাটিং সাইজ (৮৫.৬০ × ৫৩.৯৮ মি.মি. — হুবহু বাংলাদেশ NID মাপ)", left11, top11 - 14f, sectionLabelP)

            val sideLabelP = bodyPaint("#334155", 8.5f, bold = true)
            canvas.drawText("সামনের দিক (FRONT)", left11, top11 - 3f, sideLabelP)
            canvas.drawText("পিছনের দিক (BACK)", left11 + nidW + gap11, top11 - 3f, sideLabelP)

            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val fRect11 = RectF(left11, top11, left11 + nidW, top11 + nidH)
            val bRect11 = RectF(left11 + nidW + gap11, top11, left11 + nidW * 2f + gap11, top11 + nidH)
            canvas.drawBitmap(frontBmp, null, fRect11, bmpPaint)
            canvas.drawBitmap(backBmp, null, bRect11, bmpPaint)

            // Dashed scissor crop guides around the 1:1 cards
            val cropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
            }
            canvas.drawRect(RectF(fRect11.left - 3f, fRect11.top - 3f, fRect11.right + 3f, fRect11.bottom + 3f), cropPaint)
            canvas.drawRect(RectF(bRect11.left - 3f, bRect11.top - 3f, bRect11.right + 3f, bRect11.bottom + 3f), cropPaint)

            // Divider before larger HD Screen Preview
            val divY = top11 + nidH + 28f
            canvas.drawLine(36f, divY, pageW - 36f, divY, cropPaint)
            canvas.drawText("HD প্রিভিউ (অফিসিয়াল স্মার্ট আইডি কার্ড • ${data.name})", 36f, divY + 18f, sectionLabelP)

            // Large HD Stacked Preview on bottom half of A4 page (keeps exact 85.60:53.98 aspect)
            val previewW = 342f
            val previewH = previewW / BD_NID_ASPECT_RATIO
            val previewLeft = (pageW - previewW) / 2f
            val previewTop1 = divY + 32f
            val previewTop2 = previewTop1 + previewH + 18f

            canvas.drawBitmap(frontBmp, null, RectF(previewLeft, previewTop1, previewLeft + previewW, previewTop1 + previewH), bmpPaint)
            canvas.drawBitmap(backBmp, null, RectF(previewLeft, previewTop2, previewLeft + previewW, previewTop2 + previewH), bmpPaint)

            canvas.drawText(
                "${data.orgName} • ${data.orgTagline} • Official Smart Identity Card",
                pageW / 2f,
                pageH - 22f,
                bodyPaint("#64748B", 8.5f).apply { textAlign = Paint.Align.CENTER }
            )

            doc.finishPage(page)
            FileOutputStream(outFile).use { out -> doc.writeTo(out) }
            doc.close()
            frontBmp.recycle()
            backBmp.recycle()
            outFile
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${data.name} — প্রিন্টেবল স্মার্ট আইডি কার্ড PDF")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "স্মার্ট আইডি কার্ড PDF শেয়ার করুন")
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(viewIntent)
        }
    }

    private fun renderSingleIdCardBitmap(
        isFront: Boolean,
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        photoBitmap: Bitmap?,
        signatureBitmap: Bitmap?
    ): Bitmap {
        // 508 DPI crisp print output at exact Bangladesh NID ratio (85.60mm x 53.98mm)
        val outW = 1712
        val outH = 1080
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val baseW = 1520f
        val baseH = baseW / BD_NID_ASPECT_RATIO
        val scale = outW / baseW
        canvas.scale(scale, scale)
        val bounds = RectF(0f, 0f, baseW, baseH)
        if (isFront) {
            drawFrontIdCard(
                canvas = canvas,
                bounds = bounds,
                data = data,
                logoBitmap = logoBitmap,
                photoBitmap = photoBitmap
            )
        } else {
            drawBackIdCard(
                canvas = canvas,
                bounds = bounds,
                data = data,
                logoBitmap = logoBitmap,
                signatureBitmap = signatureBitmap
            )
        }
        return bmp
    }

    private fun renderIdCardSheetBitmap(
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        photoBitmap: Bitmap?,
        signatureBitmap: Bitmap?
    ): Bitmap {
        val sheetW = 1660
        val cardW = 1520f
        val cardH = cardW / BD_NID_ASPECT_RATIO
        val sheetH = (86f + cardH + 92f + cardH + 96f).toInt()
        val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)

        // Subtle cool-white presentation mat background
        canvas.drawColor(Color.parseColor("#F1F5F9"))

        val left = (sheetW - cardW) / 2f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("সামনের দিক • FRONT SIDE (85.60 × 53.98 mm)", left + 8f, 64f, labelPaint)
        drawFrontIdCard(
            canvas = canvas,
            bounds = RectF(left, 86f, left + cardW, 86f + cardH),
            data = data,
            logoBitmap = logoBitmap,
            photoBitmap = photoBitmap
        )

        val backTop = 86f + cardH + 92f
        canvas.drawText("পিছনের দিক • BACK SIDE (85.60 × 53.98 mm)", left + 8f, backTop - 22f, labelPaint)
        drawBackIdCard(
            canvas = canvas,
            bounds = RectF(left, backTop, left + cardW, backTop + cardH),
            data = data,
            logoBitmap = logoBitmap,
            signatureBitmap = signatureBitmap
        )

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${data.appTitle} • ${data.orgName} • Bangladesh Standard Smart NID Size",
            sheetW / 2f,
            backTop + cardH + 46f,
            footerPaint
        )
        return sheet
    }

    private fun drawFrontIdCard(
        canvas: Canvas,
        bounds: RectF,
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        photoBitmap: Bitmap?
    ) {
        val radius = 36f
        val emerald = Color.parseColor("#0A7D3B")
        val emeraldDark = Color.parseColor("#065A2A")
        val crimson = Color.parseColor("#C62828")
        val slateInk = Color.parseColor("#0F172A")
        val slateMuted = Color.parseColor("#475569")
        val frameDark = Color.parseColor("#334155")

        // Subtle Card Shadow & Laminated Off-White Paper Card
        canvas.drawRoundRect(
            RectF(bounds.left + 4f, bounds.top + 8f, bounds.right + 4f, bounds.bottom + 12f),
            radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#180F172A") }
        )
        canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAFBF7") })

        // Classic Bangladesh NID Inset Hairline Frame
        val inset = 24f
        val inner = RectF(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        canvas.drawRect(inner, Paint().apply { color = Color.parseColor("#FCFCFA") })

        canvas.save()
        canvas.clipRect(inner)

        // Pale Circular Emblem Watermark Behind Details (classic BD NID center seal watermark)
        val wmCx = inner.left + inner.width() * 0.56f
        val wmCy = inner.top + inner.height() * 0.62f
        val wmR = minOf(inner.width(), inner.height()) * 0.30f
        canvas.drawCircle(wmCx, wmCy, wmR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16D97706")
            style = Paint.Style.STROKE
            strokeWidth = 28f
        })
        canvas.drawCircle(wmCx, wmCy, wmR * 0.68f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#110A7D3B")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        })
        canvas.drawCircle(wmCx, wmCy, wmR * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0ED97706")
        })

        // Top Classic 3-Line Bangladesh NID Header + Circular Seal Left
        val headerH = 194f
        val logoCx = inner.left + 96f
        val logoCy = inner.top + 97f
        val logoR = 56f
        canvas.drawCircle(logoCx, logoCy, logoR + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C8C62828") })
        canvas.drawCircle(logoCx, logoCy, logoR + 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        if (logoBitmap != null) {
            drawCircularBitmap(canvas, logoBitmap, logoCx, logoCy, logoR)
        }

        val headerCenterX = inner.left + 176f + (inner.width() - 204f) / 2f
        canvas.drawText(
            data.orgName,
            headerCenterX,
            inner.top + 66f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateInk
                textSize = 48f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )
        canvas.drawText(
            "${data.appTitle} • সেবামূলক ও স্বেচ্ছাসেবী সংস্থা",
            headerCenterX,
            inner.top + 114f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emerald
                textSize = 31f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )
        // Line 3: OFFICIAL ID CARD (Red) / Type (Black)
        val redPart = "OFFICIAL ID CARD"
        val blkPart = "  /  ${data.cardTypeLabel} পরিচয় পত্র"
        val redP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 33f; typeface = Typeface.DEFAULT_BOLD }
        val blkP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 33f; typeface = Typeface.DEFAULT_BOLD }
        val totalSubW = redP.measureText(redPart) + blkP.measureText(blkPart)
        val subStartX = (headerCenterX - totalSubW / 2f).coerceAtLeast(inner.left + 174f)
        canvas.drawText(redPart, subStartX, inner.top + 162f, redP)
        canvas.drawText(blkPart, subStartX + redP.measureText(redPart), inner.top + 162f, blkP)

        // Full-Width Crisp Horizontal Rule Under Header
        val ruleY = inner.top + headerH
        canvas.drawLine(inner.left, ruleY, inner.right, ruleY, Paint().apply { color = frameDark; strokeWidth = 3.5f })

        // Left Column: Portrait Photo + Crisp HD QR Code directly below
        val leftColX = inner.left + 38f
        val photoRect = RectF(leftColX, ruleY + 26f, leftColX + 278f, ruleY + 368f)
        canvas.drawRect(photoRect, Paint().apply { color = Color.WHITE })
        if (photoBitmap != null) {
            drawRoundedRectBitmap(canvas, photoBitmap, RectF(photoRect.left + 5f, photoRect.top + 5f, photoRect.right - 5f, photoRect.bottom - 5f), 4f)
        } else {
            val initial = data.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "স"
            canvas.drawText(
                initial,
                photoRect.centerX(),
                photoRect.centerY() + 38f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = emerald
                    textSize = 110f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
            )
        }
        canvas.drawRect(photoRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })

        val qrSize = 244f
        val qrLeft = photoRect.centerX() - qrSize / 2f
        val qrTop = photoRect.bottom + 24f
        val qrBox = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
        canvas.drawRect(qrBox, Paint().apply { color = Color.WHITE })
        val qrBitmap = generateQrBitmap(data.qrPayload, 768)
        if (qrBitmap != null) {
            val qrPad = 9f
            val qrDst = RectF(qrLeft + qrPad, qrTop + qrPad, qrLeft + qrSize - qrPad, qrTop + qrSize - qrPad)
            canvas.drawBitmap(qrBitmap, null, qrDst, Paint().apply { isAntiAlias = false; isFilterBitmap = false })
            qrBitmap.recycle()
        }
        canvas.drawRect(qrBox, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDark
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })

        // Right Column: Classic NID Label : Value Rows
        val infoLeft = photoRect.right + 44f
        val infoRight = inner.right - 34f
        val labelColW = 242f
        val valLeft = infoLeft + labelColW
        val valMaxW = (infoRight - valLeft).toInt().coerceAtLeast(360)

        var curY = ruleY + 54f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateMuted; textSize = 36f; typeface = Typeface.DEFAULT_BOLD }

        // Row 1: নাম (Name)
        canvas.drawText("নাম:", infoLeft, curY + 40f, labelPaint)
        val nameTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 48f; typeface = Typeface.DEFAULT_BOLD }
        val nameLayout = StaticLayout.Builder.obtain(data.name, 0, data.name.length, nameTp, valMaxW).setMaxLines(2).build()
        canvas.save()
        canvas.translate(valLeft, curY)
        nameLayout.draw(canvas)
        canvas.restore()
        curY += nameLayout.height + 26f

        // Row 2: পদবি (Designation)
        canvas.drawText("পদবি:", infoLeft, curY + 34f, labelPaint)
        val roleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = emeraldDark; textSize = 40f; typeface = Typeface.DEFAULT_BOLD }
        val roleLayout = StaticLayout.Builder.obtain(data.roleOrPosition, 0, data.roleOrPosition.length, roleTp, valMaxW).setMaxLines(1).build()
        canvas.save()
        canvas.translate(valLeft, curY)
        roleLayout.draw(canvas)
        canvas.restore()
        curY += 74f

        // Row 3: অবস্থা / ধরন
        val isActive = data.statusLabel.contains("সক্রিয়") || data.statusLabel.equals("Active", ignoreCase = true)
        canvas.drawText("অবস্থা:", infoLeft, curY + 30f, labelPaint)
        canvas.drawText(
            "${data.cardTypeLabel}  •  ● ${data.statusLabel}",
            valLeft,
            curY + 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isActive) emerald else crimson
                textSize = 35f
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        curY += 68f

        // Row 4: মোবাইল
        if (data.phone.isNotBlank()) {
            canvas.drawText("মোবাইল:", infoLeft, curY + 30f, labelPaint)
            canvas.drawText(
                data.phone,
                valLeft,
                curY + 30f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 36f; typeface = Typeface.DEFAULT_BOLD }
            )
            curY += 68f
        }

        // Row 5: ইস্যু তারিখ (Red, matching Date of Birth in BD NID)
        if (data.joiningDate.isNotBlank()) {
            canvas.drawText("ইস্যু তারিখ:", infoLeft, curY + 30f, labelPaint)
            canvas.drawText(
                data.joiningDate,
                valLeft,
                curY + 30f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 37f; typeface = Typeface.DEFAULT_BOLD }
            )
        }

        // Bottom Prominent Red ID NO Row
        val idBaseY = inner.bottom - 44f
        canvas.drawText("ID NO:", infoLeft, idBaseY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateInk; textSize = 46f; typeface = Typeface.DEFAULT_BOLD
        })
        canvas.drawText(
            data.displayIdCode,
            valLeft,
            idBaseY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = crimson
                textSize = 50f
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.05f
            }
        )

        canvas.restore()

        // Inner Hairline Frame Border + Outer Card Edge Border
        canvas.drawRect(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDark
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        })
        canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
    }

    private fun drawBackIdCard(
        canvas: Canvas,
        bounds: RectF,
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        signatureBitmap: Bitmap?
    ) {
        val radius = 36f
        val crimson = Color.parseColor("#C62828")
        val slateInk = Color.parseColor("#0F172A")
        val slateMuted = Color.parseColor("#475569")
        val frameDark = Color.parseColor("#334155")

        canvas.drawRoundRect(
            RectF(bounds.left + 4f, bounds.top + 8f, bounds.right + 4f, bounds.bottom + 12f),
            radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#180F172A") }
        )
        canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAFBF7") })

        val inset = 24f
        val inner = RectF(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        canvas.drawRect(inner, Paint().apply { color = Color.parseColor("#FCFCFA") })

        canvas.save()
        canvas.clipRect(inner)

        // Section 1: Notice + Address + Blood Group (matches classic BD NID back top block)
        val padX = 32f
        val textW = (inner.width() - padX * 2f).toInt().coerceAtLeast(600)
        var curY = inner.top + 18f

        val noticeText = "এই কার্ডটি ${data.orgName} (${data.appTitle})-এর সম্পত্তি। কার্ডটি ব্যবহারকারী ব্যতীত অন্য কোথাও পাওয়া গেলে নিকটস্থ অফিসে জমা দেয়ার জন্য অনুরোধ করা হলো।"
        val noticeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 29f }
        val noticeLayout = StaticLayout.Builder.obtain(noticeText, 0, noticeText.length, noticeTp, textW).setMaxLines(2).build()
        canvas.save()
        canvas.translate(inner.left + padX, curY)
        noticeLayout.draw(canvas)
        canvas.restore()
        curY += noticeLayout.height + 16f

        // Address
        val addressFull = "ঠিকানা: ${data.address.ifBlank { "কুমিল্লা, বাংলাদেশ" }}"
        val addrTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 33f; typeface = Typeface.DEFAULT_BOLD }
        val addrLayout = StaticLayout.Builder.obtain(addressFull, 0, addressFull.length, addrTp, textW).setMaxLines(2).build()
        canvas.save()
        canvas.translate(inner.left + padX, curY)
        addrLayout.draw(canvas)
        canvas.restore()
        curY += addrLayout.height + 16f

        // Blood Group + Email
        canvas.drawText("রক্তের গ্রুপ:", inner.left + padX, curY + 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateInk; textSize = 33f; typeface = Typeface.DEFAULT_BOLD
        })
        canvas.drawText(data.bloodGroup.ifBlank { "N/A" }, inner.left + padX + 188f, curY + 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson; textSize = 39f; typeface = Typeface.DEFAULT_BOLD
        })
        if (data.email.isNotBlank()) {
            canvas.drawText(data.email, inner.right - padX, curY + 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateMuted; textSize = 28f; textAlign = Paint.Align.RIGHT
            })
        }

        // Full-Width Divider 1
        val div1Y = (curY + 58f).coerceAtLeast(inner.top + 276f)
        canvas.drawLine(inner.left, div1Y, inner.right, div1Y, Paint().apply { color = frameDark; strokeWidth = 3.2f })

        // Section 2: Cardholder Auto Signature (Left) + Authority ADMIN Signature & Blue Org Seal (Right)
        val div2Y = inner.bottom - 208f
        val captionLineY = div2Y - 62f
        val sigAreaTop = div1Y + 14f
        val sigAreaBottom = captionLineY - 12f

        // Left: Cardholder Signature
        val holderRect = RectF(inner.left + 32f, sigAreaTop, inner.centerX() - 28f, sigAreaBottom - 36f)
        val effectiveSigBmp = signatureBitmap ?: IdCardArtworkRenderer.renderAutoNameSignatureBitmap(data.name, 640, 220)
        val sigScale = minOf(holderRect.width() / effectiveSigBmp.width, holderRect.height() / effectiveSigBmp.height)
        val sw = effectiveSigBmp.width * sigScale
        val sh = effectiveSigBmp.height * sigScale
        canvas.drawBitmap(
            effectiveSigBmp,
            null,
            RectF(holderRect.centerX() - sw / 2f, holderRect.centerY() - sh / 2f, holderRect.centerX() + sw / 2f, holderRect.centerY() + sh / 2f),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        if (signatureBitmap == null) effectiveSigBmp.recycle()

        canvas.drawText(
            "কার্ডধারীর স্বাক্ষর",
            holderRect.centerX(),
            sigAreaBottom - 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateMuted; textSize = 27f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        )

        // Right: ADMIN Calligraphic Signature + Blue Circular Organization Seal
        val authLeft = inner.centerX() + 20f
        val authRight = inner.right - 28f
        val sealSize = 210f
        val sealDst = RectF(authRight - sealSize, sigAreaTop + 10f, authRight, sigAreaTop + 10f + sealSize)

        val adminSignBmp = IdCardArtworkRenderer.renderAuthorityAdminSignatureBitmap(640, 220)
        val msArea = RectF(authLeft, sigAreaTop + 16f, authRight - sealSize + 18f, sigAreaBottom - 16f)
        val msScale = minOf(msArea.width() / adminSignBmp.width, msArea.height() / adminSignBmp.height)
        val msw = adminSignBmp.width * msScale
        val msh = adminSignBmp.height * msScale
        canvas.drawBitmap(
            adminSignBmp,
            null,
            RectF(msArea.centerX() - msw / 2f, msArea.centerY() - msh / 2f, msArea.centerX() + msw / 2f, msArea.centerY() + msh / 2f),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        adminSignBmp.recycle()

        val blueSealBmp = IdCardArtworkRenderer.renderBlueOrgSealBitmap(data.orgName, data.appTitle, 420)
        canvas.drawBitmap(blueSealBmp, null, sealDst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        blueSealBmp.recycle()

        // Thin divider above "প্রদানকারী কর্তৃপক্ষের স্বাক্ষর" & "প্রদানের তারিখ"
        canvas.drawLine(inner.left + 20f, captionLineY, inner.right - 20f, captionLineY, Paint().apply {
            color = slateMuted; strokeWidth = 2.2f
        })
        canvas.drawText(
            "প্রদানকারী কর্তৃপক্ষের স্বাক্ষর (ADMIN)",
            inner.left + padX,
            div2Y - 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 31f; typeface = Typeface.DEFAULT_BOLD }
        )
        if (data.joiningDate.isNotBlank()) {
            canvas.drawText(
                "প্রদানের তারিখ: ${data.joiningDate}",
                inner.right - padX,
                div2Y - 18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateInk; textSize = 30f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.RIGHT }
            )
        }

        // Full-Width Divider 2
        canvas.drawLine(inner.left, div2Y, inner.right, div2Y, Paint().apply { color = frameDark; strokeWidth = 3.2f })

        // Section 3: Full-Width 2D PDF417 Barcode (Exact match to Bangladesh NID Back)
        val barcodeArea = RectF(inner.left + 28f, div2Y + 18f, inner.right - 28f, inner.bottom - 18f)
        canvas.drawRect(RectF(inner.left, div2Y + 2f, inner.right, inner.bottom), Paint().apply { color = Color.WHITE })
        val pdf417Bmp = IdCardArtworkRenderer.renderPdf417BarcodeBitmap(data.qrPayload, 1380, 172)
        canvas.drawBitmap(pdf417Bmp, null, barcodeArea, Paint().apply { isAntiAlias = false; isFilterBitmap = false })
        pdf417Bmp.recycle()

        canvas.restore()

        // Hairline Inner Frame + Outer Card Edge Border
        canvas.drawRect(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDark
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        })
        canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
    }

    private fun drawRoundedRectBitmap(canvas: Canvas, bitmap: Bitmap, dst: RectF, cornerRadius: Float) {
        val w = dst.width().toInt().coerceAtLeast(2)
        val h = dst.height().toInt().coerceAtLeast(2)
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = android.graphics.Matrix().apply { setTranslate(dst.left, dst.top) }
        shader.setLocalMatrix(matrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawRoundRect(dst, cornerRadius, cornerRadius, paint)
    }

    private fun drawCircularBitmap(canvas: Canvas, bitmap: Bitmap, cx: Float, cy: Float, radius: Float) {
        val size = (radius * 2f).toInt().coerceAtLeast(2)
        val scaled = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = android.graphics.Matrix().apply {
            setTranslate(cx - radius, cy - radius)
        }
        shader.setLocalMatrix(matrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawCircle(cx, cy, radius, paint)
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
        val qr = generateQrBitmap(qrPayload, 320)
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
                val dst = Rect(width - 210, 560, width - 50, 720)
                val crisp = Paint().apply { isFilterBitmap = false }
                canvas.drawBitmap(qr, null, dst, crisp)
            }
            canvas.drawLine(52f, 700f, 220f, 700f, linePaint("#0F172A"))
            canvas.drawText("সংগঠন কর্তৃপক্ষ", 78f, 720f, bodyPaint("#64748B", 11f))
        }
    }
}
