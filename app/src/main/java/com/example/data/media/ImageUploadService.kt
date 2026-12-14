package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import java.util.concurrent.TimeUnit
import kotlin.math.max

class ImageUploadService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    /**
     * Compresses the selected image URI into a JPEG byte array (max dimension 1080px, quality 80%)
     * so it can be previewed and uploaded cleanly without excessive payload sizes.
     */
    suspend fun compressImage(context: Context, uri: Uri, maxDim: Int = 1080, quality: Int = 80): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val rawW = boundsOpts.outWidth
                val rawH = boundsOpts.outHeight
                if (rawW <= 0 || rawH <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("ছবিটি পড়া সম্ভব হয়নি।"))
                }
                var sampleSize = 1
                while (max(rawW / sampleSize, rawH / sampleSize) > maxDim * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalArgumentException("ছবিটি ডিকোড করা যায়নি।"))

                val scale = minOf(1f, maxDim.toFloat() / max(decoded.width, decoded.height).toFloat())
                val finalBitmap = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== decoded) decoded.recycle() }
                } else {
                    decoded
                }

                val out = ByteArrayOutputStream()
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                finalBitmap.recycle()
                Result.success(out.toByteArray())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Uploads compressed JPEG bytes to the configured external CDN/image host (NO Firebase Storage,
     * and NO secret API keys in the APK). Supports:
     * 1) Cloudinary Unsigned Upload Preset (cloudName + uploadPreset)
     * 2) Custom HTTPS Upload Endpoint / Server Proxy (customUploadUrl returning JSON url/secure_url)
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
                        IllegalStateException("এক্সটার্নাল ইমেজ হোস্টিং কনফিগার করা নেই। সুপার অ্যাডমিন সেটিংস থেকে সেটআপ করুন অথবা সরাসরি HTTPS ছবির লিংক দিন।")
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
