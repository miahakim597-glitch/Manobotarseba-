package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.core.AppConstants
import com.example.core.tr
import com.example.data.model.EmergencyHelpline
import com.example.data.model.HumanitarianActivity
import com.example.data.model.NoticeItem
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceCategory
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.data.model.VolunteerLog
import com.example.ui.components.ImagePickerUploadField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberFormDialog(
    initial: OrgMember?,
    positions: List<String>,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var photoURL by remember { mutableStateOf(initial?.photoURL.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup.orEmpty().ifBlank { "O+" }) }
    var bgExp by remember { mutableStateOf(false) }
    var position by remember { mutableStateOf(initial?.position.orEmpty().ifBlank { positions.firstOrNull() ?: "কার্যকরী সদস্য" }) }
    var posExp by remember { mutableStateOf(false) }
    var joiningDate by remember { mutableStateOf(initial?.joiningDate.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var status by remember { mutableStateOf(initial?.status ?: AppConstants.STATUS_ACTIVE) }
    var hasPendingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "নতুন সদস্য যুক্ত করুন" else "সদস্যের তথ্য সম্পাদনা") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it; validationError = null }, label = { Text("নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it; validationError = null }, label = { Text("ফোন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("ইমেইল") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = bgExp, onExpandedChange = { bgExp = !bgExp }) {
                    OutlinedTextField(
                        value = bloodGroup, onValueChange = {}, readOnly = true, label = { Text("রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bgExp) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = bgExp, onDismissRequest = { bgExp = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; bgExp = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = posExp, onExpandedChange = { posExp = !posExp }) {
                    OutlinedTextField(
                        value = position, onValueChange = {}, readOnly = true, label = { Text("পদবী *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(posExp) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = posExp, onDismissRequest = { posExp = false }) {
                        positions.forEach { p ->
                            DropdownMenuItem(text = { Text(p) }, onClick = { position = p; posExp = false })
                        }
                    }
                }
                val todayIso = remember {
                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(java.util.Date())
                }
                OutlinedTextField(
                    value = joiningDate,
                    onValueChange = { joiningDate = it },
                    label = { Text("যোগদানের / ইস্যু তারিখ (yyyy-MM-dd)") },
                    trailingIcon = {
                        IconButton(onClick = { joiningDate = todayIso }) {
                            Icon(Icons.Outlined.Today, contentDescription = "আজকের তারিখ")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = status == "active", onClick = { status = "active" }, label = { Text("সক্রিয়") })
                    FilterChip(selected = status == "inactive", onClick = { status = "inactive" }, label = { Text("নিষ্ক্রিয়") })
                }
                ImagePickerUploadField(
                    label = "সদস্যের ছবি",
                    imageUrl = photoURL,
                    onImageUrlChange = { photoURL = it; validationError = null },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { hasPendingPhoto = it }
                )
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    name.isBlank() || phone.isBlank() -> validationError = "সদস্যের নাম এবং ফোন নম্বর অবশ্যই লিখুন।"
                    hasPendingPhoto -> validationError = "ছবি প্রক্রিয়াকরণ শেষ হওয়া পর্যন্ত অপেক্ষা করুন।"
                    else -> onSave(initial?.id, name.trim(), photoURL.trim(), phone.trim(), email.trim(), bloodGroup, position, joiningDate.trim(), address.trim(), status)
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolunteerFormDialog(
    initial: Volunteer?,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var photoURL by remember { mutableStateOf(initial?.photoURL.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var skills by remember { mutableStateOf(initial?.skills.orEmpty()) }
    var availability by remember { mutableStateOf(initial?.availability.orEmpty().ifBlank { "সপ্তাহান্তে ও জরুরি প্রয়োজনে" }) }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup.orEmpty().ifBlank { "O+" }) }
    var bgExp by remember { mutableStateOf(false) }
    var joiningDate by remember { mutableStateOf(initial?.joiningDate.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var status by remember { mutableStateOf(initial?.status ?: AppConstants.STATUS_ACTIVE) }
    var hasPendingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "নতুন স্বেচ্ছাসেবক যুক্ত করুন" else "স্বেচ্ছাসেবক সম্পাদনা") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it; validationError = null }, label = { Text("নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it; validationError = null }, label = { Text("ফোন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = skills, onValueChange = { skills = it; validationError = null }, label = { Text("দক্ষতা *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = availability, onValueChange = { availability = it }, label = { Text("সময়সূচি / প্রাপ্যতা *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = bgExp, onExpandedChange = { bgExp = !bgExp }) {
                    OutlinedTextField(
                        value = bloodGroup, onValueChange = {}, readOnly = true, label = { Text("রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bgExp) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = bgExp, onDismissRequest = { bgExp = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; bgExp = false })
                        }
                    }
                }
                val todayIsoVol = remember {
                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(java.util.Date())
                }
                OutlinedTextField(
                    value = joiningDate,
                    onValueChange = { joiningDate = it },
                    label = { Text("যোগদানের / ইস্যু তারিখ (yyyy-MM-dd)") },
                    trailingIcon = {
                        IconButton(onClick = { joiningDate = todayIsoVol }) {
                            Icon(Icons.Outlined.Today, contentDescription = "আজকের তারিখ")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = status == "active", onClick = { status = "active" }, label = { Text("সক্রিয়") })
                    FilterChip(selected = status == "inactive", onClick = { status = "inactive" }, label = { Text("নিষ্ক্রিয়") })
                }
                ImagePickerUploadField(
                    label = "স্বেচ্ছাসেবকের ছবি",
                    imageUrl = photoURL,
                    onImageUrlChange = { photoURL = it; validationError = null },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { hasPendingPhoto = it }
                )
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    name.isBlank() || phone.isBlank() || skills.isBlank() -> validationError = "নাম, ফোন নম্বর এবং দক্ষতা অবশ্যই পূরণ করুন।"
                    hasPendingPhoto -> validationError = "ছবি প্রক্রিয়াকরণ শেষ হওয়া পর্যন্ত অপেক্ষা করুন।"
                    else -> onSave(initial?.id, name.trim(), photoURL.trim(), phone.trim(), skills.trim(), availability.trim(), bloodGroup, joiningDate.trim(), address.trim(), status)
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun ServiceCategoryFormDialog(
    initial: ServiceCategory?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, Boolean, Long) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var titleEn by remember { mutableStateOf(initial?.titleEn.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "other") }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val iconKeys = listOf("blood", "medical", "food", "education", "winter", "relief", "emergency", "family", "construction", "environment", "volunteer", "other")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "নতুন সেবা বিভাগ" else "সেবা বিভাগ সম্পাদনা") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it; validationError = null }, label = { Text("সেবার নাম (বাংলা) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("সেবার নাম (ইংরেজি)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("বিবরণ") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrder, onValueChange = { sortOrder = it }, label = { Text("ক্রম নম্বর") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("আইকন ধরন:")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    iconKeys.take(4).forEach { k ->
                        FilterChip(selected = iconKey == k, onClick = { iconKey = k }, label = { Text(k) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    iconKeys.drop(4).take(4).forEach { k ->
                        FilterChip(selected = iconKey == k, onClick = { iconKey = k }, label = { Text(k) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    iconKeys.drop(8).forEach { k ->
                        FilterChip(selected = iconKey == k, onClick = { iconKey = k }, label = { Text(k) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("সক্রিয় রাখুন")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) {
                    validationError = "সেবার নাম (বাংলা) অবশ্যই লিখুন।"
                } else {
                    onSave(initial?.id, title.trim(), titleEn.trim(), description.trim(), iconKey, active, sortOrder.toLongOrNull() ?: 1L)
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun ActivityFormDialog(
    initial: HumanitarianActivity?,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, List<String>, String, String, Long, Long, Double, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var galleryUrls by remember { mutableStateOf(initial?.galleryUrls.orEmpty()) }
    var nextGalleryUrl by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(initial?.date.orEmpty()) }
    var location by remember { mutableStateOf(initial?.location.orEmpty()) }
    var participants by remember { mutableStateOf((initial?.participants ?: 0L).toString()) }
    var beneficiaries by remember { mutableStateOf((initial?.beneficiaries ?: 0L).toString()) }
    var budget by remember { mutableStateOf((initial?.budget ?: 0.0).toInt().toString()) }
    var status by remember { mutableStateOf(initial?.status ?: "ongoing") }
    var bannerPendingUpload by remember { mutableStateOf(false) }
    var galleryPendingUpload by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val errMissingRequired = tr(
        "শিরোনাম, বিভাগ এবং স্থান অবশ্যই পূরণ করুন।",
        "Please fill in Title, Category, and Location."
    )
    val errPendingPhoto = tr(
        "বাছাইকৃত ছবিটি এখনো সার্ভারে আপলোড হয়নি। CDN আপলোড করুন, HTTPS লিংক দিন, অথবা X চেপে সরিয়ে সংরক্ষণ করুন।",
        "Selected photo has not been uploaded yet. Tap CDN Upload, paste an HTTPS link, or remove it before saving."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (initial == null) tr("নতুন মানবিক কার্যক্রম", "New Activity")
                else tr("কার্যক্রম সম্পাদনা", "Edit Activity")
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ImagePickerUploadField(
                    label = tr("কার্যক্রমের মূল ছবি (ঐচ্ছিক)", "Activity Cover Photo (Optional)"),
                    imageUrl = imageUrl,
                    onImageUrlChange = {
                        imageUrl = it
                        validationError = null
                    },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { bannerPendingUpload = it }
                )

                OutlinedTextField(value = title, onValueChange = { title = it; validationError = null }, label = { Text(tr("শিরোনাম *", "Title *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it; validationError = null }, label = { Text(tr("বিভাগ *", "Category *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(tr("বিবরণ *", "Description *")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(tr("তারিখ *", "Date *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it; validationError = null }, label = { Text(tr("স্থান *", "Location *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = participants, onValueChange = { participants = it }, label = { Text(tr("অংশগ্রহণকারী সংখ্যা", "Participants")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = beneficiaries, onValueChange = { beneficiaries = it }, label = { Text(tr("উপকারভোগী সংখ্যা", "Beneficiaries")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text(tr("বাজেট (৳)", "Budget (৳)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = status == "ongoing", onClick = { status = "ongoing" }, label = { Text(tr("চলমান", "Ongoing")) })
                    FilterChip(selected = status == "completed", onClick = { status = "completed" }, label = { Text(tr("সম্পন্ন", "Completed")) })
                }

                Text(tr("ফটো গ্যালারি (${galleryUrls.size}/১২)", "Photo Gallery (${galleryUrls.size}/12)"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                if (galleryUrls.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(galleryUrls) { url ->
                            Surface(shape = RoundedCornerShape(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = tr("গ্যালারি ছবি", "Gallery Photo"),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    IconButton(
                                        onClick = { galleryUrls = galleryUrls.filterNot { it == url } }
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = tr("সরান", "Remove"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                if (galleryUrls.size < 12) {
                    ImagePickerUploadField(
                        label = tr("গ্যালারিতে আরও ছবি যোগ করুন", "Add More Gallery Photos"),
                        imageUrl = nextGalleryUrl,
                        onImageUrlChange = {
                            nextGalleryUrl = it
                            validationError = null
                        },
                        orgConfig = orgConfig,
                        onUploadSuccess = { uploadedUrl ->
                            if (uploadedUrl.isNotBlank()) {
                                galleryUrls = (galleryUrls + uploadedUrl).distinct().take(12)
                                nextGalleryUrl = ""
                            }
                        },
                        onPendingLocalSelectionChange = { galleryPendingUpload = it }
                    )
                    if (nextGalleryUrl.trim().isNotBlank()) {
                        TextButton(
                            onClick = {
                                val cleaned = nextGalleryUrl.trim()
                                if (cleaned.isNotBlank()) {
                                    galleryUrls = (galleryUrls + cleaned).distinct().take(12)
                                    nextGalleryUrl = ""
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("লিংক গ্যালারিতে যোগ করুন", "Add Link to Gallery"))
                        }
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    title.isBlank() || category.isBlank() || location.isBlank() -> {
                        validationError = errMissingRequired
                    }
                    bannerPendingUpload || galleryPendingUpload -> {
                        validationError = errPendingPhoto
                    }
                    else -> {
                        val extraGallery = nextGalleryUrl.trim()
                        val finalGallery = if (extraGallery.isNotBlank()) {
                            (galleryUrls + extraGallery).distinct().take(12)
                        } else {
                            galleryUrls
                        }
                        onSave(
                            initial?.id,
                            title,
                            description,
                            category,
                            imageUrl.trim(),
                            finalGallery,
                            date.ifBlank { "আজ" },
                            location,
                            participants.toLongOrNull() ?: 0L,
                            beneficiaries.toLongOrNull() ?: 0L,
                            budget.toDoubleOrNull() ?: 0.0,
                            status
                        )
                    }
                }
            }) { Text(tr("সংরক্ষণ", "Save"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributionFormDialog(
    registeredUsers: List<UserProfile>,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, String, String, String) -> Unit
) {
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var userExp by remember { mutableStateOf(false) }
    var memberName by remember { mutableStateOf("") }
    var expected by remember { mutableStateOf("500") }
    var paid by remember { mutableStateOf("500") }
    var month by remember { mutableStateOf("") }
    var paymentDate by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("বিকাশ / নগদ / নগদ টাকা") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("সদস্য চাঁদা যুক্ত করুন") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (registeredUsers.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = userExp, onExpandedChange = { userExp = !userExp }) {
                        OutlinedTextField(
                            value = selectedUser?.name ?: "নিবন্ধিত অ্যাকাউন্ট নির্বাচন (ঐচ্ছিক)",
                            onValueChange = {}, readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(userExp) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = userExp, onDismissRequest = { userExp = false }) {
                            registeredUsers.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text("${u.name} (${u.phone})") },
                                    onClick = {
                                        selectedUser = u
                                        memberName = u.name
                                        validationError = null
                                        userExp = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(value = memberName, onValueChange = { memberName = it; validationError = null }, label = { Text("সদস্যের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expected, onValueChange = { expected = it }, label = { Text("নির্ধারিত পরিমাণ (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = paid, onValueChange = { paid = it }, label = { Text("পরিশোধিত পরিমাণ (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = month, onValueChange = { month = it; validationError = null }, label = { Text("মাস (যেমন: ডিসেম্বর ২০২৬) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = paymentDate, onValueChange = { paymentDate = it }, label = { Text("পরিশোধের তারিখ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("পেমেন্ট মাধ্যম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val expAmt = expected.toDoubleOrNull() ?: 0.0
                val paidAmt = paid.toDoubleOrNull() ?: 0.0
                if (memberName.isBlank() || month.isBlank()) {
                    validationError = "সদস্যের নাম এবং মাস অবশ্যই লিখুন।"
                } else {
                    onSave(selectedUser?.uid.orEmpty(), memberName.trim(), expAmt, paidAmt, month.trim(), paymentDate.trim().ifBlank { "আজ" }, method.trim())
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun DonationFormDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, String, String, String) -> Unit
) {
    var donorName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("বিকাশ / ব্যাংক / নগদ") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("নতুন অনুদান যুক্ত করুন") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = donorName, onValueChange = { donorName = it; validationError = null }, label = { Text("দাতার নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it; validationError = null }, label = { Text("পরিমাণ (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("উদ্দেশ্য *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("তারিখ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("মাধ্যম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (donorName.isBlank() || amt <= 0) {
                    validationError = "দাতার নাম এবং সঠিক অনুদানের পরিমাণ (০-এর বেশি) লিখুন।"
                } else {
                    onSave(donorName.trim(), amt, purpose.trim().ifBlank { "সাধারণ তহবিল" }, date.trim().ifBlank { "আজ" }, method.trim())
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun ExpenseFormDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var paidTo by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("নতুন ব্যয় যুক্ত করুন") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it; validationError = null }, label = { Text("ব্যয়ের শিরোনাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("বিভাগ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it; validationError = null }, label = { Text("পরিমাণ (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("তারিখ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = paidTo, onValueChange = { paidTo = it }, label = { Text("প্রাপক (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (title.isBlank() || amt <= 0) {
                    validationError = "ব্যয়ের শিরোনাম এবং সঠিক পরিমাণ (০-এর বেশি) লিখুন।"
                } else {
                    onSave(title.trim(), category.trim().ifBlank { "কার্যক্রম ব্যয়" }, amt, date.trim().ifBlank { "আজ" }, paidTo.trim())
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun NoticeFormDialog(
    initial: NoticeItem?,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var body by remember { mutableStateOf(initial?.body.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: "notice") }
    var eventDate by remember { mutableStateOf(initial?.eventDate.orEmpty()) }
    var location by remember { mutableStateOf(initial?.location.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
    var hasPendingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "নতুন নোটিশ / ঘোষণা" else "নোটিশ সম্পাদনা") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it; validationError = null }, label = { Text("শিরোনাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it; validationError = null }, label = { Text("বিস্তারিত *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Text("ধরন:")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == "notice", onClick = { type = "notice" }, label = { Text("নোটিশ") })
                    FilterChip(selected = type == "announcement", onClick = { type = "announcement" }, label = { Text("ঘোষণা") })
                    FilterChip(selected = type == "meeting", onClick = { type = "meeting" }, label = { Text("মিটিং") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == "event", onClick = { type = "event" }, label = { Text("ইভেন্ট") })
                    FilterChip(selected = type == "activity_update", onClick = { type = "activity_update" }, label = { Text("আপডেট") })
                }
                OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("তারিখ ও সময় (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("স্থান (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("শীর্ষে পিন করুন")
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
                ImagePickerUploadField(
                    label = "ছবি (ঐচ্ছিক)",
                    imageUrl = imageUrl,
                    onImageUrlChange = { imageUrl = it; validationError = null },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { hasPendingPhoto = it }
                )
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    title.isBlank() || body.isBlank() -> validationError = "নোটিশের শিরোনাম এবং বিস্তারিত অবশ্যই লিখুন।"
                    hasPendingPhoto -> validationError = "ছবি প্রক্রিয়াকরণ শেষ হওয়া পর্যন্ত অপেক্ষা করুন।"
                    else -> onSave(initial?.id, title.trim(), body.trim(), type, eventDate.trim(), location.trim(), imageUrl.trim(), pinned)
                }
            }) { Text("প্রকাশ করুন", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun HelplineFormDialog(
    initial: EmergencyHelpline?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "ambulance") }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var area by remember { mutableStateOf(initial?.area.orEmpty()) }
    var availableHours by remember { mutableStateOf(initial?.availableHours.orEmpty().ifBlank { "২৪ ঘণ্টা" }) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val cats = listOf(
        "blood" to "রক্ত",
        "ambulance" to "অ্যাম্বুলেন্স",
        "hospital" to "হাসপাতাল",
        "police" to "পুলিশ",
        "fire" to "ফায়ার",
        "org_lead" to "সংগঠন লিড"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "নতুন জরুরি হেল্পলাইন" else "হেল্পলাইন সম্পাদনা") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it; validationError = null }, label = { Text("সেবার নাম / শিরোনাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it; validationError = null }, label = { Text("ফোন নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("এলাকা (যেমন: কুমিল্লা সদর)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = availableHours, onValueChange = { availableHours = it }, label = { Text("উপলব্ধ সময়") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("বিভাগ:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.take(3).forEach { (k, lbl) ->
                        FilterChip(selected = category == k, onClick = { category = k }, label = { Text(lbl) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.drop(3).forEach { (k, lbl) ->
                        FilterChip(selected = category == k, onClick = { category = k }, label = { Text(lbl) })
                    }
                }
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank() || phone.isBlank()) {
                    validationError = "সেবার নাম এবং ফোন নম্বর অবশ্যই লিখুন।"
                } else {
                    onSave(initial?.id, title.trim(), category, phone.trim(), area.trim(), availableHours.trim())
                }
            }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun VolunteerAttendanceDialog(
    volunteer: Volunteer,
    recentLogs: List<VolunteerLog>,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String) -> Unit
) {
    var activityTitle by remember { mutableStateOf("") }
    var date by remember {
        mutableStateOf(
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        )
    }
    var hoursStr by remember { mutableStateOf("4") }
    var remarks by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("উপস্থিতি ও কর্মঘণ্টা: ${volunteer.name}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "মোট কার্যক্রম: ${volunteer.eventsParticipated}টি • মোট ঘণ্টা: ${volunteer.totalHours} ঘণ্টা",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedTextField(value = activityTitle, onValueChange = { activityTitle = it; validationError = null }, label = { Text("কার্যক্রমের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it; validationError = null }, label = { Text("তারিখ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hoursStr, onValueChange = { hoursStr = it }, label = { Text("স্বেচ্ছাশ্রমের ঘণ্টা (১-২০০) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("মন্তব্য (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (recentLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("পূর্ববর্তী উপস্থিতি (${recentLogs.size}):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    recentLogs.take(5).forEach { log ->
                        Text(
                            "• ${log.activityTitle} (${log.date}) — ${log.hours} ঘণ্টা",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val hrs = (hoursStr.toLongOrNull() ?: 0L).coerceIn(1L, 200L)
                if (activityTitle.isBlank() || date.isBlank()) {
                    validationError = "কার্যক্রমের নাম এবং তারিখ অবশ্যই পূরণ করুন।"
                } else {
                    onSave(activityTitle.trim(), date.trim(), hrs, remarks.trim())
                }
            }) { Text("উপস্থিতি সংরক্ষণ", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বন্ধ করুন", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}
