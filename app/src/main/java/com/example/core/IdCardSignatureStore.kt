package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

data class DigitalIdCardData(
    val name: String,
    val roleOrPosition: String,
    val cardTypeLabel: String,
    val bloodGroup: String,
    val phone: String,
    val email: String = "",
    val address: String = "",
    val memberCode: String,
    val photoUrl: String = "",
    val statusLabel: String,
    val joiningDate: String = "",
    val extraLine: String = "",
    val orgName: String = AppConstants.ORGANIZATION_NAME,
    val appTitle: String = AppConstants.APP_TITLE,
    val orgTagline: String = AppConstants.TAGLINE
) {
    val displayIdCode: String
        get() {
            val clean = memberCode.filter { it.isLetterOrDigit() }.take(8).uppercase()
            return if (clean.isBlank()) "MS-MEMBER" else "MS-$clean"
        }

    val qrPayload: String
        get() = buildString {
            append("CUMILLA_SHEBA_ID_V2")
            append("|ID:").append(memberCode.trim())
            append("|CODE:").append(displayIdCode)
            append("|NAME:").append(name.trim())
            append("|ROLE:").append(roleOrPosition.trim())
            if (bloodGroup.isNotBlank()) append("|BG:").append(bloodGroup.trim())
            if (phone.isNotBlank()) append("|PHONE:").append(phone.trim())
            if (address.isNotBlank()) append("|ADDR:").append(address.trim())
            if (joiningDate.isNotBlank()) append("|JOIN:").append(joiningDate.trim())
            append("|STATUS:").append(statusLabel.trim())
            append("|ORG:").append(orgName.trim())
        }
}

object IdCardSignatureStore {
    private const val PREFS_NAME = "id_card_local_overrides"
    private const val DIR_NAME = "id_signatures"

    private fun safeKey(memberCode: String): String {
        val cleaned = memberCode.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return cleaned.ifBlank { "default_member" }.take(80)
    }

    private fun signatureFile(context: Context, memberCode: String): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }
        return File(dir, "sig_${safeKey(memberCode)}.png")
    }

    fun loadSignature(context: Context, memberCode: String): Bitmap? {
        val file = signatureFile(context, memberCode)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun saveSignature(context: Context, memberCode: String, bitmap: Bitmap): Boolean {
        return runCatching {
            val file = signatureFile(context, memberCode)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }.getOrDefault(false)
    }

    fun clearSignature(context: Context, memberCode: String) {
        runCatching {
            val file = signatureFile(context, memberCode)
            if (file.exists()) file.delete()
        }
    }

    fun loadAddressOverride(context: Context, memberCode: String): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString("addr_${safeKey(memberCode)}", "").orEmpty()
    }

    fun saveAddressOverride(context: Context, memberCode: String, address: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("addr_${safeKey(memberCode)}", address.trim()).apply()
    }
}

object IdCardArtworkRenderer {

    /**
     * Generates an automatic fountain-pen calligraphic signature uniquely styled from the cardholder's original name.
     */
    fun renderAutoNameSignatureBitmap(
        holderName: String,
        widthPx: Int = 640,
        heightPx: Int = 220
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val cleanName = holderName.trim().ifBlank { "Member" }
        val penColor = android.graphics.Color.parseColor("#0D3B99")
        val penAccent = android.graphics.Color.parseColor("#CC1E40AF")

        val sigPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = penColor
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC)
            textSkewX = -0.34f
            letterSpacing = 0.03f
            textAlign = android.graphics.Paint.Align.CENTER
        }

        val maxW = widthPx * 0.80f
        var fontSize = heightPx * 0.36f
        sigPaint.textSize = fontSize
        while (sigPaint.measureText(cleanName) > maxW && fontSize > 22f) {
            fontSize -= 2f
            sigPaint.textSize = fontSize
        }

        val textWidth = sigPaint.measureText(cleanName).coerceAtLeast(widthPx * 0.28f)
        val baselineY = heightPx * 0.56f
        val cx = widthPx * 0.5f

        canvas.drawText(cleanName, cx, baselineY, sigPaint)

        // Deterministic handwritten pen flourish & underline tail based on holderName
        val seed = kotlin.math.abs(cleanName.hashCode())
        val waveLift = ((seed % 9) - 4) * (heightPx * 0.01f)
        val startX = (cx - textWidth * 0.52f).coerceAtLeast(widthPx * 0.08f)
        val endX = (cx + textWidth * 0.56f).coerceAtMost(widthPx * 0.92f)
        val baseLineUnder = baselineY + heightPx * 0.14f

        val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = penAccent
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = (heightPx * 0.022f).coerceAtLeast(3.2f)
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
        }

        val flourish = android.graphics.Path().apply {
            moveTo(startX, baseLineUnder + heightPx * 0.04f)
            cubicTo(
                startX + (endX - startX) * 0.30f,
                baseLineUnder - heightPx * 0.08f + waveLift,
                startX + (endX - startX) * 0.68f,
                baseLineUnder + heightPx * 0.09f - waveLift,
                endX,
                baseLineUnder - heightPx * 0.04f
            )
            // Return tail flick
            quadTo(
                endX + widthPx * 0.03f,
                baseLineUnder - heightPx * 0.10f,
                endX - widthPx * 0.12f,
                baseLineUnder + heightPx * 0.05f
            )
        }
        canvas.drawPath(flourish, strokePaint)

        // Pen tap accent
        canvas.drawCircle(
            endX + widthPx * 0.015f,
            baseLineUnder + heightPx * 0.03f,
            (heightPx * 0.016f).coerceAtLeast(2.2f),
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = penAccent }
        )

        return bmp
    }

    /**
     * Generates the executive calligraphic authority signature spelling "ADMIN" for the ID card official seal section.
     */
    fun renderAuthorityAdminSignatureBitmap(
        widthPx: Int = 640,
        heightPx: Int = 220
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val signerName = "ADMIN"
        val inkColor = android.graphics.Color.parseColor("#0F172A")
        val inkAccent = android.graphics.Color.parseColor("#1241A8")

        val sigPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC)
            textSkewX = -0.34f
            letterSpacing = 0.08f
            textSize = heightPx * 0.40f
            textAlign = android.graphics.Paint.Align.CENTER
        }

        val cx = widthPx * 0.46f
        val baselineY = heightPx * 0.54f
        canvas.drawText(signerName, cx, baselineY, sigPaint)

        val textW = sigPaint.measureText(signerName)
        val startX = (cx - textW * 0.58f).coerceAtLeast(widthPx * 0.08f)
        val endX = (cx + textW * 0.66f).coerceAtMost(widthPx * 0.90f)
        val underY = baselineY + heightPx * 0.14f

        val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = inkAccent
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = (heightPx * 0.026f).coerceAtLeast(3.5f)
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
        }

        val sweep = android.graphics.Path().apply {
            moveTo(startX, underY + heightPx * 0.05f)
            cubicTo(
                startX + (endX - startX) * 0.34f,
                underY - heightPx * 0.09f,
                startX + (endX - startX) * 0.66f,
                underY + heightPx * 0.07f,
                endX,
                underY - heightPx * 0.05f
            )
            quadTo(
                endX + widthPx * 0.04f,
                underY - heightPx * 0.14f,
                endX - widthPx * 0.16f,
                underY + heightPx * 0.08f
            )
        }
        canvas.drawPath(sweep, strokePaint)

        // Subtle double underline stroke
        canvas.drawLine(
            cx - textW * 0.34f,
            underY + heightPx * 0.12f,
            cx + textW * 0.30f,
            underY + heightPx * 0.07f,
            android.graphics.Paint(strokePaint).apply { strokeWidth = (heightPx * 0.016f).coerceAtLeast(2.2f) }
        )

        return bmp
    }

    /**
     * Generates an automatic blue official circular rubber-stamp seal dynamically incorporating the organization name.
     */
    fun renderBlueOrgSealBitmap(
        orgName: String,
        appTitle: String = AppConstants.APP_TITLE,
        sizePx: Int = 420
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx * 0.45f

        val sealBlue = android.graphics.Color.argb(232, 18, 65, 168) // Classic Royal Stamp Blue (#1241A8)
        val sealBlueSoft = android.graphics.Color.argb(185, 29, 78, 216)

        canvas.save()
        canvas.rotate(-10f, cx, cy)

        // Outer double concentric stamp rings
        val outerRingPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = sizePx * 0.022f
        }
        val midRingPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = sizePx * 0.008f
        }
        val innerRingPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlueSoft
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = sizePx * 0.012f
        }

        canvas.drawCircle(cx, cy, r * 0.94f, outerRingPaint)
        canvas.drawCircle(cx, cy, r * 0.86f, midRingPaint)
        canvas.drawCircle(cx, cy, r * 0.55f, innerRingPaint)

        // Top curved organization name
        val cleanOrg = orgName.trim().ifBlank { AppConstants.ORGANIZATION_NAME }
        val topLabel = "★ $cleanOrg ★"
        val topArcRadius = r * 0.70f
        val topArcRect = android.graphics.RectF(
            cx - topArcRadius,
            cy - topArcRadius,
            cx + topArcRadius,
            cy + topArcRadius
        )
        val topArcPath = android.graphics.Path().apply {
            addArc(topArcRect, 192f, 156f)
        }
        val topArcLen = (Math.PI * topArcRadius * (156.0 / 180.0)).toFloat()
        val arcTextPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            letterSpacing = 0.04f
        }
        var topSize = sizePx * 0.072f
        arcTextPaint.textSize = topSize
        while (arcTextPaint.measureText(topLabel) > topArcLen * 0.92f && topSize > sizePx * 0.036f) {
            topSize -= 1f
            arcTextPaint.textSize = topSize
        }
        canvas.drawTextOnPath(topLabel, topArcPath, 0f, topSize * 0.28f, arcTextPaint)

        // Bottom curved app & verification text (counter-clockwise so letters read upright)
        val cleanApp = appTitle.trim().ifBlank { AppConstants.APP_TITLE }
        val bottomLabel = "• $cleanApp • অফিসিয়াল সিল •"
        val bottomArcRadius = r * 0.72f
        val bottomArcRect = android.graphics.RectF(
            cx - bottomArcRadius,
            cy - bottomArcRadius,
            cx + bottomArcRadius,
            cy + bottomArcRadius
        )
        val bottomArcPath = android.graphics.Path().apply {
            addArc(bottomArcRect, 168f, -156f)
        }
        val bottomArcLen = (Math.PI * bottomArcRadius * (156.0 / 180.0)).toFloat()
        val bottomPaint = android.graphics.Paint(arcTextPaint)
        var botSize = sizePx * 0.062f
        bottomPaint.textSize = botSize
        while (bottomPaint.measureText(bottomLabel) > bottomArcLen * 0.92f && botSize > sizePx * 0.032f) {
            botSize -= 1f
            bottomPaint.textSize = botSize
        }
        canvas.drawTextOnPath(bottomLabel, bottomArcPath, 0f, botSize * 0.28f, bottomPaint)

        // Center official seal badge
        val innerR = r * 0.50f
        val barPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlueSoft
            strokeWidth = sizePx * 0.007f
        }
        canvas.drawLine(cx - innerR * 0.85f, cy - sizePx * 0.055f, cx + innerR * 0.85f, cy - sizePx * 0.055f, barPaint)
        canvas.drawLine(cx - innerR * 0.85f, cy + sizePx * 0.065f, cx + innerR * 0.85f, cy + sizePx * 0.065f, barPaint)

        val starPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            textSize = sizePx * 0.058f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        canvas.drawText("★ ★ ★", cx, cy - sizePx * 0.095f, starPaint)

        val verifiedBnPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            textSize = sizePx * 0.072f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        canvas.drawText("অনুমোদিত", cx, cy + sizePx * 0.028f, verifiedBnPaint)

        val verifiedEnPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlueSoft
            textSize = sizePx * 0.044f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        canvas.drawText("OFFICIAL SEAL", cx, cy + sizePx * 0.125f, verifiedEnPaint)

        canvas.restore()
        return bmp
    }

    /**
     * Generates an authentic wide 2D PDF417 barcode bitmap matching classic Bangladesh National ID back cards.
     */
    fun renderPdf417BarcodeBitmap(
        content: String,
        widthPx: Int = 1120,
        heightPx: Int = 180
    ): Bitmap {
        val safeContent = content.trim().ifBlank { "MS-CUMILLA-ID" }.take(300)
        val matrix = runCatching {
            val hints = mapOf(
                com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8",
                com.google.zxing.EncodeHintType.MARGIN to 0
            )
            com.google.zxing.MultiFormatWriter().encode(
                safeContent,
                com.google.zxing.BarcodeFormat.PDF_417,
                widthPx,
                heightPx,
                hints
            )
        }.getOrNull()

        if (matrix != null) {
            // Find tight bounding box of dark modules so barcode fills container cleanly edge-to-edge
            var minX = matrix.width
            var maxX = 0
            var minY = matrix.height
            var maxY = 0
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix[x, y]) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
            if (maxX > minX && maxY > minY) {
                val cropW = maxX - minX + 1
                val cropH = maxY - minY + 1
                val pixels = IntArray(cropW * cropH)
                val barInk = android.graphics.Color.parseColor("#111827")
                for (y in 0 until cropH) {
                    val rowOffset = y * cropW
                    for (x in 0 until cropW) {
                        pixels[rowOffset + x] = if (matrix[minX + x, minY + y]) barInk else android.graphics.Color.TRANSPARENT
                    }
                }
                return Bitmap.createBitmap(pixels, cropW, cropH, Bitmap.Config.ARGB_8888)
            }
        }

        // Deterministic PDF417-style fallback pattern if encoder rejects characters
        val fallback = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(fallback)
        val barPaint = android.graphics.Paint().apply { color = android.graphics.Color.parseColor("#111827") }
        val rows = 14
        val rowH = heightPx.toFloat() / rows
        val cols = 110
        val colW = widthPx.toFloat() / cols
        var state = safeContent.hashCode()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                state = state * 1664525 + 1013904223
                val isGuard = c < 3 || c >= cols - 3
                val drawBar = isGuard || ((state ushr 24) and 1 == 1)
                if (drawBar) {
                    canvas.drawRect(c * colW, r * rowH, (c + 1) * colW, (r + 1) * rowH, barPaint)
                }
            }
        }
        return fallback
    }
}
