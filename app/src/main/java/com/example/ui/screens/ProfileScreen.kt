package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.AppConstants
import com.example.core.AppPreferences
import com.example.core.IdCardSignatureStore
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
import com.example.core.formatDateOfBirthWithDayYear
import com.example.core.tr
import com.example.data.model.JoinApplication
import com.example.data.model.MemberContribution
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.ImagePickerUploadField
import com.example.ui.components.StatusPill

import androidx.compose.material.icons.outlined.Groups
import com.example.data.model.OrgMember
import com.example.data.model.Volunteer

@Composable
fun ProfileScreen(
    isLoggedIn: Boolean,
    userProfileState: UiState<UserProfile?>,
    orgConfig: OrganizationConfig,
    myContributionsState: UiState<List<MemberContribution>>,
    myJoinApplicationsState: UiState<List<JoinApplication>>,
    notificationsEnabled: Boolean,
    hasSystemPermission: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit,
    onUpdateProfile: (String, String, String, String, String, String, () -> Unit, () -> Unit) -> Unit,
    onSubmitJoinApplication: (String, String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteJoinApplication: (String) -> Unit = {},
    onOpenAdminPanel: () -> Unit,
    hasEmailPasswordProvider: Boolean = true,
    onChangePassword: (String, String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "") },
    onSendPasswordReset: (String) -> Unit = {},
    onRetryProfile: () -> Unit = {},
    myMemberRecord: OrgMember? = null,
    myVolunteerRecord: Volunteer? = null,
    onOpenOrgPortal: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val isDarkMode by AppPreferences.isDarkMode.collectAsStateWithLifecycle()
    val appLanguage by AppPreferences.language.collectAsStateWithLifecycle()

    var showEditDialog by remember { mutableStateOf(false) }
    var showIdCardDialog by remember { mutableStateOf(false) }
    var showIssueDateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var joinAppToDelete by remember { mutableStateOf<JoinApplication?>(null) }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    if (!isLoggedIn) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BengaliEmptyState(
                icon = Icons.Outlined.Person,
                title = tr("আপনার অ্যাকাউন্টে প্রবেশ করুন", "Sign In to Your Account"),
                subtitle = tr(
                    "সদস্য প্রোফাইল, মাসিক চাঁদার হিসাব, রক্তদান তালিকা, অভ্যন্তরীণ বার্তা ও সেবার অনুরোধ ব্যবহার করতে লগইন করুন বা নতুন আইডি খুলুন।",
                    "Sign in or register to view member profile, dues, blood directory, internal messages, and service requests."
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            AnimatedOutlinedButton(
                text = tr("লগইন করুন", "Sign In"),
                onClick = onOpenLogin,
                icon = Icons.AutoMirrored.Outlined.Login,
                accentColor = primary,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_login_btn"
            )
            Spacer(modifier = Modifier.height(10.dp))
            AnimatedOutlinedButton(
                text = tr("নতুন আইডি খুলুন (নিবন্ধন)", "Create Account (Register)"),
                onClick = onOpenRegister,
                icon = Icons.Outlined.PersonAdd,
                accentColor = primary,
                filledTint = true,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_register_btn"
            )
            Spacer(modifier = Modifier.height(14.dp))
            ThemeAndLanguageCard(
                isDarkMode = isDarkMode,
                currentLanguage = appLanguage,
                onToggleDarkMode = { AppPreferences.setDarkMode(context, it) },
                onSelectLanguage = { AppPreferences.setLanguage(context, it) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            NotificationToggleCard(
                notificationsEnabled = notificationsEnabled,
                hasSystemPermission = hasSystemPermission,
                onToggleNotifications = onToggleNotifications
            )
        }
        return
    }

    when (userProfileState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize().background(bg), Alignment.Center) {
            CircularProgressIndicator(color = primary)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().background(bg).padding(16.dp), Alignment.Center) {
            Text(userProfileState.message, color = errorCol)
        }
        is UiState.Success -> {
            val profile = userProfileState.data
            if (profile == null) {
                var waitTimedOut by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    delay(2000L)
                    waitTimedOut = true
                }
                if (!waitTimedOut) {
                    Box(Modifier.fillMaxSize().background(bg).padding(16.dp), Alignment.Center) {
                        CircularProgressIndicator(color = primary)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bg)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Person,
                            title = tr("প্রোফাইল তথ্য লোড করা যায়নি", "Could Not Load Profile"),
                            subtitle = tr(
                                "ইন্টারনেট সংযোগ বা সার্ভার সিঙ্ক বিলম্বের কারণে প্রোফাইল পাওয়া যাচ্ছে না। পুনরায় চেষ্টা করুন অথবা আবার লগইন করুন।",
                                "Profile data could not be synced right now. Retry loading or sign out and sign back in."
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        AnimatedOutlinedButton(
                            text = tr("প্রোফাইল পুনরায় লোড করুন", "Reload Profile"),
                            onClick = {
                                waitTimedOut = false
                                onRetryProfile()
                            },
                            icon = Icons.Outlined.Refresh,
                            accentColor = primary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "profile_retry_btn"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedOutlinedButton(
                            text = tr("লগআউট করুন", "Sign Out"),
                            onClick = onSignOut,
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            accentColor = errorCol,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "profile_null_signout_btn"
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bg),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        val apps = (myJoinApplicationsState as? UiState.Success)?.data.orEmpty()
                        val officialPos = profile.officialPosition.ifBlank {
                            myMemberRecord?.position?.ifBlank { "" }
                                ?: myVolunteerRecord?.badgeLevel?.ifBlank { "" }
                                ?: ""
                        }
                        val canAccessIdCard = profile.isOrganizationUser(apps, myMemberRecord != null, myVolunteerRecord != null)
                        val profileDob = remember(profile.uid, profile.dateOfBirth, showEditDialog, showIdCardDialog) {
                            IdCardSignatureStore.loadDateOfBirthOverride(context, profile.uid)
                                .ifBlank { profile.dateOfBirth }
                        }
                        val defaultIssueDate = remember(profile.uid, profile.createdAt, myMemberRecord?.joiningDate, myVolunteerRecord?.joiningDate) {
                            val fromRecord = myMemberRecord?.joiningDate?.trim().orEmpty()
                                .ifBlank { myVolunteerRecord?.joiningDate?.trim().orEmpty() }
                            if (fromRecord.isNotBlank()) fromRecord
                            else {
                                val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
                                profile.createdAt?.toDate()?.let { fmt.format(it) } ?: fmt.format(java.util.Date())
                            }
                        }
                        val profileIssueDate = remember(profile.uid, defaultIssueDate, showIssueDateDialog, showIdCardDialog) {
                            IdCardSignatureStore.loadIssueDateOverride(context, profile.uid)
                                .ifBlank { defaultIssueDate }
                        }
                        val coroutineScope = rememberCoroutineScope()
                        val avatarUploader = remember { com.example.data.media.ImageUploadService() }
                        var isUploadingAvatar by remember { mutableStateOf(false) }
                        var pendingAvatarUri by remember { mutableStateOf<android.net.Uri?>(null) }
                        var avatarError by remember { mutableStateOf<String?>(null) }
                        val errAvatarFailed = tr("প্রোফাইল ছবি যুক্ত করতে সমস্যা হয়েছে।", "Failed to attach profile picture.")

                        fun handleAvatarPicked(uri: android.net.Uri?) {
                            if (uri == null) return
                            pendingAvatarUri = uri
                            isUploadingAvatar = true
                            avatarError = null
                            coroutineScope.launch {
                                val res = avatarUploader.processAndUpload(context, uri, orgConfig)
                                res.onSuccess { processed ->
                                    onUpdateProfile(
                                        profile.name,
                                        profile.phone,
                                        processed.primaryUrl,
                                        profile.bloodGroup,
                                        profile.address,
                                        profileDob,
                                        {
                                            isUploadingAvatar = false
                                            pendingAvatarUri = null
                                            avatarError = errAvatarFailed
                                        },
                                        {
                                            isUploadingAvatar = false
                                            pendingAvatarUri = null
                                        }
                                    )
                                }.onFailure { err ->
                                    isUploadingAvatar = false
                                    pendingAvatarUri = null
                                    avatarError = err.localizedMessage ?: errAvatarFailed
                                }
                            }
                        }

                        val avatarFallbackPicker = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.GetContent(),
                            onResult = ::handleAvatarPicked
                        )
                        val avatarPicker = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.PickVisualMedia(),
                            onResult = ::handleAvatarPicked
                        )

                        fun launchGalleryAvatarPicker() {
                            runCatching {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.onFailure {
                                runCatching { avatarFallbackPicker.launch("image/*") }
                            }
                        }

                        EmbossedCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !isUploadingAvatar) {
                                            launchGalleryAvatarPicker()
                                        }
                                        .testTag("profile_avatar_pick_btn")
                                ) {
                                    val avatarPreviewModel: Any? = pendingAvatarUri ?: profile.photoURL.takeIf { it.isNotBlank() }
                                    if (avatarPreviewModel != null) {
                                        AsyncImage(
                                            model = avatarPreviewModel,
                                            contentDescription = profile.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Surface(
                                            modifier = Modifier.fillMaxSize(),
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.Person, contentDescription = null, tint = primary, modifier = Modifier.size(34.dp))
                                            }
                                        }
                                    }
                                    if (isUploadingAvatar) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = primary)
                                        }
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = primary,
                                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                            modifier = Modifier
                                                .size(24.dp)
                                                .align(Alignment.BottomEnd)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.PhotoCamera,
                                                    contentDescription = tr("প্রোফাইল ছবি পরিবর্তন করুন", "Change profile picture"),
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleLarge, color = onSurface)
                                    Text(
                                        text = officialPos.ifBlank { tr("সেবাগ্রহীতা (কোনো সাংগঠনিক পদ নেই)", "Service Recipient (No Position)") },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (officialPos.isNotBlank()) primary else onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill(
                                        label = when {
                                            profile.isSuperAdmin -> tr("সুপার অ্যাডমিন", "Super Admin")
                                            profile.isAdminOrAbove -> tr("অ্যাডমিন", "Admin")
                                            canAccessIdCard -> tr("সংগঠন সদস্য", "Org Member")
                                            else -> tr("সেবাগ্রহীতা", "Service Recipient")
                                        },
                                        color = if (profile.isAdminOrAbove) secondary else primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnimatedOutlinedButton(
                                    text = tr("গ্যালারি থেকে ছবি", "Gallery Photo"),
                                    onClick = { launchGalleryAvatarPicker() },
                                    icon = Icons.Outlined.PhotoLibrary,
                                    enabled = !isUploadingAvatar,
                                    accentColor = primary,
                                    modifier = Modifier.weight(1f).testTag("profile_gallery_avatar_btn")
                                )
                                AnimatedOutlinedButton(
                                    text = tr("ফাইল থেকে ছবি", "From Files"),
                                    onClick = {
                                        runCatching { avatarFallbackPicker.launch("image/*") }
                                    },
                                    icon = Icons.Outlined.FolderOpen,
                                    enabled = !isUploadingAvatar,
                                    accentColor = secondary,
                                    modifier = Modifier.weight(1f).testTag("profile_files_avatar_btn")
                                )
                            }
                            if (!avatarError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(avatarError!!, style = MaterialTheme.typography.bodySmall, color = errorCol)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val formattedDob = formatDateOfBirthWithDayYear(profileDob)
                            ProfileDetailRow(tr("ইমেইল", "Email"), profile.email)
                            ProfileDetailRow(tr("জন্ম তারিখ", "Date of Birth"), formattedDob.ifBlank { tr("যুক্ত করা হয়নি", "Not set") })
                            if (canAccessIdCard) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showIssueDateDialog = true }
                                        .padding(vertical = 4.dp)
                                        .testTag("profile_issue_date_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("আইডি ইস্যু তারিখ", "ID Issue Date"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurfaceVariant
                                    )
                                    Text(
                                        text = "$profileIssueDate  ✎",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = primary
                                    )
                                }
                            }
                            ProfileDetailRow(tr("ফোন", "Phone"), profile.phone.ifBlank { tr("যুক্ত করা হয়নি", "Not set") })
                            ProfileDetailRow(tr("রক্তের গ্রুপ", "Blood Group"), profile.bloodGroup.ifBlank { tr("যুক্ত করা হয়নি", "Not set") })
                            ProfileDetailRow(tr("ঠিকানা", "Address"), profile.address.ifBlank { tr("যুক্ত করা হয়নি", "Not set") })
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnimatedOutlinedButton(
                                    text = tr("প্রোফাইল সম্পাদনা", "Edit Profile"),
                                    onClick = { showEditDialog = true },
                                    icon = Icons.Outlined.Edit,
                                    accentColor = primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canAccessIdCard) {
                                    AnimatedOutlinedButton(
                                        text = tr("স্মার্ট আইডি কার্ড", "Smart ID Card"),
                                        onClick = { showIdCardDialog = true },
                                        icon = Icons.Outlined.Badge,
                                        filledTint = true,
                                        accentColor = secondary,
                                        modifier = Modifier.weight(1f),
                                        testTag = "profile_digital_id_btn"
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val apps = (myJoinApplicationsState as? UiState.Success)?.data.orEmpty()
                        val hasPendingApp = apps.any { it.status == "pending" }
                        val canAccessIdCard = profile.isOrganizationUser(apps, myMemberRecord != null, myVolunteerRecord != null)
                        EmbossedCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("সংগঠন সদস্য ও স্বেচ্ছাসেবক সুবিধা", "Organization Member & Volunteer System"), style = MaterialTheme.typography.titleSmall, color = onSurface)
                                    Text(
                                        when {
                                            canAccessIdCard -> tr(
                                                "আপনি সংগঠনের অনুমোদিত সদস্য। সদস্য পোর্টাল, ডিরেক্টরি, চাঁদার হিসাব ও স্মার্ট আইডি কার্ড সক্রিয় রয়েছে।",
                                                "You are an approved organization member with Member Portal, Directory, Dues Ledger & Smart ID Card."
                                            )
                                            hasPendingApp -> tr(
                                                "আপনার আবেদন অ্যাডমিন প্যানেলে যাচাইয়ের জন্য পাঠানো হয়েছে। অনুমোদনের পর সংগঠন সদস্য সিস্টেম ও স্মার্ট আইডি কার্ড পাবেন।",
                                                "Your application is sent to Admin Panel for review. Organization portal & Smart ID unlock after approval."
                                            )
                                            apps.isNotEmpty() -> tr(
                                                "সর্বশেষ আবেদনের অবস্থা: ${joinStatusLabel(apps.first().status)}। সাধারণ ব্যবহারকারীরা শুধু সেবা গ্রহণ করতে পারবেন।",
                                                "Latest status: ${joinStatusLabel(apps.first().status)}. General users only receive services."
                                            )
                                            else -> tr(
                                                "সাধারণ ব্যবহারকারীদের কোনো পদ বা আইডি কার্ড থাকে না—শুধু সেবা গ্রহণ করতে পারবেন। স্বেচ্ছাসেবক বা সদস্য হতে আবেদন করুন।",
                                                "General users have no position or ID card—service access only. Apply to become a volunteer or org member."
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurfaceVariant
                                    )
                                }
                                if (apps.isNotEmpty()) {
                                    val latest = apps.first()
                                    StatusPill(
                                        label = joinStatusLabel(latest.status),
                                        color = when (latest.status) {
                                            "approved" -> primary
                                            "rejected" -> errorCol
                                            else -> secondary
                                        }
                                    )
                                }
                            }
                            if (myVolunteerRecord != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                    color = primary.copy(alpha = 0.08f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = tr(
                                            "স্বেচ্ছাসেবী রেকর্ড: ${myVolunteerRecord.eventsParticipated}টি কার্যক্রম • ${myVolunteerRecord.totalHours} শ্রমঘণ্টা • ${myVolunteerRecord.badgeLevel}",
                                            "Volunteer Impact: ${myVolunteerRecord.eventsParticipated} event(s) • ${myVolunteerRecord.totalHours} hrs • ${myVolunteerRecord.badgeLevel}"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = primary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (canAccessIdCard) {
                                AnimatedOutlinedButton(
                                    text = tr("সংগঠন সদস্য পোর্টাল ও ডিরেক্টরি খুলুন", "Open Org Member Portal & Directory"),
                                    onClick = onOpenOrgPortal,
                                    icon = Icons.Outlined.Groups,
                                    filledTint = true,
                                    accentColor = secondary,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "profile_open_org_portal_btn"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = tr("অফিসিয়াল স্মার্ট আইডি কার্ড দেখুন", "View Official Smart ID Card"),
                                    onClick = { showIdCardDialog = true },
                                    icon = Icons.Outlined.Badge,
                                    filledTint = true,
                                    accentColor = primary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            val pendingApp = apps.firstOrNull { it.status == "pending" }
                            AnimatedOutlinedButton(
                                text = if (hasPendingApp) tr("আবেদন পুনরায় জমা দিন / আপডেট করুন", "Submit Another Application")
                                else tr("স্বেচ্ছাসেবক / সদস্য হওয়ার আবেদন করুন", "Apply to Join as Volunteer / Member"),
                                onClick = { showJoinDialog = true },
                                icon = Icons.Outlined.PersonAdd,
                                accentColor = secondary,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "profile_apply_join_btn"
                            )
                            if (pendingApp != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = tr("আবেদন বাতিল / মুছুন", "Cancel / Delete Application"),
                                    onClick = { joinAppToDelete = pendingApp },
                                    icon = Icons.Outlined.Delete,
                                    accentColor = errorCol,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "profile_delete_join_app_btn"
                                )
                            }
                        }
                    }

                    if (profile.isAdminOrAbove) {
                        item {
                            AnimatedOutlinedButton(
                                text = tr("অ্যাডমিন প্যানেল খুলুন", "Open Admin Panel"),
                                onClick = onOpenAdminPanel,
                                icon = Icons.Outlined.AdminPanelSettings,
                                filledTint = true,
                                accentColor = secondary,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "profile_open_admin_btn"
                            )
                        }
                    }

                    item {
                        ThemeAndLanguageCard(
                            isDarkMode = isDarkMode,
                            currentLanguage = appLanguage,
                            onToggleDarkMode = { AppPreferences.setDarkMode(context, it) },
                            onSelectLanguage = { AppPreferences.setLanguage(context, it) }
                        )
                    }

                    item {
                        NotificationToggleCard(
                            notificationsEnabled = notificationsEnabled,
                            hasSystemPermission = hasSystemPermission,
                            onToggleNotifications = onToggleNotifications
                        )
                    }

                    item {
                        AccountSecurityCard(
                            email = profile.email,
                            hasPasswordLogin = hasEmailPasswordProvider,
                            onOpenChangePassword = { showChangePasswordDialog = true },
                            onSendPasswordReset = {
                                if (profile.email.isNotBlank()) {
                                    onSendPasswordReset(profile.email)
                                }
                            }
                        )
                    }

                    item {
                        Text(tr("আমার চাঁদা ও অবদানের হিসাব", "My Contributions"), style = MaterialTheme.typography.titleMedium, color = onSurface)
                    }

                    when (myContributionsState) {
                        is UiState.Loading -> item {
                            Box(Modifier.fillMaxWidth().padding(12.dp), Alignment.Center) {
                                CircularProgressIndicator(color = primary, modifier = Modifier.size(24.dp))
                            }
                        }
                        is UiState.Error -> item {
                            Text(myContributionsState.message, color = errorCol)
                        }
                        is UiState.Success -> {
                            val list = myContributionsState.data
                            if (list.isEmpty()) {
                                item {
                                    BengaliEmptyState(
                                        icon = Icons.Outlined.Payments,
                                        title = tr("কোনো চাঁদার রেকর্ড নেই", "No Contribution Records"),
                                        subtitle = tr("অ্যাডমিন আপনার মাসিক চাঁদা যুক্ত করলে এখানে দেখা যাবে।", "Monthly contributions recorded by admin will appear here.")
                                    )
                                }
                            } else {
                                items(list, key = { it.id }) { c ->
                                    EmbossedCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(tr("মাস: ${c.month}", "Month: ${c.month}"), style = MaterialTheme.typography.titleSmall, color = onSurface)
                                            StatusPill(
                                                label = if (c.dueAmount <= 0.0) tr("পরিশোধিত", "Paid") else tr("বকেয়া ৳${c.dueAmount.toInt()}", "Due ৳${c.dueAmount.toInt()}"),
                                                color = if (c.dueAmount <= 0.0) primary else errorCol
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = tr(
                                                "নির্ধারিত: ৳${c.expectedAmount.toInt()} • পরিশোধিত: ৳${c.paidAmount.toInt()}",
                                                "Expected: ৳${c.expectedAmount.toInt()} • Paid: ৳${c.paidAmount.toInt()}"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant
                                        )
                                        Text(
                                            text = tr(
                                                "তারিখ: ${c.paymentDate} • মাধ্যম: ${c.paymentMethod}",
                                                "Date: ${c.paymentDate} • Method: ${c.paymentMethod}"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        AnimatedOutlinedButton(
                                            text = tr("ডিজিটাল রসিদ (PDF)", "Download Receipt (PDF)"),
                                            onClick = { QrAndPdfGenerator.generateContributionReceiptPdf(context, c) },
                                            icon = Icons.Outlined.PictureAsPdf,
                                            accentColor = secondary,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        AnimatedOutlinedButton(
                            text = tr("লগআউট করুন", "Sign Out"),
                            onClick = onSignOut,
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            accentColor = errorCol,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "logout_btn"
                        )
                    }
                }

                if (showEditDialog) {
                    val savedDob = IdCardSignatureStore.loadDateOfBirthOverride(context, profile.uid)
                        .ifBlank { profile.dateOfBirth }
                    EditProfileDialog(
                        profile = profile,
                        initialDateOfBirth = savedDob,
                        orgConfig = orgConfig,
                        onDismiss = { showEditDialog = false },
                        onSave = { name, phone, photo, bg, addr, dob ->
                            if (dob.isNotBlank()) {
                                IdCardSignatureStore.saveDateOfBirthOverride(context, profile.uid, dob)
                            }
                            onUpdateProfile(name, phone, photo, bg, addr, dob, {}) {
                                showEditDialog = false
                            }
                        }
                    )
                }

                if (showChangePasswordDialog) {
                    ChangePasswordDialog(
                        userEmail = profile.email,
                        onDismiss = { showChangePasswordDialog = false },
                        onSubmit = onChangePassword,
                        onSendResetEmail = {
                            if (profile.email.isNotBlank()) {
                                onSendPasswordReset(profile.email)
                            }
                        }
                    )
                }

                if (showIssueDateDialog) {
                    val defaultIssue = remember(profile.uid, profile.createdAt, myMemberRecord?.joiningDate, myVolunteerRecord?.joiningDate) {
                        val fromRecord = myMemberRecord?.joiningDate?.trim().orEmpty()
                            .ifBlank { myVolunteerRecord?.joiningDate?.trim().orEmpty() }
                        if (fromRecord.isNotBlank()) fromRecord
                        else {
                            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
                            profile.createdAt?.toDate()?.let { fmt.format(it) } ?: fmt.format(java.util.Date())
                        }
                    }
                    val currentIssue = IdCardSignatureStore.loadIssueDateOverride(context, profile.uid)
                        .ifBlank { defaultIssue }
                    com.example.ui.components.IssueDateOverrideDialog(
                        currentIssueDate = currentIssue,
                        defaultIssueDate = defaultIssue,
                        onDismiss = { showIssueDateDialog = false },
                        onSave = { newDate ->
                            if (newDate.isBlank()) {
                                IdCardSignatureStore.clearIssueDateOverride(context, profile.uid)
                            } else {
                                IdCardSignatureStore.saveIssueDateOverride(context, profile.uid, newDate)
                            }
                        }
                    )
                }

                val appsForIdCheck = (myJoinApplicationsState as? UiState.Success)?.data.orEmpty()
                val isOrgMemberForCard = profile.isOrganizationUser(appsForIdCheck, myMemberRecord != null, myVolunteerRecord != null)
                if (showIdCardDialog && isOrgMemberForCard) {
                    val approvedApp = appsForIdCheck.firstOrNull { it.status == "approved" }
                    val officialPos = profile.officialPosition.ifBlank {
                        myMemberRecord?.position?.ifBlank { "" }
                            ?: myVolunteerRecord?.badgeLevel?.ifBlank { "" }
                            ?: ""
                    }
                    val defaultJoinedDate = remember(profile.uid, profile.createdAt, myMemberRecord?.joiningDate, myVolunteerRecord?.joiningDate) {
                        val fromRecord = myMemberRecord?.joiningDate?.trim().orEmpty()
                            .ifBlank { myVolunteerRecord?.joiningDate?.trim().orEmpty() }
                        if (fromRecord.isNotBlank()) fromRecord
                        else {
                            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
                            profile.createdAt?.toDate()?.let { fmt.format(it) } ?: fmt.format(java.util.Date())
                        }
                    }
                    val effectiveIssueDate = IdCardSignatureStore.loadIssueDateOverride(context, profile.uid)
                        .ifBlank { defaultJoinedDate }
                    val effectiveDob = IdCardSignatureStore.loadDateOfBirthOverride(context, profile.uid)
                        .ifBlank { profile.dateOfBirth.ifBlank { myMemberRecord?.dateOfBirth.orEmpty() } }
                    val effectiveAddress = IdCardSignatureStore.loadAddressOverride(context, profile.uid)
                        .ifBlank { profile.address.ifBlank { myMemberRecord?.address.orEmpty().ifBlank { approvedApp?.address.orEmpty() } } }
                    val cardType = when {
                        profile.isAdminOrAbove -> tr("অ্যাডমিন আইডি", "Admin ID")
                        myVolunteerRecord != null || approvedApp?.applyType == "volunteer" -> tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID")
                        else -> tr("সাংগঠনিক সদস্য আইডি", "Org Member ID")
                    }
                    DigitalIdCardDialog(
                        name = profile.name,
                        roleOrPosition = officialPos.ifBlank {
                            if (myVolunteerRecord != null || approvedApp?.applyType == "volunteer") tr("সক্রিয় স্বেচ্ছাসেবক", "Active Volunteer")
                            else tr("কার্যকরী সদস্য", "Active Member")
                        },
                        bloodGroup = profile.bloodGroup,
                        phone = profile.phone,
                        memberCode = profile.uid,
                        photoUrl = profile.photoURL,
                        statusLabel = if (profile.status == "active") tr("সক্রিয়", "Active") else tr("নিষ্ক্রিয়", "Inactive"),
                        extraLine = myVolunteerRecord?.skills?.takeIf { it.isNotBlank() }?.let { "${tr("দক্ষতা", "Skills")}: $it" }
                            ?: approvedApp?.skills?.takeIf { it.isNotBlank() }?.let { "${tr("দক্ষতা", "Skills")}: $it" }.orEmpty(),
                        email = profile.email,
                        dateOfBirth = effectiveDob,
                        address = effectiveAddress,
                        joiningDate = effectiveIssueDate,
                        cardTypeLabel = cardType,
                        orgName = orgConfig.name,
                        orgTagline = orgConfig.tagline,
                        onDismiss = { showIdCardDialog = false }
                    )
                }

                if (showJoinDialog) {
                    JoinApplicationDialog(
                        defaultName = profile.name,
                        defaultPhone = profile.phone,
                        defaultEmail = profile.email,
                        defaultBloodGroup = profile.bloodGroup,
                        defaultAddress = profile.address,
                        onDismiss = { showJoinDialog = false },
                        onSubmit = { nm, ph, em, bg, addr, type, sk, av, reason ->
                            onSubmitJoinApplication(nm, ph, em, bg, addr, type, sk, av, reason) {
                                showJoinDialog = false
                            }
                        }
                    )
                }

                joinAppToDelete?.let { pending ->
                    AlertDialog(
                        onDismissRequest = { joinAppToDelete = null },
                        containerColor = MaterialTheme.colorScheme.surface,
                        title = { Text(tr("আবেদন মুছে ফেলবেন?", "Delete Application?")) },
                        text = {
                            Text(
                                text = tr(
                                    "আপনার অপেক্ষমাণ স্বেচ্ছাসেবক / সদস্য আবেদনটি স্থায়ীভাবে মুছে যাবে।",
                                    "Your pending volunteer/member application will be permanently deleted."
                                ),
                                color = onSurfaceVariant
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val targetId = pending.id
                                    joinAppToDelete = null
                                    onDeleteJoinApplication(targetId)
                                },
                                modifier = Modifier.testTag("confirm_delete_join_app_btn")
                            ) {
                                Text(tr("মুছে ফেলুন", "Delete"), color = errorCol)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { joinAppToDelete = null }) {
                                Text(tr("বাতিল", "Cancel"))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeAndLanguageCard(
    isDarkMode: Boolean,
    currentLanguage: String,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    EmbossedCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                contentDescription = null,
                tint = primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("ডার্ক মোড (Dark Mode)", "Dark Mode"), style = MaterialTheme.typography.titleSmall, color = onSurface)
                Text(
                    if (isDarkMode) tr("ডার্ক থিম চালু আছে", "Dark theme is active")
                    else tr("সাদা/আলো থিম চালু আছে", "Light white theme is active"),
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVariant
                )
            }
            Switch(
                checked = isDarkMode,
                onCheckedChange = onToggleDarkMode,
                modifier = Modifier.testTag("dark_mode_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = primary
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Translate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("অ্যাপের ভাষা", "App Language"), style = MaterialTheme.typography.titleSmall, color = onSurface)
                Text(
                    tr("বাংলা বা ইংরেজি নির্বাচন করুন", "Choose Bengali or English"),
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = currentLanguage == AppPreferences.LANG_BN,
                onClick = { onSelectLanguage(AppPreferences.LANG_BN) },
                label = { Text("বাংলা (Bengali)") },
                modifier = Modifier.weight(1f).testTag("lang_bn_chip")
            )
            FilterChip(
                selected = currentLanguage == AppPreferences.LANG_EN,
                onClick = { onSelectLanguage(AppPreferences.LANG_EN) },
                label = { Text("English") },
                modifier = Modifier.weight(1f).testTag("lang_en_chip")
            )
        }
    }
}

@Composable
private fun NotificationToggleCard(
    notificationsEnabled: Boolean,
    hasSystemPermission: Boolean,
    onToggleNotifications: (Boolean) -> Unit
) {
    val active = notificationsEnabled && hasSystemPermission
    val primary = MaterialTheme.colorScheme.primary
    EmbossedCard(
        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (active) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("নোটিফিকেশন", "Notifications"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = if (active) tr("নতুন বিজ্ঞপ্তি ও অ্যালার্ট চালু আছে", "Real-time alerts are enabled")
                    else tr("বিজ্ঞপ্তি পেতে সুইচটি চালু করুন", "Enable switch to receive alerts"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = active,
                onCheckedChange = onToggleNotifications,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = primary
                )
            )
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    initialDateOfBirth: String,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var phone by remember { mutableStateOf(profile.phone) }
    var photo by remember { mutableStateOf(profile.photoURL) }
    var bloodGroup by remember { mutableStateOf(profile.bloodGroup) }
    var bgExpanded by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(profile.address) }

    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val days = (1..31).map { it.toString().padStart(2, '0') }
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val years = (currentYear downTo 1945).map { it.toString() }
    val parsedDob = com.example.core.parseDateOfBirthParts(initialDateOfBirth)

    var dobSet by remember(initialDateOfBirth) { mutableStateOf(parsedDob != null) }
    var selectedDay by remember(initialDateOfBirth) { mutableStateOf(parsedDob?.first?.takeIf { it in days } ?: "01") }
    var selectedMonth by remember(initialDateOfBirth) { mutableStateOf(parsedDob?.second?.takeIf { it in months } ?: "Jan") }
    var selectedYear by remember(initialDateOfBirth) { mutableStateOf(parsedDob?.third?.takeIf { it in years } ?: "2000") }
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }
    var hasPendingUpload by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val errNameRequired = tr("অনুগ্রহ করে আপনার নাম লিখুন।", "Please enter your name.")
    val errPhotoProcessing = tr("ছবি প্রস্তুত হচ্ছে, কয়েক সেকেন্ড অপেক্ষা করুন।", "Photo is still processing, please wait a moment.")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("প্রোফাইল সম্পাদনা", "Edit Profile"), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text(tr("নাম *", "Name *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("ফোন নম্বর *", "Phone Number *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = bgExpanded, onExpandedChange = { bgExpanded = !bgExpanded }) {
                    OutlinedTextField(
                        value = bloodGroup,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr("রক্তের গ্রুপ", "Blood Group")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bgExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = bgExpanded, onDismissRequest = { bgExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; bgExpanded = false })
                        }
                    }
                }

                Text(
                    text = tr("জন্ম তারিখ (দিন, মাস ও সাল — আইডি কার্ডের জন্য)", "Date of Birth (Day, Month & Year — for ID Card)"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = dayExpanded,
                        onExpandedChange = { dayExpanded = !dayExpanded },
                        modifier = Modifier.weight(0.9f)
                    ) {
                        OutlinedTextField(
                            value = selectedDay,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("দিন", "Day")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dayExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dayExpanded, onDismissRequest = { dayExpanded = false }) {
                            days.forEach { d ->
                                DropdownMenuItem(text = { Text(d) }, onClick = { selectedDay = d; dobSet = true; dayExpanded = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = !monthExpanded },
                        modifier = Modifier.weight(1.05f)
                    ) {
                        OutlinedTextField(
                            value = selectedMonth,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("মাস", "Month")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                            months.forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { selectedMonth = m; dobSet = true; monthExpanded = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = yearExpanded,
                        onExpandedChange = { yearExpanded = !yearExpanded },
                        modifier = Modifier.weight(1.15f)
                    ) {
                        OutlinedTextField(
                            value = selectedYear,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("সাল", "Year")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(yearExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                            years.forEach { y ->
                                DropdownMenuItem(text = { Text(y) }, onClick = { selectedYear = y; dobSet = true; yearExpanded = false })
                            }
                        }
                    }
                }

                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr("ঠিকানা", "Address")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ImagePickerUploadField(
                    label = tr("প্রোফাইল ছবি", "Profile Photo"),
                    imageUrl = photo,
                    onImageUrlChange = { photo = it; validationError = null },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { hasPendingUpload = it }
                )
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
            TextButton(
                enabled = !hasPendingUpload,
                onClick = {
                    when {
                        hasPendingUpload -> validationError = errPhotoProcessing
                        name.isBlank() -> validationError = errNameRequired
                        else -> {
                            val finalDob = if (dobSet) "$selectedDay $selectedMonth $selectedYear" else ""
                            onSave(name, phone, photo, bloodGroup, address, finalDob)
                        }
                    }
                }
            ) { Text(tr("সংরক্ষণ করুন", "Save"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@Composable
private fun AccountSecurityCard(
    email: String,
    hasPasswordLogin: Boolean,
    onOpenChangePassword: () -> Unit,
    onSendPasswordReset: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    EmbossedCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("অ্যাকাউন্ট নিরাপত্তা ও পাসওয়ার্ড", "Account Security & Password"),
                    style = MaterialTheme.typography.titleSmall,
                    color = onSurface
                )
                Text(
                    text = if (hasPasswordLogin) tr(
                        "অ্যাকাউন্ট সুরক্ষিত রাখতে নিয়মিত আপনার পাসওয়ার্ড হালনাগাদ করুন।",
                        "Keep your account secure by updating your password regularly."
                    ) else tr(
                        "আপনার অ্যাকাউন্টটি ইমেইল/সেশন যাচাইকৃত। প্রয়োজনে রিসেট লিংক পাঠিয়ে পাসওয়ার্ড সেট করুন।",
                        "Signed in via linked provider. Send a reset email to set or update password."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (hasPasswordLogin) {
            AnimatedOutlinedButton(
                text = tr("পাসওয়ার্ড পরিবর্তন করুন", "Change Password"),
                onClick = onOpenChangePassword,
                icon = Icons.Outlined.Lock,
                filledTint = true,
                accentColor = primary,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_change_password_btn"
            )
        } else if (email.isNotBlank()) {
            AnimatedOutlinedButton(
                text = tr("পাসওয়ার্ড সেট / রিসেট ইমেইল পাঠান", "Send Set/Reset Password Email"),
                onClick = onSendPasswordReset,
                icon = Icons.Outlined.Lock,
                accentColor = secondary,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_reset_password_btn"
            )
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    userEmail: String,
    onDismiss: () -> Unit,
    onSubmit: (currentPassword: String, newPassword: String, confirmPassword: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSendResetEmail: () -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val errorCol = MaterialTheme.colorScheme.error

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = tr("পাসওয়ার্ড পরিবর্তন করুন", "Change Password"),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (userEmail.isNotBlank()) {
                    Text(
                        text = "${tr("অ্যাকাউন্ট", "Account")}: $userEmail",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary
                    )
                }

                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; feedbackMsg = null },
                    label = { Text(tr("বর্তমান পাসওয়ার্ড *", "Current Password *")) },
                    singleLine = true,
                    enabled = !isSubmitting && !isSuccess,
                    visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showCurrent = !showCurrent }) {
                            Icon(
                                imageVector = if (showCurrent) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle visibility")
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("current_password_input")
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; feedbackMsg = null },
                    label = { Text(tr("নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *", "New Password (min 6 chars) *")) },
                    singleLine = true,
                    enabled = !isSubmitting && !isSuccess,
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showNew = !showNew }) {
                            Icon(
                                imageVector = if (showNew) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle visibility")
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("new_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; feedbackMsg = null },
                    label = { Text(tr("নতুন পাসওয়ার্ড নিশ্চিত করুন *", "Confirm New Password *")) },
                    singleLine = true,
                    enabled = !isSubmitting && !isSuccess,
                    isError = confirmPassword.isNotEmpty() && confirmPassword != newPassword,
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showConfirm = !showConfirm }) {
                            Icon(
                                imageVector = if (showConfirm) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle visibility")
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("confirm_password_input")
                )

                if (confirmPassword.isNotEmpty() && confirmPassword != newPassword) {
                    Text(
                        text = tr("পাসওয়ার্ড দুটি মিলছে না।", "Passwords do not match."),
                        style = MaterialTheme.typography.labelSmall,
                        color = errorCol
                    )
                }

                if (feedbackMsg != null) {
                    Surface(
                        color = (if (isSuccess) primary else errorCol).copy(alpha = 0.12f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedbackMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSuccess) primary else errorCol,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!isSuccess && userEmail.isNotBlank()) {
                    val resetSentMsg = tr(
                        "আপনার ইমেইলে পাসওয়ার্ড রিসেট লিংক পাঠানো হয়েছে।",
                        "Password reset link sent to your email."
                    )
                    TextButton(
                        onClick = {
                            onSendResetEmail()
                            feedbackMsg = resetSentMsg
                        },
                        enabled = !isSubmitting
                    ) {
                        Text(
                            text = tr("বর্তমান পাসওয়ার্ড ভুলে গেছেন? ইমেইলে রিসেট লিংক নিন", "Forgot current password? Send reset email"),
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                }

                if (isSubmitting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("পাসওয়ার্ড পরিবর্তন হচ্ছে...", "Updating password..."), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (isSuccess) {
                TextButton(onClick = onDismiss) {
                    Text(tr("সম্পন্ন", "Done"), color = primary)
                }
            } else {
                TextButton(
                    enabled = !isSubmitting,
                    onClick = {
                        isSubmitting = true
                        feedbackMsg = null
                        onSubmit(currentPassword, newPassword, confirmPassword) { ok, msg ->
                            isSubmitting = false
                            isSuccess = ok
                            feedbackMsg = msg
                        }
                    },
                    modifier = Modifier.testTag("confirm_change_password_btn")
                ) {
                    Text(tr("পরিবর্তন করুন", "Update"), color = primary)
                }
            }
        },
        dismissButton = {
            if (!isSuccess) {
                TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                    Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    )
}
