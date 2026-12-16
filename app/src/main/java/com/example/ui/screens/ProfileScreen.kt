package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.AppConstants
import com.example.core.AppPreferences
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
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
    onUpdateProfile: (String, String, String, String, String, () -> Unit) -> Unit,
    onSubmitJoinApplication: (String, String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onRetryProfile: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val isDarkMode by AppPreferences.isDarkMode.collectAsStateWithLifecycle()
    val appLanguage by AppPreferences.language.collectAsStateWithLifecycle()

    var showEditDialog by remember { mutableStateOf(false) }
    var showIdCardDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }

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
                        val officialPos = profile.officialPosition
                        val canAccessIdCard = profile.canAccessOfficialIdCard(apps)
                        EmbossedCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (profile.photoURL.isNotBlank()) {
                                    AsyncImage(
                                        model = profile.photoURL,
                                        contentDescription = profile.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(68.dp).clip(CircleShape)
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(68.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Person, contentDescription = null, tint = primary, modifier = Modifier.size(32.dp))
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
                            Spacer(modifier = Modifier.height(12.dp))
                            ProfileDetailRow(tr("ইমেইল", "Email"), profile.email)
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
                        val canAccessIdCard = profile.canAccessOfficialIdCard(apps)
                        EmbossedCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("স্বেচ্ছাসেবক / সাংগঠনিক সদস্য আবেদন", "Volunteer / Member Application"), style = MaterialTheme.typography.titleSmall, color = onSurface)
                                    Text(
                                        when {
                                            canAccessIdCard -> tr(
                                                "আপনার পদবী ও নতুন স্মার্ট অফিসিয়াল আইডি কার্ড সক্রিয় আছে।",
                                                "Your designation and new Smart Official ID Card are active."
                                            )
                                            hasPendingApp -> tr(
                                                "আপনার আবেদন অ্যাডমিন প্যানেলে যাচাইয়ের জন্য পাঠানো হয়েছে। অনুমোদনের পর স্মার্ট আইডি কার্ড পাবেন।",
                                                "Your application is sent to Admin Panel for review. Smart ID card unlocks after approval."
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
                            Spacer(modifier = Modifier.height(10.dp))
                            if (canAccessIdCard) {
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
                            AnimatedOutlinedButton(
                                text = if (hasPendingApp) tr("আবেদন পুনরায় জমা দিন / আপডেট করুন", "Submit Another Application")
                                else tr("স্বেচ্ছাসেবক / সদস্য হওয়ার আবেদন করুন", "Apply to Join as Volunteer / Member"),
                                onClick = { showJoinDialog = true },
                                icon = Icons.Outlined.PersonAdd,
                                accentColor = secondary,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "profile_apply_join_btn"
                            )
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
                    EditProfileDialog(
                        profile = profile,
                        orgConfig = orgConfig,
                        onDismiss = { showEditDialog = false },
                        onSave = { name, phone, photo, bg, addr ->
                            onUpdateProfile(name, phone, photo, bg, addr) {
                                showEditDialog = false
                            }
                        }
                    )
                }

                val appsForIdCheck = (myJoinApplicationsState as? UiState.Success)?.data.orEmpty()
                if (showIdCardDialog && profile.canAccessOfficialIdCard(appsForIdCheck)) {
                    val approvedApp = appsForIdCheck.firstOrNull { it.status == "approved" }
                    val officialPos = profile.officialPosition
                    val joinedDate = remember(profile.createdAt) {
                        profile.createdAt?.toDate()?.let { d ->
                            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(d)
                        }.orEmpty()
                    }
                    val cardType = when {
                        profile.isAdminOrAbove -> tr("অ্যাডমিন আইডি", "Admin ID")
                        approvedApp?.applyType == "volunteer" -> tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID")
                        else -> tr("সাংগঠনিক সদস্য আইডি", "Org Member ID")
                    }
                    DigitalIdCardDialog(
                        name = profile.name,
                        roleOrPosition = officialPos.ifBlank {
                            if (approvedApp?.applyType == "volunteer") tr("সক্রিয় স্বেচ্ছাসেবক", "Active Volunteer")
                            else tr("কার্যকরী সদস্য", "Active Member")
                        },
                        bloodGroup = profile.bloodGroup,
                        phone = profile.phone,
                        memberCode = profile.uid,
                        photoUrl = profile.photoURL,
                        statusLabel = if (profile.status == "active") tr("সক্রিয়", "Active") else tr("নিষ্ক্রিয়", "Inactive"),
                        extraLine = approvedApp?.skills?.takeIf { it.isNotBlank() }?.let { "${tr("দক্ষতা", "Skills")}: $it" }.orEmpty(),
                        email = profile.email,
                        address = profile.address.ifBlank { approvedApp?.address.orEmpty() },
                        joiningDate = joinedDate,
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
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var phone by remember { mutableStateOf(profile.phone) }
    var photo by remember { mutableStateOf(profile.photoURL) }
    var bloodGroup by remember { mutableStateOf(profile.bloodGroup) }
    var bgExpanded by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(profile.address) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("প্রোফাইল সম্পাদনা", "Edit Profile"), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("নাম *", "Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr("ঠিকানা", "Address")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ImagePickerUploadField(
                    label = tr("প্রোফাইল ছবি", "Profile Photo"),
                    imageUrl = photo,
                    onImageUrlChange = { photo = it },
                    orgConfig = orgConfig
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onSave(name, phone, photo, bloodGroup, address)
            }) { Text(tr("সংরক্ষণ করুন", "Save"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
