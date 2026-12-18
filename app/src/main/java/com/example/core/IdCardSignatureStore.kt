package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

data class DigitalIdCardData(
    val name: String,
    val roleOrPosition: String,
    val cardTypeLabel: String,
    val bloodGroup: String,
    val phone: String,
    val email: String = "",
    val dateOfBirth: String = "",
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

    val formattedDateOfBirth: String
        get() = formatDateOfBirthWithDayYear(dateOfBirth)

    val qrPayload: String
        get() = buildString {
            append("CUMILLA_SHEBA_ID_V2")
            append("|ID:").append(memberCode.trim().ifBlank { displayIdCode })
            append("|CODE:").append(displayIdCode)
            append("|NAME:").append(name.trim().ifBlank { "Member" })
            append("|ROLE:").append(roleOrPosition.trim().ifBlank { "Member" })
            if (formattedDateOfBirth.isNotBlank()) append("|DOB:").append(formattedDateOfBirth)
            if (email.isNotBlank()) append("|EMAIL:").append(email.trim())
            if (bloodGroup.isNotBlank()) append("|BG:").append(bloodGroup.trim())
            if (phone.isNotBlank()) append("|PHONE:").append(phone.trim())
            if (address.isNotBlank()) append("|ADDR:").append(address.trim().take(80))
            if (joiningDate.isNotBlank()) append("|JOIN:").append(joiningDate.trim())
            append("|STATUS:").append(statusLabel.trim().ifBlank { "Active" })
            append("|ORG:").append(orgName.trim())
        }

    val barcodePayload: String
        get() {
            val idPart = displayIdCode.filter { it.code in 33..126 }.ifBlank { "MS-MEMBER" }
            val phonePart = phone.filter { it.isDigit() }.takeLast(11)
            val datePart = joiningDate.filter { it.isDigit() }.take(8)
            return buildString {
                append(idPart)
                if (phonePart.isNotBlank()) append('-').append(phonePart)
                if (datePart.isNotBlank()) append('-').append(datePart)
            }.take(36).ifBlank { "MS-MEMBER" }
        }
}

fun formatDateOfBirthWithDayYear(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val patterns = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "d/M/yyyy", "d-M-yyyy", "dd MMM yyyy", "dd MMMM yyyy")
    val outFormat = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) return outFormat.format(parsed)
    }
    return trimmed
}

fun formatIssueDateIso(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val patterns = listOf("yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy", "d-M-yyyy", "d/M/yyyy", "dd MMM yyyy", "dd MMMM yyyy")
    val outFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) return outFormat.format(parsed)
    }
    return trimmed
}

fun parseIssueDateParts(raw: String): Triple<String, String, String>? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val patterns = listOf("yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy", "d-M-yyyy", "d/M/yyyy", "dd MMM yyyy", "dd MMMM yyyy")
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) {
            val day = SimpleDateFormat("dd", Locale.ENGLISH).format(parsed)
            val monthNum = SimpleDateFormat("MM", Locale.ENGLISH).format(parsed)
            val year = SimpleDateFormat("yyyy", Locale.ENGLISH).format(parsed)
            return Triple(day, monthNum, year)
        }
    }
    return null
}

fun parseDateOfBirthParts(raw: String): Triple<String, String, String>? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val patterns = listOf("dd-MM-yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "d/M/yyyy", "d-M-yyyy", "dd MMM yyyy", "dd MMMM yyyy")
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) {
            val day = SimpleDateFormat("dd", Locale.ENGLISH).format(parsed)
            val month = SimpleDateFormat("MMM", Locale.ENGLISH).format(parsed)
            val year = SimpleDateFormat("yyyy", Locale.ENGLISH).format(parsed)
            return Triple(day, month, year)
        }
    }
    return null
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
        val clean = address.trim()
        prefs.edit().apply {
            if (clean.isBlank()) remove("addr_${safeKey(memberCode)}") else putString("addr_${safeKey(memberCode)}", clean)
        }.apply()
    }

    fun loadDateOfBirthOverride(context: Context, memberCode: String): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString("dob_${safeKey(memberCode)}", "").orEmpty()
    }

    fun saveDateOfBirthOverride(context: Context, memberCode: String, dateOfBirth: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clean = dateOfBirth.trim()
        prefs.edit().apply {
            if (clean.isBlank()) remove("dob_${safeKey(memberCode)}") else putString("dob_${safeKey(memberCode)}", clean)
        }.apply()
    }

    fun loadIssueDateOverride(context: Context, memberCode: String): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString("issue_${safeKey(memberCode)}", "").orEmpty()
    }

    fun saveIssueDateOverride(context: Context, memberCode: String, issueDate: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clean = formatIssueDateIso(issueDate.trim())
        prefs.edit().apply {
            if (clean.isBlank()) remove("issue_${safeKey(memberCode)}") else putString("issue_${safeKey(memberCode)}", clean)
        }.apply()
    }

    fun clearIssueDateOverride(context: Context, memberCode: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("issue_${safeKey(memberCode)}").apply()
    }
}

object IdCardArtworkRenderer {

    /**
     * Produces a razor-sharp circular organization emblem for use as a subtle centered watermark
     * behind ID card details. Keys out pure-white backdrop cleanly without blurring so every letter
     * inside the emblem ("মানবতার সেবা • মানুষের পাশে, সবসময়") remains crisp and readable.
     */
    fun renderBlurredLogoWatermarkBitmap(
        source: Bitmap,
        sizePx: Int = 1080
    ): Bitmap {
        val scaled = Bitmap.createScaledBitmap(source, sizePx, sizePx, true)
        val pixels = IntArray(sizePx * sizePx)
        scaled.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        if (scaled !== source) scaled.recycle()

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val maxR = sizePx * 0.492f
        val maxRSq = maxR * maxR

        // Crisp circular clip + pure-white keying so emblem graphics & Bangla text remain 100% clear
        for (y in 0 until sizePx) {
            val dy = y - cy
            val rowOff = y * sizePx
            for (x in 0 until sizePx) {
                val dx = x - cx
                val idx = rowOff + x
                if (dx * dx + dy * dy > maxRSq) {
                    pixels[idx] = 0
                    continue
                }
                val c = pixels[idx]
                val a = (c ushr 24) and 0xFF
                if (a == 0) continue
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val minC = minOf(r, g, b)
                val maxC = maxOf(r, g, b)
                if (minC > 236 && (maxC - minC) < 18) {
                    val fade = ((252 - minC).coerceAtLeast(0) / 16f).coerceIn(0f, 1f)
                    val newA = (a * fade * 0.08f).toInt().coerceIn(0, 255)
                    pixels[idx] = (newA shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    fun drawAutoNameSignature(
        canvas: android.graphics.Canvas,
        holderName: String,
        bounds: android.graphics.RectF
    ) {
        val cleanName = holderName.trim().ifBlank { "Member" }
        val penColor = android.graphics.Color.parseColor("#0B1320")
        val effH = minOf(bounds.width() / 3.077f, bounds.height()).coerceAtLeast(1f)

        val sigPaint = android.graphics.Paint(
            android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG
        ).apply {
            color = penColor
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC)
            textSkewX = -0.22f
            letterSpacing = 0.015f
            textAlign = android.graphics.Paint.Align.CENTER
        }

        val maxW = bounds.width() * 0.84f
        var fontSize = effH * 0.30f
        val minFont = (effH * 0.12f).coerceAtLeast(8f)
        sigPaint.textSize = fontSize
        while (sigPaint.measureText(cleanName) > maxW && fontSize > minFont) {
            fontSize = (fontSize - effH * 0.015f).coerceAtLeast(minFont)
            sigPaint.textSize = fontSize
        }

        val baselineY = bounds.bottom - effH * 0.16f
        canvas.drawText(cleanName, bounds.centerX(), baselineY, sigPaint)
    }

    /**
     * Generates a compact, refined calligraphic signature from the cardholder's name.
     */
    fun renderAutoNameSignatureBitmap(
        holderName: String,
        widthPx: Int = 1600,
        heightPx: Int = 520
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawAutoNameSignature(canvas, holderName, android.graphics.RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()))
        return bmp
    }

    fun drawAuthorityAdminSignature(
        canvas: android.graphics.Canvas,
        bounds: android.graphics.RectF
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val inkColor = android.graphics.Color.parseColor("#0B1320")

        fun px(nx: Float) = bounds.left + nx * w
        fun py(ny: Float) = bounds.top + ny * h

        val mainStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
            strokeWidth = h * 0.044f
        }

        val scriptStroke = android.graphics.Paint(mainStroke).apply {
            strokeWidth = h * 0.036f
        }

        val underlineStroke = android.graphics.Paint(mainStroke).apply {
            strokeWidth = h * 0.030f
        }

        // 1. Slanted Capital 'A' (left sweep up-right to crisp apex, clean down-left stem)
        val capitalAPath = android.graphics.Path().apply {
            moveTo(px(0.185f), py(0.715f))
            cubicTo(
                px(0.230f), py(0.560f),
                px(0.305f), py(0.320f),
                px(0.358f), py(0.165f)
            )
            cubicTo(
                px(0.368f), py(0.138f),
                px(0.372f), py(0.165f),
                px(0.355f), py(0.265f)
            )
            cubicTo(
                px(0.335f), py(0.395f),
                px(0.312f), py(0.545f),
                px(0.295f), py(0.665f)
            )
        }
        canvas.drawPath(capitalAPath, mainStroke)

        // 2. Smooth sweeping 'A' crossbar entering from left and connecting into 'd'
        val crossbarPath = android.graphics.Path().apply {
            moveTo(px(0.135f), py(0.555f))
            cubicTo(
                px(0.205f), py(0.515f),
                px(0.315f), py(0.478f),
                px(0.405f), py(0.468f)
            )
        }
        canvas.drawPath(crossbarPath, scriptStroke)

        // 3. Connected cursive 'd' -> 'm' -> 'i' -> 'n'
        val dminPath = android.graphics.Path().apply {
            moveTo(px(0.435f), py(0.485f))
            cubicTo(
                px(0.392f), py(0.478f),
                px(0.374f), py(0.578f),
                px(0.406f), py(0.588f)
            )
            cubicTo(
                px(0.435f), py(0.594f),
                px(0.476f), py(0.385f),
                px(0.518f), py(0.188f)
            )
            cubicTo(
                px(0.524f), py(0.160f),
                px(0.512f), py(0.195f),
                px(0.495f), py(0.330f)
            )
            cubicTo(
                px(0.478f), py(0.455f),
                px(0.465f), py(0.562f),
                px(0.480f), py(0.568f)
            )
            cubicTo(
                px(0.496f), py(0.572f),
                px(0.506f), py(0.448f),
                px(0.524f), py(0.444f)
            )
            cubicTo(
                px(0.538f), py(0.440f),
                px(0.528f), py(0.556f),
                px(0.540f), py(0.554f)
            )
            cubicTo(
                px(0.554f), py(0.552f),
                px(0.562f), py(0.436f),
                px(0.582f), py(0.432f)
            )
            cubicTo(
                px(0.596f), py(0.430f),
                px(0.586f), py(0.542f),
                px(0.598f), py(0.540f)
            )
            cubicTo(
                px(0.612f), py(0.538f),
                px(0.622f), py(0.425f),
                px(0.630f), py(0.422f)
            )
            cubicTo(
                px(0.634f), py(0.422f),
                px(0.622f), py(0.528f),
                px(0.638f), py(0.528f)
            )
            cubicTo(
                px(0.654f), py(0.526f),
                px(0.664f), py(0.415f),
                px(0.684f), py(0.414f)
            )
            cubicTo(
                px(0.700f), py(0.412f),
                px(0.692f), py(0.514f),
                px(0.710f), py(0.512f)
            )
            cubicTo(
                px(0.730f), py(0.510f),
                px(0.752f), py(0.490f),
                px(0.785f), py(0.468f)
            )
        }
        canvas.drawPath(dminPath, scriptStroke)

        // 4. Crisp round ink dot above 'i'
        val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawCircle(px(0.648f), py(0.312f), h * 0.022f, dotPaint)

        // 5. Sleek diagonal upward-sweeping underline beneath Signature #2
        val underlinePath = android.graphics.Path().apply {
            moveTo(px(0.205f), py(0.845f))
            cubicTo(
                px(0.385f), py(0.720f),
                px(0.605f), py(0.605f),
                px(0.865f), py(0.495f)
            )
        }
        canvas.drawPath(underlinePath, underlineStroke)
    }

    /**
     * Generates the crisp handwritten cursive "Admin" authority signature matching Style #2.
     */
    fun renderAuthorityAdminSignatureBitmap(
        widthPx: Int = 1600,
        heightPx: Int = 520
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawAuthorityAdminSignature(canvas, android.graphics.RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()))
        return bmp
    }

    fun drawBlueOrgSeal(
        canvas: android.graphics.Canvas,
        orgName: String,
        appTitle: String = AppConstants.APP_TITLE,
        bounds: android.graphics.RectF
    ) {
        val sizePx = minOf(bounds.width(), bounds.height())
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val r = sizePx * 0.455f

        val sealBlue = android.graphics.Color.argb(245, 21, 59, 140) // #153B8C Deep Royal Stamp Blue
        val sealBlueSoft = android.graphics.Color.argb(225, 21, 59, 140)

        canvas.save()

        val outerRingPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = sizePx * 0.020f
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
        canvas.drawCircle(cx, cy, r * 0.56f, innerRingPaint)

        // Top curved organization name
        val cleanOrg = orgName.trim().ifBlank { AppConstants.ORGANIZATION_NAME }
        val topArcRadius = r * 0.705f
        val topArcRect = android.graphics.RectF(
            cx - topArcRadius,
            cy - topArcRadius,
            cx + topArcRadius,
            cy + topArcRadius
        )
        val topArcPath = android.graphics.Path().apply {
            addArc(topArcRect, 200f, 140f)
        }
        val topArcLen = (Math.PI * topArcRadius * (140.0 / 180.0)).toFloat()
        val arcTextPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = sealBlue
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            letterSpacing = 0.03f
        }
        var topSize = sizePx * 0.072f
        arcTextPaint.textSize = topSize
        while (arcTextPaint.measureText(cleanOrg) > topArcLen * 0.94f && topSize > sizePx * 0.036f) {
            topSize -= (sizePx * 0.002f).coerceAtLeast(0.5f)
            arcTextPaint.textSize = topSize
        }
        canvas.drawTextOnPath(cleanOrg, topArcPath, 0f, topSize * 0.28f, arcTextPaint)

        // Left & Right 9-o'clock / 3-o'clock stars on the outer ring band
        val starPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlue
            textSize = sizePx * 0.056f
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val starR = r * 0.715f
        canvas.drawText("★", cx - starR, cy + sizePx * 0.022f, starPaint)
        canvas.drawText("★", cx + starR, cy + sizePx * 0.022f, starPaint)

        // Bottom curved tagline/app title (counter-clockwise so letters read upright)
        val cleanApp = appTitle.trim().ifBlank { AppConstants.APP_TITLE }
        val bottomLabel = "স্থাপিত: ২০২৪ • $cleanApp"
        val bottomArcRadius = r * 0.72f
        val bottomArcRect = android.graphics.RectF(
            cx - bottomArcRadius,
            cy - bottomArcRadius,
            cx + bottomArcRadius,
            cy + bottomArcRadius
        )
        val bottomArcPath = android.graphics.Path().apply {
            addArc(bottomArcRect, 158f, -136f)
        }
        val bottomArcLen = (Math.PI * bottomArcRadius * (136.0 / 180.0)).toFloat()
        val bottomPaint = android.graphics.Paint(arcTextPaint)
        var botSize = sizePx * 0.056f
        bottomPaint.textSize = botSize
        while (bottomPaint.measureText(bottomLabel) > bottomArcLen * 0.92f && botSize > sizePx * 0.030f) {
            botSize -= (sizePx * 0.002f).coerceAtLeast(0.5f)
            bottomPaint.textSize = botSize
        }
        canvas.drawTextOnPath(bottomLabel, bottomArcPath, 0f, botSize * 0.28f, bottomPaint)

        // Center official seal badge
        val innerR = r * 0.51f
        val barPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = sealBlueSoft
            strokeWidth = sizePx * 0.007f
        }
        canvas.drawLine(cx - innerR * 0.88f, cy - sizePx * 0.058f, cx + innerR * 0.88f, cy - sizePx * 0.058f, barPaint)
        canvas.drawLine(cx - innerR * 0.88f, cy + sizePx * 0.068f, cx + innerR * 0.88f, cy + sizePx * 0.068f, barPaint)

        val officialBnPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = sealBlue
            textSize = sizePx * 0.064f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        canvas.drawText("অফিসিয়াল", cx, cy - sizePx * 0.088f, officialBnPaint)

        val approvedPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = sealBlue
            textSize = sizePx * 0.066f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.04f
        }
        canvas.drawText("APPROVED", cx, cy + sizePx * 0.030f, approvedPaint)

        val officialEnPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = sealBlueSoft
            textSize = sizePx * 0.046f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        canvas.drawText("OFFICIAL", cx, cy + sizePx * 0.128f, officialEnPaint)

        canvas.restore()
    }

    /**
     * Generates the official deep-blue circular rubber stamp seal ("অফিসিয়াল APPROVED OFFICIAL").
     */
    fun renderBlueOrgSealBitmap(
        orgName: String,
        appTitle: String = AppConstants.APP_TITLE,
        sizePx: Int = 960
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawBlueOrgSeal(canvas, orgName, appTitle, android.graphics.RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()))
        return bmp
    }

    fun drawLinearBarcode(
        canvas: android.graphics.Canvas,
        content: String,
        bounds: android.graphics.RectF
    ) {
        val whitePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            style = android.graphics.Paint.Style.FILL
            isAntiAlias = false
        }
        canvas.drawRect(bounds, whitePaint)

        val asciiSafe = content
            .filter { it.code in 33..126 }
            .trim()
            .take(40)
            .ifBlank { "MS-MEMBER" }

        val barPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            style = android.graphics.Paint.Style.FILL
            isAntiAlias = false
        }

        val writer = com.google.zxing.oned.Code128Writer()
        val hints = mapOf(com.google.zxing.EncodeHintType.MARGIN to 0)
        val matrix = runCatching {
            writer.encode(asciiSafe, com.google.zxing.BarcodeFormat.CODE_128, 0, 1, hints)
        }.getOrElse {
            writer.encode("MS-MEMBER", com.google.zxing.BarcodeFormat.CODE_128, 0, 1, hints)
        }

        var minX = matrix.width
        var maxX = -1
        for (x in 0 until matrix.width) {
            if (matrix[x, 0]) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
            }
        }
        if (maxX < minX) return

        val dataModules = (maxX - minX + 1)
        val quietModules = 12 // Exceeds ISO/IEC 15417 10X quiet zone requirement on both sides
        val totalModules = dataModules + quietModules * 2
        val rawModW = bounds.width() / totalModules.toFloat()
        // Use exact integer pixel module width on high-res bitmaps to eliminate bar-width aliasing
        val modW = if (bounds.width() >= totalModules * 2f) {
            kotlin.math.floor(rawModW.toDouble()).toFloat().coerceAtLeast(1f)
        } else {
            rawModW
        }
        val renderedWidth = totalModules * modW
        val startX = bounds.left + (bounds.width() - renderedWidth) / 2f + quietModules * modW

        var x = minX
        while (x <= maxX) {
            if (matrix[x, 0]) {
                val runStart = x
                while (x <= maxX && matrix[x, 0]) x++
                val left = startX + (runStart - minX) * modW
                val right = startX + (x - minX) * modW
                canvas.drawRect(left, bounds.top, right, bounds.bottom, barPaint)
            } else {
                x++
            }
        }
    }

    /**
     * Generates a genuine, scannable ZXing CODE_128 1D barcode bitmap with white background,
     * integer-aligned bar widths, and full 12X left/right quiet zones.
     */
    fun renderPdf417BarcodeBitmap(
        content: String,
        widthPx: Int = 2400,
        heightPx: Int = 165
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        drawLinearBarcode(canvas, content, android.graphics.RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()))
        return bmp
    }
}
