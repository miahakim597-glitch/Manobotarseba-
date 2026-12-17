package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppConstants
import com.example.core.tr
import com.example.data.media.ImageUploadService
import com.example.data.model.OrganizationConfig
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.EmbossedCard
import com.example.ui.viewmodel.AuthUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    uiState: AuthUiState,
    initialRegisterMode: Boolean = false,
    orgConfig: OrganizationConfig = OrganizationConfig(),
    onSignIn: (email: String, password: String) -> Unit,
    onRegister: (name: String, email: String, password: String, phone: String, photoUrl: String, bloodGroup: String, address: String) -> Unit,
    onPasswordReset: (email: String) -> Unit,
    onClearMessages: () -> Unit,
    onBackToHome: (() -> Unit)? = null
) {
    if (onBackToHome != null) {
        BackHandler { onBackToHome() }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uploader = remember { ImageUploadService() }
    var isRegisterMode by remember(initialRegisterMode) { mutableStateOf(initialRegisterMode) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var selectedPhotoPreview by remember { mutableStateOf<Uri?>(null) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoStatus by remember { mutableStateOf<String?>(null) }
    var photoError by remember { mutableStateOf(false) }
    var bloodGroup by remember { mutableStateOf("") }
    var bloodDropdownExpanded by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }

    val msgPhotoAttached = tr("প্রোফাইল ছবি যুক্ত হয়েছে", "Profile photo attached")
    val msgPhotoFailed = tr("ছবি প্রক্রিয়াকরণ ব্যর্থ হয়েছে।", "Failed to process image.")

    fun handlePickedAvatarUri(uri: Uri?) {
        if (uri == null) return
        selectedPhotoPreview = uri
        isUploadingPhoto = true
        photoStatus = null
        photoError = false
        scope.launch {
            val res = uploader.processAndUpload(context, uri, orgConfig)
            isUploadingPhoto = false
            res.onSuccess { processed ->
                photoUrl = processed.primaryUrl
                val kb = (processed.jpegBytes.size / 1024).coerceAtLeast(1)
                photoStatus = "$msgPhotoAttached (${kb} KB)"
                photoError = false
            }.onFailure { err ->
                photoError = true
                photoStatus = err.localizedMessage ?: msgPhotoFailed
            }
        }
    }

    val fallbackPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = ::handlePickedAvatarUri
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = ::handlePickedAvatarUri
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (onBackToHome != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onBackToHome,
                    modifier = Modifier.testTag("auth_back_to_home_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = tr("হোম স্ক্রিনে ফিরে যান", "Back to Home"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("হোম স্ক্রিনে ফিরুন", "Back to Home"), color = MaterialTheme.colorScheme.primary)
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
        Surface(
            modifier = Modifier
                .size(104.dp)
                .shadow(8.dp, CircleShape),
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Image(
                painter = painterResource(id = R.drawable.org_logo),
                contentDescription = stringResource(id = R.string.org_logo_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.padding(4.dp).clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = tr(AppConstants.APP_TITLE, "Manobotar Seba"),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = tr(AppConstants.ORGANIZATION_NAME, "Cumilla Social Welfare Org."),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Text(
            text = tr(AppConstants.TAGLINE, "Beside People, For Humanity"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        EmbossedCard(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            // Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedOutlinedButton(
                    text = tr("লগইন", "Sign In"),
                    onClick = {
                        isRegisterMode = false
                        onClearMessages()
                    },
                    filledTint = !isRegisterMode,
                    accentColor = if (!isRegisterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    testTag = "switch_login_tab"
                )
                AnimatedOutlinedButton(
                    text = tr("নিবন্ধন", "Register"),
                    onClick = {
                        isRegisterMode = true
                        onClearMessages()
                    },
                    filledTint = isRegisterMode,
                    accentColor = if (isRegisterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    testTag = "switch_register_tab"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(targetState = isRegisterMode, label = "authMode") { register ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (register) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val previewModel: Any? = selectedPhotoPreview ?: photoUrl.takeIf { it.isNotBlank() }
                            Surface(
                                modifier = Modifier.size(60.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                if (previewModel != null) {
                                    AsyncImage(
                                        model = previewModel,
                                        contentDescription = "প্রোফাইল ছবি",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                            AnimatedOutlinedButton(
                                text = if (isUploadingPhoto) tr("ছবি প্রস্তুত হচ্ছে...", "Processing...") else tr("ছবি বাছাই ও যুক্ত", "Pick Photo"),
                                onClick = {
                                    runCatching {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }.onFailure {
                                        runCatching { fallbackPhotoPicker.launch("image/*") }
                                    }
                                },
                                icon = Icons.Outlined.PhotoCamera,
                                enabled = !isUploadingPhoto,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                testTag = "register_photo_picker"
                            )
                        }

                        if (!photoStatus.isNullOrBlank()) {
                            Text(
                                text = photoStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (photoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }

                        if (!photoUrl.startsWith("data:image/") && !photoUrl.startsWith("file://")) {
                            OutlinedTextField(
                                value = photoUrl,
                                onValueChange = { photoUrl = it },
                                label = { Text("প্রোফাইল ছবির HTTPS লিংক (ঐচ্ছিক)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("পূর্ণ নাম *") },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("register_name_input")
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("ফোন নম্বর *") },
                            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("register_phone_input")
                        )

                        ExposedDropdownMenuBox(
                            expanded = bloodDropdownExpanded,
                            onExpandedChange = { bloodDropdownExpanded = !bloodDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = bloodGroup,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("রক্তের গ্রুপ (ঐচ্ছিক)") },
                                leadingIcon = { Icon(Icons.Outlined.Bloodtype, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bloodDropdownExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = bloodDropdownExpanded,
                                onDismissRequest = { bloodDropdownExpanded = false }
                            ) {
                                AppConstants.BLOOD_GROUPS.forEach { bg ->
                                    DropdownMenuItem(
                                        text = { Text(bg) },
                                        onClick = {
                                            bloodGroup = bg
                                            bloodDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("ঠিকানা (ঐচ্ছিক)") },
                            leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("ইমেইল *") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("পাসওয়ার্ড *") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "পাসওয়ার্ড লুকান" else "পাসওয়ার্ড দেখুন"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (!uiState.infoMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = uiState.infoMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isLoading || isUploadingPhoto) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
            } else {
                AnimatedOutlinedButton(
                    text = if (isRegisterMode) tr("নিবন্ধন সম্পন্ন করুন", "Complete Registration") else tr("প্রবেশ করুন", "Sign In"),
                    onClick = {
                        if (isRegisterMode) {
                            onRegister(name, email, password, phone, photoUrl, bloodGroup, address)
                        } else {
                            onSignIn(email, password)
                        }
                    },
                    icon = if (isRegisterMode) Icons.Outlined.PersonAdd else Icons.AutoMirrored.Outlined.Login,
                    filledTint = true,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = if (isRegisterMode) "register_submit_btn" else "login_submit_btn"
                )
            }

            if (!isRegisterMode) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { onPasswordReset(email) },
                    modifier = Modifier.align(Alignment.End).testTag("forgot_password_btn")
                ) {
                    Text(tr("পাসওয়ার্ড ভুলে গেছেন?", "Forgot Password?"), color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tr(
                        "নতুন অ্যাকাউন্ট সাধারণ ব্যবহারকারী (সেবাগ্রহীতা) হিসেবে নিবন্ধিত হবে—কোনো সাংগঠনিক পদ থাকবে না। চাইলে পরে স্বেচ্ছাসেবক/সদস্য হওয়ার আবেদন করতে পারবেন।",
                        "New accounts register as a general Service Recipient with no organizational position. You can apply later to become a volunteer or member."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
