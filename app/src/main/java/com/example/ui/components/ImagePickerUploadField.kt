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
import androidx.compose.material.icons.outlined.CheckCircle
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
 * Full one-tap image picker & uploader:
 * Pick Photo -> Exif-correct & Compress -> Upload to CDN (if configured) OR attach compact Data URI / persistent file immediately.
 * Never stalls the user with an unconfigured CDN dead-end.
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
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val isCdnConfigured = orgConfig.imageUploadMode == "cloudinary_unsigned" ||
        orgConfig.imageUploadMode == "custom_webhook"

    val hasPendingLocalPhoto = isProcessing
    LaunchedEffect(hasPendingLocalPhoto) {
        onPendingLocalSelectionChange?.invoke(hasPendingLocalPhoto)
    }

    val msgCdnSuccess = tr(
        "সফলভাবে CDN-এ আপলোড হয়েছে ও লিংক সংযুক্ত হয়েছে।",
        "Uploaded to CDN and HTTPS link attached."
    )
    val msgLocalReadyFormat = tr(
        "ছবি সংযুক্ত হয়েছে (%d KB) — সংরক্ষণ করলেই প্রোফাইল/অ্যাপে যুক্ত হবে।",
        "Photo attached (%d KB) — tap Save to apply."
    )
    val msgProcessFailed = tr("ছবি প্রক্রিয়াকরণ ব্যর্থ হয়েছে।", "Failed to process image.")

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        localPreviewUri = uri
        statusMessage = null
        isError = false
        isProcessing = true
        scope.launch {
            val res = uploader.processAndUpload(context, uri, orgConfig)
            isProcessing = false
            res.onSuccess { processed ->
                compressedBytes = processed.jpegBytes
                onImageUrlChange(processed.primaryUrl)
                onUploadSuccess?.invoke(processed.primaryUrl)
                localPreviewUri = null
                val kb = (processed.jpegBytes.size / 1024).coerceAtLeast(1)
                statusMessage = if (processed.uploadedToCdn) {
                    msgCdnSuccess
                } else {
                    msgLocalReadyFormat.format(kb)
                }
            }.onFailure { err ->
                isError = true
                statusMessage = err.localizedMessage ?: msgProcessFailed
            }
        }
    }

    val galleryFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = ::handlePickedUri
    )

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = ::handlePickedUri
    )

    val isEmbeddedPhoto = imageUrl.startsWith("data:image/") || imageUrl.startsWith("file://")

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
                    text = if (previewModel == null) tr("গ্যালারি থেকে ছবি বাছাই", "Pick Photo")
                    else tr("ছবি পরিবর্তন করুন", "Change Photo"),
                    onClick = {
                        runCatching {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            runCatching { galleryFallbackPicker.launch("image/*") }
                        }
                    },
                    icon = Icons.Outlined.PhotoLibrary,
                    enabled = !isProcessing,
                    filledTint = true,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    testTag = "pick_image_button"
                )
                AnimatedOutlinedButton(
                    text = tr("ফাইল", "Files"),
                    onClick = {
                        runCatching { galleryFallbackPicker.launch("image/*") }
                    },
                    enabled = !isProcessing,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    testTag = "pick_image_files_button"
                )
            }
            if ((isCdnConfigured && compressedBytes != null && !imageUrl.startsWith("https://")) || previewModel != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCdnConfigured && compressedBytes != null && !imageUrl.startsWith("https://")) {
                        AnimatedOutlinedButton(
                            text = tr("CDN আপলোড", "CDN Upload"),
                            onClick = {
                                val bytes = compressedBytes ?: return@AnimatedOutlinedButton
                                isProcessing = true
                                isError = false
                                scope.launch {
                                    val res = uploader.uploadCompressedImage(bytes, orgConfig)
                                    isProcessing = false
                                    res.onSuccess { httpsUrl ->
                                        onImageUrlChange(httpsUrl)
                                        onUploadSuccess?.invoke(httpsUrl)
                                        statusMessage = msgCdnSuccess
                                    }.onFailure { err ->
                                        isError = true
                                        statusMessage = err.localizedMessage ?: msgProcessFailed
                                    }
                                }
                            },
                            icon = Icons.Outlined.CloudUpload,
                            enabled = !isProcessing,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                            testTag = "upload_image_button"
                        )
                    }
                    if (previewModel != null) {
                        AnimatedOutlinedButton(
                            text = tr("ছবি সরান", "Remove"),
                            onClick = {
                                localPreviewUri = null
                                compressedBytes = null
                                statusMessage = null
                                isError = false
                                onImageUrlChange("")
                            },
                            icon = Icons.Outlined.Close,
                            enabled = !isProcessing,
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                            testTag = "remove_image_button"
                        )
                    }
                }
            }

            if (isProcessing) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("ছবি সংকুচিত ও প্রস্তুত হচ্ছে...", "Compressing & preparing photo..."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isError) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (isEmbeddedPhoto) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("ডিভাইস থেকে ছবি সংযুক্ত আছে", "Photo attached from device"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = {
                        if (it.isBlank()) {
                            localPreviewUri = null
                            compressedBytes = null
                        }
                        onImageUrlChange(it)
                    },
                    label = { Text(tr("অথবা ছবির HTTPS লিংক দিন (ঐচ্ছিক)", "Or paste HTTPS image link (optional)")) },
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
}
