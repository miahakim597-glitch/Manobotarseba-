package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.example.data.model.OrganizationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class ProcessedPhotoResult(
    val primaryUrl: String,
    val localFileUrl: String,
    val jpegBytes: ByteArray,
    val uploadedToCdn: Boolean
)

class ImageUploadService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    /**
     * Decodes a gallery/camera Uri in ONE single ContentResolver read (never opening the URI multiple times)
     * with proper EXIF orientation and software scaling to [maxDim].
     */
    private fun decodeSinglePassBitmap(context: Context, uri: Uri, maxDim: Int = 1080): Bitmap? {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val decodedApi28 = runCatching {
                val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxDim && longest > 0) {
                        val scale = maxDim.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decodedApi28 != null) return decodedApi28
        }

        // Universal single-copy local cache-file fallback (handles one-shot streams, cloud URIs & API < 28)
        val tmpFile = File.createTempFile("pick_img_", ".tmp", context.cacheDir)
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { out ->
                    input.copyTo(out)
                }
                true
            } ?: false
            if (!copied || !tmpFile.exists() || tmpFile.length() <= 0L) return null

            val orientation = runCatching {
                ExifInterface(tmpFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tmpFile.absolutePath, boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var sampleSize = 1
            while (max(rawW / sampleSize, rawH / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(tmpFile.absolutePath, decodeOpts) ?: return null

            val rotDegrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val oriented = if (rotDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    .also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            scaleBitmapDown(oriented, maxDim)
        } finally {
            runCatching { tmpFile.delete() }
        }
    }

    private fun scaleBitmapDown(source: Bitmap, maxDim: Int): Bitmap {
        val longest = max(source.width, source.height).coerceAtLeast(1)
        if (longest <= maxDim) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        ).also { if (it !== source) source.recycle() }
    }

    private fun encodeCompactDataUriFromBitmap(
        baseBitmap: Bitmap,
        maxBase64Length: Int = 48_000
    ): Result<String> {
        return try {
            val dims = listOf(480, 384, 300, 240)
            val qualities = listOf(78, 66, 54, 42)
            var bestBytes: ByteArray? = null
            outer@ for (dim in dims) {
                val longest = max(baseBitmap.width, baseBitmap.height).coerceAtLeast(1)
                val scaled = if (longest > dim) {
                    val scale = dim.toFloat() / longest.toFloat()
                    Bitmap.createScaledBitmap(
                        baseBitmap,
                        (baseBitmap.width * scale).toInt().coerceAtLeast(1),
                        (baseBitmap.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    baseBitmap
                }
                try {
                    for (q in qualities) {
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                        val bytes = out.toByteArray()
                        bestBytes = bytes
                        val b64EstLen = ((bytes.size + 2) / 3) * 4 + 24
                        if (b64EstLen <= maxBase64Length) {
                            break@outer
                        }
                    }
                } finally {
                    if (scaled !== baseBitmap) scaled.recycle()
                }
            }
            val finalBytes = bestBytes
                ?: return Result.failure(IllegalArgumentException("ছবিটি সংকুচিত করা যায়নি।"))
            val b64 = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
            Result.success("data:image/jpeg;base64,$b64")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Compresses the selected image URI into a JPEG byte array (max dimension 1080px, quality 82%).
     */
    suspend fun compressImage(context: Context, uri: Uri, maxDim: Int = 1080, quality: Int = 82): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                val bmp = decodeSinglePassBitmap(context, uri, maxDim)
                    ?: return@withContext Result.failure(IllegalArgumentException("গ্যালারি থেকে ছবিটি পড়া সম্ভব হয়নি।"))
                try {
                    val out = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    Result.success(out.toByteArray())
                } finally {
                    bmp.recycle()
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Produces a compact Data URI (`data:image/jpeg;base64,...`) safely under 48 KB (~35 KB JPEG)
     * so it syncs reliably in Firestore without external hosting.
     */
    suspend fun encodeCompactDataUri(
        context: Context,
        uri: Uri,
        maxBase64Length: Int = 48_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bmp = decodeSinglePassBitmap(context, uri, 480)
                ?: return@withContext Result.failure(IllegalArgumentException("ছবিটি সংকুচিত করা যায়নি।"))
            try {
                encodeCompactDataUriFromBitmap(bmp, maxBase64Length)
            } finally {
                bmp.recycle()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Processes a picked image using a single URI decode pass:
     * 1) Saves an internal persistent local copy (`file://...`) so it never breaks on permission expiry.
     * 2) If Cloudinary / Custom HTTPS CDN is configured, uploads and returns the `https://` URL.
     * 3) Otherwise, derives a compact Data URI (`data:image/jpeg;base64,...`) in memory for immediate save & display.
     */
    suspend fun processAndUpload(
        context: Context,
        uri: Uri,
        config: OrganizationConfig
    ): Result<ProcessedPhotoResult> = withContext(Dispatchers.IO) {
        var baseBitmap: Bitmap? = null
        try {
            baseBitmap = decodeSinglePassBitmap(context, uri, maxDim = 1080)
                ?: return@withContext Result.failure(IllegalArgumentException("গ্যালারি থেকে নির্বাচিত ছবিটি পড়া সম্ভব হয়নি।"))

            val hdOut = ByteArrayOutputStream()
            baseBitmap.compress(Bitmap.CompressFormat.JPEG, 82, hdOut)
            val hdBytes = hdOut.toByteArray()
            val localUri = saveBytesToPersistentFile(context, hdBytes)

            val isCdnConfigured = config.imageUploadMode == "cloudinary_unsigned" ||
                config.imageUploadMode == "custom_webhook"

            if (isCdnConfigured) {
                val cdnRes = uploadCompressedImage(hdBytes, config)
                if (cdnRes.isSuccess) {
                    val httpsUrl = cdnRes.getOrThrow()
                    return@withContext Result.success(
                        ProcessedPhotoResult(
                            primaryUrl = httpsUrl,
                            localFileUrl = localUri,
                            jpegBytes = hdBytes,
                            uploadedToCdn = true
                        )
                    )
                }
            }

            val dataUri = encodeCompactDataUriFromBitmap(baseBitmap).getOrElse { localUri }
            Result.success(
                ProcessedPhotoResult(
                    primaryUrl = dataUri,
                    localFileUrl = localUri,
                    jpegBytes = hdBytes,
                    uploadedToCdn = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            baseBitmap?.recycle()
        }
    }

    /**
     * Uploads compressed JPEG bytes to the configured external CDN/image host.
     */
    suspend fun uploadCompressedImage(
        jpegBytes: ByteArray,
        config: OrganizationConfig,
        fileName: String = "manobotar_seba_${System.currentTimeMillis()}.jpg"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            when (config.imageUploadMode) {
                "cloudinary_unsigned" -> {
                    val cloudName = config.cloudinaryCloudName.trim()
                    val preset = config.cloudinaryUploadPreset.trim()
                    if (cloudName.isBlank() || preset.isBlank()) {
                        return@withContext Result.failure(
                            IllegalStateException("অ্যাডমিন সেটিংসে Cloudinary Cloud Name ও Unsigned Preset যুক্ত করুন।")
                        )
                    }
                    val url = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"
                    val body = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("upload_preset", preset)
                        .addFormDataPart(
                            "file",
                            fileName,
                            jpegBytes.toRequestBody("image/jpeg".toMediaType())
                        )
                        .build()
                    val request = Request.Builder().url(url).post(body).build()
                    client.newCall(request).execute().use { response ->
                        val text = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@withContext Result.failure(
                                IllegalStateException("ছবি আপলোড ব্যর্থ (${response.code}): ${text.take(150)}")
                            )
                        }
                        val json = JSONObject(text)
                        val secureUrl = json.optString("secure_url").ifBlank { json.optString("url") }
                        if (secureUrl.startsWith("https://")) {
                            Result.success(secureUrl)
                        } else {
                            Result.failure(IllegalStateException("সার্ভার থেকে বৈধ HTTPS ছবি লিংক পাওয়া যায়নি।"))
                        }
                    }
                }
                "custom_webhook" -> {
                    val endpoint = config.customUploadUrl.trim()
                    if (!endpoint.startsWith("https://")) {
                        return@withContext Result.failure(
                            IllegalStateException("বৈধ HTTPS আপলোড সার্ভার URL সেট করা নেই।")
                        )
                    }
                    val body = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart(
                            "file",
                            fileName,
                            jpegBytes.toRequestBody("image/jpeg".toMediaType())
                        )
                        .build()
                    val request = Request.Builder().url(endpoint).post(body).build()
                    client.newCall(request).execute().use { response ->
                        val text = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@withContext Result.failure(
                                IllegalStateException("ছবি আপলোড ব্যর্থ (${response.code})")
                            )
                        }
                        val json = JSONObject(text)
                        val dataObj = json.optJSONObject("data")
                        val imageUrl = json.optString("secure_url")
                            .ifBlank { json.optString("url") }
                            .ifBlank { dataObj?.optString("url").orEmpty() }
                        if (imageUrl.startsWith("https://")) {
                            Result.success(imageUrl)
                        } else {
                            Result.failure(IllegalStateException("সার্ভার থেকে বৈধ HTTPS ছবি URL পাওয়া যায়নি।"))
                        }
                    }
                }
                else -> {
                    Result.failure(
                        IllegalStateException("এক্সটার্নাল CDN সেট করা নেই — সরাসরি ফোন থেকেই ছবি সংযুক্ত করা হয়েছে।")
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val MEDIA_DIR = "uploaded_media"

        fun saveBytesToPersistentFile(context: Context, bytes: ByteArray): String {
            val dir = File(context.applicationContext.filesDir, MEDIA_DIR).apply { mkdirs() }
            val file = File(dir, "img_${System.currentTimeMillis()}_${bytes.size}.jpg")
            FileOutputStream(file).use { out -> out.write(bytes) }
            return Uri.fromFile(file).toString()
        }

        /**
         * Converts a `data:image/...;base64,...` URI into a persistent short `file://...` URI
         * so even older Firestore rules with strict length limits never block saving.
         */
        fun materializeDataUriToFileUrl(context: Context, urlOrDataUri: String): String {
            val trimmed = urlOrDataUri.trim()
            if (!trimmed.startsWith("data:image/")) return trimmed
            val decoded = decodeDataUriBytes(trimmed) ?: return ""
            return saveBytesToPersistentFile(context, decoded)
        }

        fun decodeDataUriBytes(dataUri: String): ByteArray? {
            if (!dataUri.startsWith("data:image/")) return null
            val comma = dataUri.indexOf(',')
            if (comma <= 0 || comma >= dataUri.length - 1) return null
            return runCatching {
                Base64.decode(dataUri.substring(comma + 1), Base64.DEFAULT)
            }.getOrNull()
        }
    }
}
