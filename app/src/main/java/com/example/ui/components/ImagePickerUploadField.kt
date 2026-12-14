package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.tr
import com.example.data.media.ImageUploadService
import com.example.data.model.OrganizationConfig
import kotlinx.coroutines.launch

/**
 * Implements the full external image upload flow:
 * Select Image (Photo Picker) -> Preview -> Compress -> Upload to External CDN -> Receive HTTPS URL -> Save URL in Firestore -> Display Image.
 * Also permits pasting an existing HTTPS image URL directly.
 */
@Composable
fun ImagePickerUploadField(
    label: String,
    imageUrl: String,
    onImageUrlChange: (String) -> Unit,
    orgConfig: OrganizationConfig,
    modifier: Modifier = Modifier,
    onUploadSuccess: ((String) -> Unit)? = null,
    onPendingLocalSelectionChange: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uploader = remember { ImageUploadService() }

    var localPreviewUri by remember { mutableStateOf<Uri?>(null) }
    var compressedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val isCdnConfigured = orgConfig.imageUploadMode == "cloudinary_unsigned" ||
        orgConfig.imageUploadMode == "custom_webhook"

    val hasPendingLocalPhoto = compressedBytes != null && imageUrl.isBlank()
    LaunchedEffect(hasPendingLocalPhoto) {
        onPendingLocalSelectionChange?.invoke(hasPendingLocalPhoto)
    }

    val msgUploadSuccess = tr(
        "সফলভাবে আপলোড হয়েছে এবং HTTPS লিংক যুক্ত হয়েছে।",
        "Uploaded successfully and HTTPS link attached."
    )
    val msgUploadFailed = tr("আপলোড ব্যর্থ হয়েছে।", "Upload failed.")
    val msgProcessingFailed = tr("ছবি প্রক্রিয়াকরণ ব্যর্থ হয়েছে।", "Image processing failed.")
    val msgCdnUnconfiguredFormat = tr(
        "ছবি বাছাই হয়েছে (%d KB)। সরাসরি আপলোডের জন্য অ্যাডমিন > পদবী ও মিডিয়া সেটিংসে Cloudinary/HTTPS সার্ভার সেট করুন, অথবা নিচে ছবির HTTPS লিংক দিন।",
        "Selected (%d KB). Set up Cloudinary/HTTPS in Admin > Settings for direct upload, or paste an HTTPS link below."
    )
    val msgAutoUploadingFormat = tr(
        "ছবি সংকুচিত হয়েছে (%d KB) — স্বয়ংক্রিয়ভাবে আপলোড হচ্ছে...",
        "Compressed (%d KB) — uploading automatically..."
    )

    fun uploadBytes(bytes: ByteArray) {
        isUploading = true
        isError = false
        statusMessage = null
        scope.launch {
            val result = uploader.uploadCompressedImage(bytes, orgConfig)
            isUploading = false
            result.onSuccess { httpsUrl ->
                onImageUrlChange(httpsUrl)
                onUploadSuccess?.invoke(httpsUrl)
                localPreviewUri = null
                compressedBytes = null
                statusMessage = msgUploadSuccess
            }.onFailure { err ->
                isError = true
                statusMessage = err.localizedMessage ?: msgUploadFailed
            }
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localPreviewUri = uri
            statusMessage = null
            isError = false
            isCompressing = true
            scope.launch {
                val res = uploader.compressImage(context, uri)
                isCompressing = false
                res.onSuccess { bytes ->
                    compressedBytes = bytes
                    val kb = (bytes.size / 1024).coerceAtLeast(1)
                    if (isCdnConfigured) {
                        statusMessage = msgAutoUploadingFormat.format(kb)
                        uploadBytes(bytes)
                    } else {
                        statusMessage = msgCdnUnconfiguredFormat.format(kb)
                    }
                }.onFailure { err ->
                    isError = true
                    statusMessage = err.localizedMessage ?: msgProcessingFailed
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(8.dp))

            val previewModel: Any? = localPreviewUri ?: imageUrl.takeIf { it.isNotBlank() }
            if (previewModel != null) {
                AsyncImage(
                    model = previewModel,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedOutlinedButton(
                    text = tr("ছবি বাছাই", "Pick Photo"),
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    icon = Icons.Outlined.PhotoLibrary,
                    enabled = !isCompressing && !isUploading,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    testTag = "pick_image_button"
                )
                AnimatedOutlinedButton(
                    text = if (isUploading) tr("আপলোড হচ্ছে...", "Uploading...") else tr("CDN আপলোড", "CDN Upload"),
                    onClick = {
                        val bytes = compressedBytes ?: return@AnimatedOutlinedButton
                        uploadBytes(bytes)
                    },
                    icon = Icons.Outlined.CloudUpload,
                    enabled = compressedBytes != null && !isCompressing && !isUploading,
                    accentColor = MaterialTheme.colorScheme.primary,
                    filledTint = true,
                    modifier = Modifier.weight(1f),
                    testTag = "upload_image_button"
                )
            }

            if (isCompressing || isUploading) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCompressing) tr("ছবি সংকুচিত হচ্ছে...", "Compressing image...") else tr("এক্সটার্নাল সার্ভারে আপলোড হচ্ছে...", "Uploading to external server..."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            } else if (!isCdnConfigured && imageUrl.isBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr(
                        "টিপস: গ্যালারি থেকে সরাসরি ছবি পোস্ট করতে অ্যাডমিন > সেটিংস থেকে ফ্রি Cloudinary Preset যুক্ত করুন অথবা নিচে HTTPS লিংক বসান।",
                        "Tip: Configure a free Cloudinary preset in Admin > Settings for direct photo uploads, or paste an HTTPS link below."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = imageUrl,
                onValueChange = {
                    if (it.isBlank()) {
                        localPreviewUri = null
                        compressedBytes = null
                    }
                    onImageUrlChange(it)
                },
                label = { Text(tr("ছবির HTTPS লিংক (সরাসরি বা আপলোডকৃত)", "Image HTTPS Link (Direct or Uploaded)")) },
                singleLine = true,
                trailingIcon = if (imageUrl.isNotBlank() || localPreviewUri != null) {
                    {
                        IconButton(onClick = {
                            localPreviewUri = null
                            compressedBytes = null
                            statusMessage = null
                            isError = false
                            onImageUrlChange("")
                        }) {
                            Icon(Icons.Outlined.Close, contentDescription = tr("ছবি সরান", "Remove photo"))
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
