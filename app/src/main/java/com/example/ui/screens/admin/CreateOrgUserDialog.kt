package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.core.tr
import com.example.data.model.OrganizationConfig
import com.example.ui.components.ImagePickerUploadField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrgUserDialog(
    orgConfig: OrganizationConfig,
    isSuperAdmin: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        email: String,
        password: String,
        phone: String,
        bloodGroup: String,
        address: String,
        dateOfBirth: String,
        orgType: String,
        position: String,
        joiningDate: String,
        skills: String,
        availability: String,
        status: String,
        permissions: List<String>,
        photoURL: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val todayFormatted = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(java.util.Date())
    }
    val positions = orgConfig.positions.ifEmpty { AppConstants.DEFAULT_POSITIONS }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var bgExpanded by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var orgType by remember { mutableStateOf("member") } // "member" | "volunteer" | "admin"
    var position by remember { mutableStateOf(positions.firstOrNull() ?: "কার্যকরী সদস্য") }
    var posExpanded by remember { mutableStateOf(false) }
    var joiningDate by remember { mutableStateOf(todayFormatted) }
    var skills by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf("যেকোনো সময়") }
    var status by remember { mutableStateOf(AppConstants.STATUS_ACTIVE) }
    val selectedPerms = remember { mutableStateListOf<String>() }
    var photoURL by remember { mutableStateOf("") }
    var hasPendingUpload by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val primary = MaterialTheme.colorScheme.primary
    val errorCol = MaterialTheme.colorScheme.error
    val errNameRequired = tr("পূর্ণ নাম লিখুন।", "Please enter full name.")
    val errInvalidEmail = tr("সঠিক ইমেইল লিখুন।", "Enter a valid email.")
    val errPasswordShort = tr("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।", "Password must be at least 6 characters.")
    val errInvalidPhone = tr("সঠিক মোবাইল নম্বর লিখুন।", "Enter a valid phone number.")

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = tr("সরাসরি সংগঠন ইউজার তৈরি", "Create Organization User"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(
                        "অ্যাডমিন থেকে ইমেইল ও পাসওয়ার্ড দিয়ে সরাসরি সংগঠনের সদস্য/স্বেচ্ছাসেবক অ্যাকাউন্ট তৈরি করুন। ইউজার লগইন করেই সাধারণ ও সংগঠনের সব সুবিধা পাবেন এবং অ্যাডমিন পরবর্তীতে পরিচালনা করতে পারবেন।",
                        "Create a real Organization User with email & password. They immediately unlock full member & app features and can be managed in Admin Panel."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text(tr("পূর্ণ নাম *", "Full Name *")) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth().testTag("create_org_user_name")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null },
                    label = { Text(tr("ইমেইল *", "Email *")) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("create_org_user_email")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text(tr("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *", "Password (min 6 chars) *")) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle password")
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("create_org_user_password")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMessage = null },
                    label = { Text(tr("মোবাইল নম্বর *", "Phone Number *")) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("create_org_user_phone")
                )

                ExposedDropdownMenuBox(
                    expanded = bgExpanded,
                    onExpandedChange = { if (!isSubmitting) bgExpanded = !bgExpanded }
                ) {
                    OutlinedTextField(
                        value = bloodGroup,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr("রক্তের গ্রুপ", "Blood Group")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bgExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = bgExpanded, onDismissRequest = { bgExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(
                                text = { Text(bg) },
                                onClick = { bloodGroup = bg; bgExpanded = false }
                            )
                        }
                    }
                }

                Text(tr("সংগঠনে ধরন:", "Organization Role:"), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = orgType == "member",
                        onClick = {
                            if (!isSubmitting) {
                                orgType = "member"
                                if (position == "সক্রিয় স্বেচ্ছাসেবক" || position == "অ্যাডমিন") {
                                    position = positions.firstOrNull() ?: "কার্যকরী সদস্য"
                                }
                            }
                        },
                        label = { Text(tr("সদস্য", "Member")) }
                    )
                    FilterChip(
                        selected = orgType == "volunteer",
                        onClick = {
                            if (!isSubmitting) {
                                orgType = "volunteer"
                                position = "সক্রিয় স্বেচ্ছাসেবক"
                            }
                        },
                        label = { Text(tr("স্বেচ্ছাসেবক", "Volunteer")) }
                    )
                    if (isSuperAdmin) {
                        FilterChip(
                            selected = orgType == "admin",
                            onClick = {
                                if (!isSubmitting) {
                                    orgType = "admin"
                                    position = "অ্যাডমিন"
                                }
                            },
                            label = { Text(tr("অ্যাডমিন", "Admin")) }
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = posExpanded,
                    onExpandedChange = { if (!isSubmitting) posExpanded = !posExpanded }
                ) {
                    OutlinedTextField(
                        value = position,
                        onValueChange = { position = it },
                        label = { Text(tr("পদবী *", "Official Position *")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(posExpanded) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = posExpanded, onDismissRequest = { posExpanded = false }) {
                        positions.forEach { pos ->
                            DropdownMenuItem(
                                text = { Text(pos) },
                                onClick = { position = pos; posExpanded = false }
                            )
                        }
                    }
                }

                if (orgType == "volunteer") {
                    OutlinedTextField(
                        value = skills,
                        onValueChange = { skills = it },
                        label = { Text(tr("স্বেচ্ছাসেবকের দক্ষতা", "Volunteer Skills")) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = availability,
                        onValueChange = { availability = it },
                        label = { Text(tr("উপলব্ধ সময়", "Availability")) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (orgType == "admin" && isSuperAdmin) {
                    Text(
                        text = tr("অ্যাডমিন অনুমতিসমূহ:", "Admin Permissions:"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    AppConstants.ALL_PERMISSIONS.forEach { perm ->
                        val checked = selectedPerms.contains(perm.key)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                enabled = !isSubmitting,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) selectedPerms.add(perm.key) else selectedPerms.remove(perm.key)
                                }
                            )
                            Text(perm.labelBn, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                OutlinedTextField(
                    value = joiningDate,
                    onValueChange = { joiningDate = it },
                    label = { Text(tr("যোগদান / আইডি ইস্যু তারিখ", "Joining / ID Issue Date")) },
                    placeholder = { Text("yyyy-MM-dd") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    trailingIcon = {
                        IconButton(onClick = { if (!isSubmitting) joiningDate = todayFormatted }) {
                            Icon(Icons.Outlined.Today, contentDescription = tr("আজকের তারিখ", "Today"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = { dateOfBirth = it },
                    label = { Text(tr("জন্ম তারিখ (ঐচ্ছিক)", "Date of Birth (Optional)")) },
                    placeholder = { Text("10 May 2006") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(tr("ঠিকানা", "Address")) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(tr("অ্যাকাউন্ট অবস্থা:", "Account Status:"), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == AppConstants.STATUS_ACTIVE,
                        onClick = { if (!isSubmitting) status = AppConstants.STATUS_ACTIVE },
                        label = { Text(tr("সক্রিয়", "Active")) }
                    )
                    FilterChip(
                        selected = status == AppConstants.STATUS_INACTIVE,
                        onClick = { if (!isSubmitting) status = AppConstants.STATUS_INACTIVE },
                        label = { Text(tr("নিষ্ক্রিয়", "Inactive")) }
                    )
                }

                ImagePickerUploadField(
                    label = tr("প্রোফাইল ছবি (ঐচ্ছিক)", "Profile Photo (Optional)"),
                    imageUrl = photoURL,
                    onImageUrlChange = { photoURL = it },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { hasPendingUpload = it }
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = errorCol.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = errorCol,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (isSubmitting) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("সংগঠন ইউজার তৈরি হচ্ছে...", "Creating organization user..."), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting && !hasPendingUpload,
                onClick = {
                    val cleanName = name.trim()
                    val cleanEmail = email.trim()
                    val cleanPhone = phone.trim()
                    when {
                        cleanName.isBlank() -> errorMessage = errNameRequired
                        !cleanEmail.contains("@") || !cleanEmail.contains(".") -> errorMessage = errInvalidEmail
                        password.length < 6 -> errorMessage = errPasswordShort
                        cleanPhone.length < 3 -> errorMessage = errInvalidPhone
                        else -> {
                            isSubmitting = true
                            errorMessage = null
                            onSubmit(
                                cleanName,
                                cleanEmail,
                                password,
                                cleanPhone,
                                bloodGroup,
                                address.trim(),
                                dateOfBirth.trim(),
                                orgType,
                                position.trim(),
                                joiningDate.trim(),
                                skills.trim(),
                                availability.trim(),
                                status,
                                selectedPerms.toList(),
                                photoURL.trim()
                            ) { ok, msg ->
                                isSubmitting = false
                                if (ok) onDismiss() else errorMessage = msg
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_create_org_user_btn")
            ) {
                Text(tr("ইউজার তৈরি করুন", "Create User"), color = primary)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
