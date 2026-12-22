package com.example.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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

data class IdCardExportResult(
    val savedToDownloads: Boolean,
    val fileNames: List<String>
)

object QrAndPdfGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 768): Bitmap? {
        val safeContent = content.trim().ifBlank { "MS-CUMILLA-ID" }
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, 0, 0, hints)
            val modulesW = matrix.width.coerceAtLeast(1)
            val modulesH = matrix.height.coerceAtLeast(1)
            val scale = (sizePx / maxOf(modulesW, modulesH)).coerceAtLeast(1)
            val outW = modulesW * scale
            val outH = modulesH * scale
            val pixels = IntArray(outW * outH)
            for (my in 0 until modulesH) {
                val baseY = my * scale
                for (mx in 0 until modulesW) {
                    val color = if (matrix[mx, my]) Color.BLACK else Color.WHITE
                    val baseX = mx * scale
                    for (sy in 0 until scale) {
                        val rowOffset = (baseY + sy) * outW + baseX
                        for (sx in 0 until scale) {
                            pixels[rowOffset + sx] = color
                        }
                    }
                }
            }
            Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, outW, 0, 0, outW, outH)
            }
        }.getOrNull()
    }

    private suspend fun loadRemotePhotoBitmap(context: Context, photoUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        val trimmed = photoUrl.trim()
        if (trimmed.isBlank()) return@withContext null
        runCatching {
            val raw: Bitmap? = when {
                trimmed.startsWith("data:image/") -> {
                    val bytes = com.example.data.media.ImageUploadService.decodeDataUriBytes(trimmed)
                    bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                }
                trimmed.startsWith("file://") -> {
                    val path = android.net.Uri.parse(trimmed).path
                    if (!path.isNullOrBlank()) BitmapFactory.decodeFile(path) else null
                }
                trimmed.startsWith("/") -> BitmapFactory.decodeFile(trimmed)
                trimmed.startsWith("content://") -> {
                    context.contentResolver.openInputStream(android.net.Uri.parse(trimmed))?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
                else -> {
                    val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                        instanceFollowRedirects = true
                    }
                    try {
                        conn.inputStream.use { input -> BitmapFactory.decodeStream(input) }
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            val decoded = raw ?: return@runCatching null
            val maxDim = 3072
            if (decoded.width > maxDim || decoded.height > maxDim) {
                val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun loadLogoBitmap(context: Context): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, R.drawable.org_logo, opts)
    }.getOrNull()

    private fun loadCenterWatermarkLogoBitmap(context: Context): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, R.drawable.id_card_center_logo, opts)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.org_logo, opts)
    }.getOrNull()

    suspend fun renderIdCardPairPreviewBitmaps(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ): Pair<Bitmap, Bitmap> = withContext(Dispatchers.IO) {
        val photoBitmap = loadRemotePhotoBitmap(context, data.photoUrl)
        val logoBitmap = loadLogoBitmap(context)
        val watermarkBitmap = loadCenterWatermarkLogoBitmap(context)
        val front = renderSingleIdCardBitmap(
            isFront = true,
            data = data,
            logoBitmap = logoBitmap,
            watermarkBitmap = watermarkBitmap,
            photoBitmap = photoBitmap,
            signatureBitmap = null,
            outWidthPx = 2022
        )
        val back = renderSingleIdCardBitmap(
            isFront = false,
            data = data,
            logoBitmap = logoBitmap,
            watermarkBitmap = watermarkBitmap,
            photoBitmap = null,
            signatureBitmap = signatureBitmap,
            outWidthPx = 2022
        )
        if (watermarkBitmap != null && watermarkBitmap !== logoBitmap) watermarkBitmap.recycle()
        front to back
    }

    suspend fun renderIdCardSheetPreviewBitmap(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ): Bitmap = withContext(Dispatchers.IO) {
        val photoBitmap = loadRemotePhotoBitmap(context, data.photoUrl)
        val logoBitmap = loadLogoBitmap(context)
        val watermarkBitmap = loadCenterWatermarkLogoBitmap(context)
        renderSingleIdCardBitmap(
            isFront = true,
            data = data,
            logoBitmap = logoBitmap,
            watermarkBitmap = watermarkBitmap,
            photoBitmap = photoBitmap,
            signatureBitmap = null,
            outWidthPx = 2022
        ).also {
            if (watermarkBitmap != null && watermarkBitmap !== logoBitmap) watermarkBitmap.recycle()
        }
    }

    /**
     * Exports separate Print-Ready True-4K (4096 x 2616 px, ~1253 DPI at exact 83 × 53 mm
     * physical metadata embedded in PNG pHYs chunk) Front and Back ID card PNGs to Downloads and opens share sheet.
     */
    suspend fun shareIdCardHdPng(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ): IdCardExportResult {
        val (files, savedAll) = withContext(Dispatchers.IO) {
            val photoBitmap = loadRemotePhotoBitmap(context, data.photoUrl)
            val logoBitmap = loadLogoBitmap(context)
            val watermarkBitmap = loadCenterWatermarkLogoBitmap(context)
            val targetW = 4096
            val frontBmp = renderSingleIdCardBitmap(
                isFront = true,
                data = data,
                logoBitmap = logoBitmap,
                watermarkBitmap = watermarkBitmap,
                photoBitmap = photoBitmap,
                signatureBitmap = null,
                outWidthPx = targetW
            )
            val backBmp = renderSingleIdCardBitmap(
                isFront = false,
                data = data,
                logoBitmap = logoBitmap,
                watermarkBitmap = watermarkBitmap,
                photoBitmap = null,
                signatureBitmap = signatureBitmap,
                outWidthPx = targetW
            )
            if (watermarkBitmap != null && watermarkBitmap !== logoBitmap) watermarkBitmap.recycle()
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val frontFile = File(dir, "id_card_${data.displayIdCode}_front_4k_83x53mm.png")
            val backFile = File(dir, "id_card_${data.displayIdCode}_back_4k_83x53mm.png")
            val printDpi = Math.round(targetW / (CARD_WIDTH_MM / 25.4)).toInt()
            saveBitmapAsPrintPngWithDpi(frontBmp, frontFile, dpi = printDpi)
            saveBitmapAsPrintPngWithDpi(backBmp, backFile, dpi = printDpi)
            frontBmp.recycle()
            backBmp.recycle()
            val savedFront = saveFileToDownloads(context, frontFile, "image/png")
            val savedBack = saveFileToDownloads(context, backFile, "image/png")
            listOf(frontFile, backFile) to (savedFront && savedBack)
        }

        val uris = ArrayList(files.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) })
        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/png"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_SUBJECT, "${data.name} — অফিশিয়াল আইডি কার্ড (4K 83×53 mm Print)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "সামনে ও পিছনের 4K প্রিন্ট PNG শেয়ার / সেভ করুন")
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(Intent.createChooser(fallbackIntent, "আইডি কার্ড PNG শেয়ার করুন")) }
        }
        return IdCardExportResult(savedToDownloads = savedAll, fileNames = files.map { it.name })
    }

    suspend fun shareSingleIdCardSidePng(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?,
        isFront: Boolean
    ): IdCardExportResult {
        val (file, saved) = withContext(Dispatchers.IO) {
            val photoBitmap = if (isFront) loadRemotePhotoBitmap(context, data.photoUrl) else null
            val logoBitmap = loadLogoBitmap(context)
            val watermarkBitmap = loadCenterWatermarkLogoBitmap(context)
            val targetW = 4096
            val cardBmp = renderSingleIdCardBitmap(
                isFront = isFront,
                data = data,
                logoBitmap = logoBitmap,
                watermarkBitmap = watermarkBitmap,
                photoBitmap = photoBitmap,
                signatureBitmap = if (isFront) null else signatureBitmap,
                outWidthPx = targetW
            )
            if (watermarkBitmap != null && watermarkBitmap !== logoBitmap) watermarkBitmap.recycle()
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val sideTag = if (isFront) "front" else "back"
            val outFile = File(dir, "id_card_${data.displayIdCode}_${sideTag}_4k_83x53mm.png")
            val printDpi = Math.round(targetW / (CARD_WIDTH_MM / 25.4)).toInt()
            saveBitmapAsPrintPngWithDpi(cardBmp, outFile, dpi = printDpi)
            cardBmp.recycle()
            val savedDownload = saveFileToDownloads(context, outFile, "image/png")
            outFile to savedDownload
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sideTitle = if (isFront) "সামনের দিক (Front 4K 83×53 mm)" else "পিছনের দিক (Back 4K 83×53 mm)"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${data.name} — $sideTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "$sideTitle শেয়ার / সেভ করুন")
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(viewIntent) }
        }
        return IdCardExportResult(savedToDownloads = saved, fileNames = listOf(file.name))
    }

    private const val CARD_WIDTH_MM = 83.0
    private const val CARD_HEIGHT_MM = 53.0
    private const val BD_NID_ASPECT_RATIO = (CARD_WIDTH_MM / CARD_HEIGHT_MM).toFloat()

    /**
     * Generates a single unified 1-page Print-Ready 4K Vector PDF containing BOTH Front Side (top)
     * and Back Side (bottom) stacked cleanly vertically at exact 1:1 physical print size (83 × 53 mm)
     * on standard A4 paper (100% / Actual Size print fits a 54 × 84 mm card holder).
     * Draws typography, borders, QR code, CODE_128 barcode, #2 Admin signature, and blue seal
     * directly onto the PDF Canvas as infinite-resolution vector paths & text, and saves to Downloads.
     */
    suspend fun generateIdCardPdf(
        context: Context,
        data: DigitalIdCardData,
        signatureBitmap: Bitmap?
    ): IdCardExportResult {
        val (file, saved) = withContext(Dispatchers.IO) {
            val photoBitmap = loadRemotePhotoBitmap(context, data.photoUrl)
            val logoBitmap = loadLogoBitmap(context)
            val watermarkBitmap = loadCenterWatermarkLogoBitmap(context)
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val outFile = File(dir, "id_card_${data.displayIdCode}_both_sides_83x53mm_4k.pdf")

            val doc = PdfDocument()
            // Standard A4 portrait page (595 x 842 pt) holding Front (top) + Back (bottom) vertically at 1:1 83×53 mm
            val pageW = 595
            val pageH = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val baseW = 1520f
            val baseH = baseW / BD_NID_ASPECT_RATIO
            val ptPerMm = 72f / 25.4f
            val cardW = (CARD_WIDTH_MM * ptPerMm).toFloat() // 235.28 pt = exact 83 mm
            val cardH = (CARD_HEIGHT_MM * ptPerMm).toFloat() // 150.24 pt = exact 53 mm
            val cardLeft = (pageW - cardW) / 2f
            val cardScale = cardW / baseW
            val cardBounds = RectF(0f, 0f, baseW, baseH)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = Color.parseColor("#0B1320")
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 11.5f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 9.5f
                typeface = Typeface.DEFAULT
                textAlign = Paint.Align.CENTER
            }
            val cutGuidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                style = Paint.Style.STROKE
                strokeWidth = 0.6f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }

            canvas.drawText("${data.orgName} — অফিশিয়াল আইডি কার্ড (83 × 53 mm)", pageW / 2f, 64f, titlePaint)
            canvas.drawText(
                "সঠিক মাপে প্রিন্ট করতে A4 পেপারে 100% / Actual Size সিলেক্ট করুন • 54×84 mm কার্ড হোল্ডারের উপযোগী",
                pageW / 2f,
                84f,
                footerPaint
            )

            // Front Side (Exact 83 × 53 mm)
            val frontTop = 160f
            canvas.drawText("সামনের দিক • FRONT SIDE (83 × 53 mm)", pageW / 2f, frontTop - 16f, sectionPaint)
            canvas.drawRect(cardLeft - 3f, frontTop - 3f, cardLeft + cardW + 3f, frontTop + cardH + 3f, cutGuidePaint)
            canvas.save()
            canvas.translate(cardLeft, frontTop)
            canvas.scale(cardScale, cardScale)
            drawFrontIdCard(
                canvas = canvas,
                bounds = cardBounds,
                data = data,
                logoBitmap = logoBitmap,
                watermarkBitmap = watermarkBitmap,
                photoBitmap = photoBitmap
            )
            canvas.restore()

            // Back Side (Exact 83 × 53 mm — Stacked Vertically, Separate & Clear)
            val backTop = 396f
            canvas.drawText("পিছনের দিক • BACK SIDE (83 × 53 mm)", pageW / 2f, backTop - 16f, sectionPaint)
            canvas.drawRect(cardLeft - 3f, backTop - 3f, cardLeft + cardW + 3f, backTop + cardH + 3f, cutGuidePaint)
            canvas.save()
            canvas.translate(cardLeft, backTop)
            canvas.scale(cardScale, cardScale)
            drawBackIdCard(
                canvas = canvas,
                bounds = cardBounds,
                data = data,
                logoBitmap = logoBitmap,
                watermarkBitmap = watermarkBitmap,
                signatureBitmap = signatureBitmap
            )
            canvas.restore()

            canvas.drawText(
                "${data.appTitle} • ${data.orgName} • ID: ${data.displayIdCode} • 4K Vector Print PDF (83 × 53 mm)",
                pageW / 2f,
                770f,
                footerPaint
            )

            doc.finishPage(page)
            FileOutputStream(outFile).use { out -> doc.writeTo(out) }
            doc.close()
            if (watermarkBitmap != null && watermarkBitmap !== logoBitmap) watermarkBitmap.recycle()

            val savedDownload = saveFileToDownloads(context, outFile, "application/pdf")
            outFile to savedDownload
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${data.name} — ২ সাইড আইডি কার্ড 4K PDF")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "২ সাইডের 4K আইডি কার্ড PDF শেয়ার / সেভ করুন")
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(viewIntent) }
        }
        return IdCardExportResult(savedToDownloads = saved, fileNames = listOf(file.name))
    }

    private fun saveFileToDownloads(context: Context, file: File, mimeType: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ManobotarSeba")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: return false
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    /**
     * Writes a PNG file with an embedded ISO `pHYs` chunk specifying exact pixels-per-meter
     * for [dpi] (default 600 DPI -> exact 83 × 53 mm print dimensions).
     */
    private fun saveBitmapAsPrintPngWithDpi(bitmap: Bitmap, outFile: File, dpi: Int) {
        val rawStream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, rawStream)
        val pngBytes = rawStream.toByteArray()
        // PNG signature is 8 bytes, IHDR chunk is 4(len) + 4(type) + 13(data) + 4(crc) = 25 bytes -> insert at byte 33
        if (pngBytes.size < 33) {
            FileOutputStream(outFile).use { it.write(pngBytes) }
            return
        }
        val ppm = Math.round(dpi / 0.0254).toInt() // 600 DPI -> 23622 px/m (300 DPI -> 11811 px/m)
        val physData = java.nio.ByteBuffer.allocate(9).apply {
            putInt(ppm)
            putInt(ppm)
            put(1.toByte()) // unit = meter
        }.array()
        val typeAndData = ByteArray(4 + physData.size)
        typeAndData[0] = 'p'.code.toByte()
        typeAndData[1] = 'H'.code.toByte()
        typeAndData[2] = 'Y'.code.toByte()
        typeAndData[3] = 's'.code.toByte()
        System.arraycopy(physData, 0, typeAndData, 4, physData.size)
        val crc = java.util.zip.CRC32().apply { update(typeAndData) }.value.toInt()
        val physChunk = java.nio.ByteBuffer.allocate(4 + typeAndData.size + 4).apply {
            putInt(physData.size)
            put(typeAndData)
            putInt(crc)
        }.array()

        FileOutputStream(outFile).use { out ->
            out.write(pngBytes, 0, 33)
            out.write(physChunk)
            out.write(pngBytes, 33, pngBytes.size - 33)
        }
    }

    private fun renderSingleIdCardBitmap(
        isFront: Boolean,
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        watermarkBitmap: Bitmap? = logoBitmap,
        photoBitmap: Bitmap?,
        signatureBitmap: Bitmap?,
        outWidthPx: Int = 4096
    ): Bitmap {
        // True 4K DCI Print-Ready output (4096 x 2616 px, ~1253 DPI at exact 83 × 53 mm)
        val outW = outWidthPx
        val outH = Math.round(outWidthPx / BD_NID_ASPECT_RATIO)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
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
                watermarkBitmap = watermarkBitmap,
                photoBitmap = photoBitmap
            )
        } else {
            drawBackIdCard(
                canvas = canvas,
                bounds = bounds,
                data = data,
                logoBitmap = logoBitmap,
                watermarkBitmap = watermarkBitmap,
                signatureBitmap = signatureBitmap
            )
        }
        return bmp
    }

    private fun drawFrontIdCard(
        canvas: Canvas,
        bounds: RectF,
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        watermarkBitmap: Bitmap? = logoBitmap,
        photoBitmap: Bitmap?
    ) {
        val outerRadius = 38f
        val innerRadius = 24f
        val emerald = Color.parseColor("#0A6E35")
        val emeraldDark = Color.parseColor("#0A6E35")
        val statusGreen = Color.parseColor("#1F8A4C")
        val crimson = Color.parseColor("#B91C1C")
        val slateInk = Color.parseColor("#0B1320")
        val slateMuted = Color.parseColor("#1E293B")
        val navyTitle = Color.parseColor("#1D3E6E")
        val frameNavy = Color.parseColor("#315377")
        val outerBorderColor = Color.parseColor("#B5C4D4")

        // Crisp laminated white CR80 card surface
        canvas.drawRoundRect(bounds, outerRadius, outerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        // Double rounded navy-slate inset frame matching reference card
        val inset = 24f
        val inner = RectF(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val innerPath = Path().apply { addRoundRect(inner, innerRadius, innerRadius, Path.Direction.CW) }
        canvas.drawRoundRect(inner, innerRadius, innerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        canvas.save()
        canvas.clipPath(innerPath)

        // Centered Circular Organization Watermark Behind Front Text Details
        val headerBottom = inner.top + 194f
        val textColLeft = inner.left + 32f + 266f + 32f
        val wmCx = (textColLeft + inner.right - 26f) * 0.50f
        val wmCy = headerBottom + (inner.bottom - headerBottom) * 0.50f
        val wmR = minOf(inner.width(), inner.height()) * 0.295f
        val wmSrc = watermarkBitmap ?: logoBitmap
        if (wmSrc != null) {
            val clearWm = IdCardArtworkRenderer.renderBlurredLogoWatermarkBitmap(wmSrc, 1280)
            val wmDst = RectF(wmCx - wmR, wmCy - wmR, wmCx + wmR, wmCy + wmR)
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply { alpha = 64 }
            canvas.drawBitmap(clearWm, null, wmDst, wmPaint)
            clearWm.recycle()
        }

        // Top Header: Circular Logo Left + 3 Centered Official Lines
        val headerH = 194f
        val logoCx = inner.left + 94f
        val logoCy = inner.top + 96f
        val logoR = 54f
        canvas.drawCircle(logoCx, logoCy, logoR + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outerBorderColor })
        canvas.drawCircle(logoCx, logoCy, logoR + 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        if (logoBitmap != null) {
            drawCircularBitmap(canvas, logoBitmap, logoCx, logoCy, logoR)
        }

        val headerCenterX = inner.left + 170f + (inner.width() - 196f) / 2f
        canvas.drawText(
            data.orgName,
            headerCenterX,
            inner.top + 66f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = navyTitle
                textSize = 55f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )
        canvas.drawText(
            "${data.appTitle} • সেবামূলক ও স্বেচ্ছাসেবী সংস্থা",
            headerCenterX,
            inner.top + 116f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = emerald
                textSize = 34f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )
        canvas.drawText(
            "OFFICIAL ID CARD / ${data.cardTypeLabel} পরিচয় পত্র",
            headerCenterX,
            inner.top + 164f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = crimson
                textSize = 33f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        // Full-Width Crisp Horizontal Rule Under Header
        val ruleY = inner.top + headerH
        canvas.drawLine(inner.left, ruleY, inner.right, ruleY, Paint().apply { color = frameNavy; strokeWidth = 4f })

        // Left Column: Portrait Photo + Crisp QR Code directly below
        val leftColX = inner.left + 32f
        val photoRect = RectF(leftColX, ruleY + 22f, leftColX + 266f, ruleY + 354f)
        canvas.drawRoundRect(photoRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        if (photoBitmap != null) {
            drawRoundedRectBitmap(canvas, photoBitmap, RectF(photoRect.left + 5f, photoRect.top + 5f, photoRect.right - 5f, photoRect.bottom - 5f), 8f)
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
        canvas.drawRoundRect(photoRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameNavy
            alpha = 205
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
        })

        val qrSize = 252f
        val qrLeft = photoRect.centerX() - qrSize / 2f
        val qrTop = (inner.bottom - 24f - qrSize).coerceAtLeast(photoRect.bottom + 20f)
        val qrBox = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
        drawVectorQrCode(canvas, data.qrPayload, qrBox)

        // Right Column: Enlarged 7 rows distributed evenly top-to-bottom so QR side space has zero blank void
        val infoLeft = photoRect.right + 32f
        val infoRight = inner.right - 26f
        val labelColW = 274f
        val valLeft = infoLeft + labelColW
        val valMaxW = (infoRight - valLeft).toInt().coerceAtLeast(360)

        var curY = ruleY + 22f
        val stepY = 98f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = slateMuted
            textSize = 42f
            typeface = Typeface.DEFAULT
        }

        // Row 1: নাম (Name)
        canvas.drawText("নাম:", infoLeft, curY + 42f, labelPaint)
        val nameTp = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { color = slateInk; textSize = 54f; typeface = Typeface.DEFAULT_BOLD }
        val nameLayout = StaticLayout.Builder.obtain(data.name, 0, data.name.length, nameTp, valMaxW).setMaxLines(1).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        canvas.save()
        canvas.translate(valLeft, curY - 4f)
        nameLayout.draw(canvas)
        canvas.restore()
        curY += stepY

        // Row 2: পদবি (Role / Designation)
        canvas.drawText("পদবি:", infoLeft, curY + 38f, labelPaint)
        val roleTp = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { color = emeraldDark; textSize = 46f; typeface = Typeface.DEFAULT_BOLD }
        val roleLayout = StaticLayout.Builder.obtain(data.roleOrPosition, 0, data.roleOrPosition.length, roleTp, valMaxW).setMaxLines(1).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        canvas.save()
        canvas.translate(valLeft, curY - 2f)
        roleLayout.draw(canvas)
        canvas.restore()
        curY += stepY

        // Row 3: অবস্থা (Status: Card Type • [সক্রিয়] green badge)
        val isActive = data.statusLabel.contains("সক্রিয়") || data.statusLabel.equals("Active", ignoreCase = true)
        canvas.drawText("অবস্থা:", infoLeft, curY + 38f, labelPaint)
        val typeText = "${data.cardTypeLabel} • "
        val typeP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { color = emeraldDark; textSize = 42f; typeface = Typeface.DEFAULT_BOLD }
        canvas.drawText(typeText, valLeft, curY + 38f, typeP)
        val pillX = valLeft + typeP.measureText(typeText) + 6f
        val pillTxtP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { color = Color.WHITE; textSize = 35f; typeface = Typeface.DEFAULT_BOLD }
        val pillW = pillTxtP.measureText(data.statusLabel) + 34f
        val pillRect = RectF(pillX, curY + 2f, pillX + pillW, curY + 50f)
        canvas.drawRoundRect(pillRect, 11f, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isActive) statusGreen else crimson })
        canvas.drawText(data.statusLabel, pillX + 17f, curY + 38f, pillTxtP)
        curY += stepY

        // Row 4: মোবাইল (Mobile)
        canvas.drawText("মোবাইল:", infoLeft, curY + 38f, labelPaint)
        canvas.drawText(
            data.phone.ifBlank { "—" },
            valLeft,
            curY + 38f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateInk
                textSize = 44f
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        curY += stepY

        // Row 5: জন্ম তারিখ (Birth Date - Day, Month & Year)
        val dobValue = data.formattedDateOfBirth.ifBlank { "—" }
        canvas.drawText("জন্ম তারিখ:", infoLeft, curY + 38f, labelPaint)
        canvas.drawText(
            dobValue,
            valLeft,
            curY + 38f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateInk
                textSize = 44f
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        curY += stepY

        // Row 6: ইস্যু তারিখ (Issue Date)
        val issueValue = data.joiningDate.trim().ifBlank { "—" }
        canvas.drawText("ইস্যু তারিখ:", infoLeft, curY + 38f, labelPaint)
        canvas.drawText(
            issueValue,
            valLeft,
            curY + 38f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateInk
                textSize = 44f
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        curY += stepY

        // Row 7: Prominent Red ID NO Row aligned beside bottom of QR code
        val idBaseY = (curY + 44f).coerceAtMost(inner.bottom - 26f)
        canvas.drawText("ID NO:", infoLeft, idBaseY, Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = slateInk; textSize = 50f; typeface = Typeface.DEFAULT_BOLD
        })
        canvas.drawText(
            data.displayIdCode,
            valLeft,
            idBaseY,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = crimson
                textSize = 54f
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.05f
            }
        )

        canvas.restore()

        // Double Rounded Navy-Slate Inner Frame + Outer Card Edge Border
        canvas.drawRoundRect(inner, innerRadius, innerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameNavy
            style = Paint.Style.STROKE
            strokeWidth = 3.8f
        })
        canvas.drawRoundRect(bounds, outerRadius, outerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 3.0f
        })
    }

    private fun drawBackIdCard(
        canvas: Canvas,
        bounds: RectF,
        data: DigitalIdCardData,
        logoBitmap: Bitmap?,
        watermarkBitmap: Bitmap? = logoBitmap,
        signatureBitmap: Bitmap?
    ) {
        val outerRadius = 38f
        val innerRadius = 24f
        val crimson = Color.parseColor("#B91C1C")
        val slateInk = Color.parseColor("#0B1320")
        val slateMuted = Color.parseColor("#1E293B")
        val frameNavy = Color.parseColor("#315377")
        val outerBorderColor = Color.parseColor("#B5C4D4")

        canvas.drawRoundRect(bounds, outerRadius, outerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        val inset = 24f
        val inner = RectF(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val innerPath = Path().apply { addRoundRect(inner, innerRadius, innerRadius, Path.Direction.CW) }
        canvas.drawRoundRect(inner, innerRadius, innerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        canvas.save()
        canvas.clipPath(innerPath)

        // Centered Circular Emblem Watermark Behind Back Center Authority Signature Area
        val wmCx = inner.centerX()
        val wmCy = inner.top + inner.height() * 0.51f
        val wmR = minOf(inner.width(), inner.height()) * 0.285f
        val wmSrc = watermarkBitmap ?: logoBitmap
        if (wmSrc != null) {
            val clearWm = IdCardArtworkRenderer.renderBlurredLogoWatermarkBitmap(wmSrc, 1280)
            val wmDst = RectF(wmCx - wmR, wmCy - wmR, wmCx + wmR, wmCy + wmR)
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply { alpha = 64 }
            canvas.drawBitmap(clearWm, null, wmDst, wmPaint)
            clearWm.recycle()
        }

        // Section 1: Notice + Address (Left) + Email (Right) + Blood Group
        val padX = 34f
        val textW = (inner.width() - padX * 2f).toInt().coerceAtLeast(600)
        var curY = inner.top + 24f

        val noticeText = "এই কার্ডটি ${data.orgName} (${data.appTitle})-এর সম্পত্তি। কার্ডটি ব্যবহারকারী ব্যতীত অন্য কোথাও পাওয়া গেলে নিকটস্থ অফিসে জমা দেয়ার জন্য অনুরোধ করা হলো।"
        val noticeTp = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = slateInk
            textSize = 31f
            typeface = Typeface.DEFAULT_BOLD
        }
        val noticeLayout = StaticLayout.Builder.obtain(noticeText, 0, noticeText.length, noticeTp, textW).setMaxLines(2).build()
        canvas.save()
        canvas.translate(inner.left + padX, curY)
        noticeLayout.draw(canvas)
        canvas.restore()
        curY += noticeLayout.height + 28f

        // Address (Left 62%) + Email (Right 38%)
        val addrColW = (textW * 0.62f).toInt().coerceAtLeast(420)
        val addressFull = "ঠিকানা: ${data.address.ifBlank { "কুমিল্লা, বাংলাদেশ" }}"
        val addrTp = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = slateInk
            textSize = 33f
            typeface = Typeface.DEFAULT_BOLD
        }
        val addrLayout = StaticLayout.Builder.obtain(addressFull, 0, addressFull.length, addrTp, addrColW).setMaxLines(2).build()
        canvas.save()
        canvas.translate(inner.left + padX, curY)
        addrLayout.draw(canvas)
        canvas.restore()

        if (data.email.isNotBlank()) {
            canvas.drawText(
                data.email,
                inner.right - padX,
                curY + 32f,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                    color = slateInk
                    textSize = 30f
                    typeface = Typeface.DEFAULT
                    textAlign = Paint.Align.RIGHT
                }
            )
        }
        curY += addrLayout.height + 24f

        // Blood Group
        canvas.drawText("রক্তের গ্রুপ:", inner.left + padX, curY + 30f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = slateInk; textSize = 33f; typeface = Typeface.DEFAULT_BOLD
        })
        canvas.drawText(data.bloodGroup.ifBlank { "N/A" }, inner.left + padX + 188f, curY + 30f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = crimson; textSize = 38f; typeface = Typeface.DEFAULT_BOLD
        })

        // Section 2: Clean 3-Column Holder Signature | Authority ADMIN Signature | Blue Org Seal + Issue Date Row
        val barcodeTop = inner.bottom - 178f
        val issueDateY = barcodeTop - 16f
        val sigAreaTop = (curY + 52f).coerceAtLeast(inner.top + 286f)
        val sigLineY = issueDateY - 82f

        val colWidth = (inner.width() - padX * 2f) / 3f
        val col1Cx = inner.left + padX + colWidth * 0.48f
        val col2Cx = inner.left + padX + colWidth * 1.50f
        val col3Right = inner.right - padX

        // Col 1: Holder Name Signature (pure vector auto-signature or high-res hand-drawn signature) + Underline + Label
        val sigBoxH = 104f
        val holderRect = RectF(col1Cx - colWidth * 0.36f, sigLineY - 10f - sigBoxH, col1Cx + colWidth * 0.36f, sigLineY - 10f)
        if (signatureBitmap != null) {
            val sigScale = minOf(holderRect.width() / signatureBitmap.width, holderRect.height() / signatureBitmap.height)
            val sw = signatureBitmap.width * sigScale
            val sh = signatureBitmap.height * sigScale
            canvas.drawBitmap(
                signatureBitmap,
                null,
                RectF(holderRect.centerX() - sw / 2f, holderRect.bottom - sh, holderRect.centerX() + sw / 2f, holderRect.bottom),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            )
        } else {
            IdCardArtworkRenderer.drawAutoNameSignature(canvas, data.name, holderRect)
        }

        canvas.drawLine(col1Cx - colWidth * 0.36f, sigLineY, col1Cx + colWidth * 0.36f, sigLineY, Paint().apply {
            color = slateMuted; strokeWidth = 2.5f
        })
        canvas.drawText(
            "কার্ডধারীর স্বাক্ষর",
            col1Cx,
            sigLineY + 32f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateInk; textSize = 28f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
            }
        )

        // Col 2: Authority Handwritten Signature #2 ('Admin') drawn as pure vector strokes
        val authRect = RectF(col2Cx - colWidth * 0.38f, sigLineY - 10f - sigBoxH, col2Cx + colWidth * 0.38f, sigLineY - 10f)
        val sigAspect = 1600f / 520f
        val authFitW = minOf(authRect.width(), authRect.height() * sigAspect)
        val authFitH = authFitW / sigAspect
        val authDrawRect = RectF(
            authRect.centerX() - authFitW / 2f,
            authRect.bottom - authFitH,
            authRect.centerX() + authFitW / 2f,
            authRect.bottom
        )
        IdCardArtworkRenderer.drawAuthorityAdminSignature(canvas, authDrawRect)

        canvas.drawLine(col2Cx - colWidth * 0.40f, sigLineY, col2Cx + colWidth * 0.40f, sigLineY, Paint().apply {
            color = slateMuted; strokeWidth = 2.5f
        })
        canvas.drawText(
            "প্রদানকারী কর্তৃপক্ষের স্বাক্ষর",
            col2Cx,
            sigLineY + 30f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateInk; textSize = 27f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
            }
        )
        canvas.drawText(
            "(ADMIN)",
            col2Cx,
            sigLineY + 60f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateInk; textSize = 27f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
            }
        )

        // Col 3: Upright Blue Circular Organization Seal drawn as pure vector rings & arcs
        val sealSize = 236f
        val sealCx = col3Right - sealSize * 0.56f
        val sealTop = sigAreaTop - 8f
        val sealDst = RectF(sealCx - sealSize / 2f, sealTop, sealCx + sealSize / 2f, sealTop + sealSize)
        IdCardArtworkRenderer.drawBlueOrgSeal(canvas, data.orgName, data.appTitle, sealDst)

        // Separate Right-Aligned Issue Date Row above Barcode
        if (data.joiningDate.isNotBlank()) {
            canvas.drawText(
                "প্রদানের তারিখ: ${data.joiningDate}",
                col3Right,
                issueDateY,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                    color = slateInk; textSize = 28f; typeface = Typeface.DEFAULT; textAlign = Paint.Align.RIGHT
                }
            )
        }

        // Section 3: Full-Width Crisp 1D Vertical Barcode (CODE_128) drawn as pure vector rectangles + Centered Micro Footer
        val barcodeArea = RectF(inner.left + padX, barcodeTop, inner.right - padX, inner.bottom - 54f)
        canvas.drawRect(barcodeArea, Paint().apply { color = Color.WHITE })
        IdCardArtworkRenderer.drawLinearBarcode(canvas, data.barcodePayload, barcodeArea)

        canvas.drawText(
            "${data.appTitle} • ${data.orgName} • মানবতার সেবায় নিয়োজিত • স্বেচ্ছাসেবী সংগঠন",
            inner.centerX(),
            inner.bottom - 18f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = slateMuted
                textSize = 25f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
        )

        canvas.restore()

        // Double Rounded Navy-Slate Inner Frame + Outer Card Edge Border
        canvas.drawRoundRect(inner, innerRadius, innerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameNavy
            style = Paint.Style.STROKE
            strokeWidth = 3.8f
        })
        canvas.drawRoundRect(bounds, outerRadius, outerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 3.0f
        })
    }

    private fun drawVectorQrCode(canvas: Canvas, content: String, bounds: RectF) {
        canvas.drawRect(bounds, Paint().apply { color = Color.WHITE; style = Paint.Style.FILL })
        val safeContent = content.trim().ifBlank { "MS-CUMILLA-ID" }
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = runCatching {
            QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, 0, 0, hints)
        }.getOrElse {
            runCatching {
                QRCodeWriter().encode("MS-CUMILLA-ID", BarcodeFormat.QR_CODE, 0, 0, hints)
            }.getOrNull() ?: return
        }
        val w = matrix.width.coerceAtLeast(1)
        val h = matrix.height.coerceAtLeast(1)
        val cellW = bounds.width() / w
        val cellH = bounds.height() / h
        val bleedY = cellH * 0.015f
        val inkPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        for (y in 0 until h) {
            val top = bounds.top + y * cellH
            val bottom = bounds.top + (y + 1) * cellH + if (y < h - 1) bleedY else 0f
            var x = 0
            while (x < w) {
                if (matrix[x, y]) {
                    val startX = x
                    while (x < w && matrix[x, y]) x++
                    val left = bounds.left + startX * cellW
                    val right = bounds.left + x * cellW
                    canvas.drawRect(left, top, right, bottom, inkPaint)
                } else {
                    x++
                }
            }
        }
    }

    private fun drawRoundedRectBitmap(canvas: Canvas, bitmap: Bitmap, dst: RectF, cornerRadius: Float) {
        val srcW = bitmap.width.toFloat().coerceAtLeast(1f)
        val srcH = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = maxOf(dst.width() / srcW, dst.height() / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val dx = dst.centerX() - drawW / 2f
        val dy = dst.centerY() - drawH / 2f
        val drawRect = RectF(dx, dy, dx + drawW, dy + drawH)
        val clipPath = Path().apply { addRoundRect(dst, cornerRadius, cornerRadius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(bitmap, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG))
        canvas.restore()
    }

    private fun drawCircularBitmap(canvas: Canvas, bitmap: Bitmap, cx: Float, cy: Float, radius: Float) {
        val srcW = bitmap.width.toFloat().coerceAtLeast(1f)
        val srcH = bitmap.height.toFloat().coerceAtLeast(1f)
        val targetSize = radius * 2f
        val scale = maxOf(targetSize / srcW, targetSize / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val dx = cx - drawW / 2f
        val dy = cy - drawH / 2f
        val drawRect = RectF(dx, dy, dx + drawW, dy + drawH)
        val clipPath = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(bitmap, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG))
        canvas.restore()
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
        runCatching {
            context.startActivity(Intent.createChooser(intent, "রক্তের অনুরোধ শেয়ার করুন"))
        }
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
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        }.onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(viewIntent) }
        }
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
