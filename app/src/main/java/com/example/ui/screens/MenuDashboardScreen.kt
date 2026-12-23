package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppConstants
import com.example.core.AppPreferences
import com.example.core.IdCardSignatureStore
import com.example.core.tr
import com.example.data.model.JoinApplication
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MenuDashboardScreen(
    isLoggedIn: Boolean,
    userProfile: UserProfile?,
    orgConfig: OrganizationConfig,
    isOrgUser: Boolean,
    myJoinApplications: List<JoinApplication>,
    myMemberRecord: OrgMember?,
    myVolunteerRecord: Volunteer?,
    openHelpPostsCount: Int,
    unreadNotificationsCount: Int,
    notificationsEnabled: Boolean,
    hasSystemPermission: Boolean,
    hasEmailPasswordProvider: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onChangePassword: (String, String, String, (Boolean, String) -> Unit) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenHelpPosts: () -> Unit,
    onOpenBloodDonation: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenHelplines: () -> Unit,
    onOpenActivities: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOrgPortal: () -> Unit,
    onOpenJoinApply: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val isDarkMode by AppPreferences.isDarkMode.collectAsStateWithLifecycle()
    val appLanguage by AppPreferences.language.collectAsStateWithLifecycle()
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showIdCardDialog by remember { mutableStateOf(false) }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen Header
        item {
            Column {
                Text(
                    text = tr("মেনু ড্যাশবোর্ড", "Menu Dashboard"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = onSurface
                )
                Text(
                    text = tr(
                        "সকল সেবা, কমিউনিটি ফিচার ও প্রোফাইল সেটিংস এক জায়গায়",
                        "All features, community tools & account settings in one place"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVariant
                )
            }
        }

        // Top Profile Summary Card (or Guest Sign-In Card)
        item {
            if (isLoggedIn && userProfile != null) {
                val officialPos = userProfile.officialPosition.ifBlank {
                    myMemberRecord?.position?.ifBlank { "" }
                        ?: myVolunteerRecord?.badgeLevel?.ifBlank { "" }
                        ?: ""
                }
                EmbossedCard(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_profile_summary_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (userProfile.photoURL.isNotBlank()) {
                            AsyncImage(
                                model = userProfile.photoURL,
                                contentDescription = userProfile.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = officialPos.ifBlank {
                                    if (isOrgUser) tr("সংগঠন সদস্য", "Organization Member")
                                    else tr("সাধারণ ব্যবহারকারী (সেবাগ্রহীতা)", "General User (Recipient)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOrgUser) primary else onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (userProfile.email.isNotBlank()) {
                                Text(
                                    text = userProfile.email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            StatusPill(
                                label = when {
                                    userProfile.isSuperAdmin -> tr("সুপার অ্যাডমিন", "Super Admin")
                                    userProfile.isAdminOrAbove -> tr("অ্যাডমিন", "Admin")
                                    isOrgUser -> tr("সদস্য", "Member")
                                    else -> tr("সাধারণ", "General")
                                },
                                color = if (userProfile.isAdminOrAbove) secondary else primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = tr("প্রোফাইল", "Profile"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = tr("প্রোফাইলে যান", "Open profile"),
                                    tint = primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                EmbossedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.org_logo),
                                contentDescription = stringResource(id = R.string.org_logo_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.padding(2.dp).clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("অ্যাকাউন্টে প্রবেশ করুন", "Sign In to Your Account"),
                                style = MaterialTheme.typography.titleMedium,
                                color = onSurface
                            )
                            Text(
                                text = tr(
                                    "পোস্ট করতে, রক্তদাতা দেখতে ও সব সুবিধা পেতে লগইন করুন।",
                                    "Sign in to post help photos, view blood donors & access all tools."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedOutlinedButton(
                            text = tr("লগইন", "Sign In"),
                            onClick = onOpenLogin,
                            icon = Icons.AutoMirrored.Outlined.Login,
                            accentColor = primary,
                            modifier = Modifier.weight(1f),
                            testTag = "menu_login_btn"
                        )
                        AnimatedOutlinedButton(
                            text = tr("নিবন্ধন", "Register"),
                            onClick = onOpenRegister,
                            icon = Icons.Outlined.PersonAdd,
                            accentColor = secondary,
                            filledTint = true,
                            modifier = Modifier.weight(1f),
                            testTag = "menu_register_btn"
                        )
                    }
                }
            }
        }

        // Featured Community Help Posts Card
        item {
            EmbossedCard(
                onClick = onOpenHelpPosts,
                containerColor = primary.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_help_posts_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = tr("সহায়তার ছবি পোস্ট", "Help Photo Posts"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tr("সহায়তার ছবি পোস্ট", "Help Photo Posts"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (openHelpPostsCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                StatusPill(
                                    label = tr("$openHelpPostsCount টি চলমান", "$openHelpPostsCount open"),
                                    color = primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tr(
                                "ছবি ও নম্বর দিয়ে সাহায্যের পোস্ট করুন অথবা অন্যদের পোস্ট দেখে কল করুন",
                                "Post a photo & phone number for help, or view & call to support others"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = primary
                    )
                }
            }
        }

        // Section: Features Grid
        item {
            MenuSectionTitle(
                icon = Icons.Outlined.VolunteerActivism,
                title = tr("অ্যাপের সকল ফিচার", "All App Features"),
                accent = primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuFeatureTile(
                    title = tr("রক্তদান সেবা", "Blood Donation"),
                    subtitle = tr("ডোনার ও জরুরি অনুরোধ", "Donors & Requests"),
                    icon = Icons.Outlined.Bloodtype,
                    accent = tertiary,
                    onClick = onOpenBloodDonation,
                    testTag = "menu_tile_blood",
                    modifier = Modifier.weight(1f)
                )
                MenuFeatureTile(
                    title = tr("মানবিক সেবা", "Services"),
                    subtitle = tr("সহায়তার আবেদন", "Request Aid"),
                    icon = Icons.Outlined.MedicalServices,
                    accent = primary,
                    onClick = onOpenServices,
                    testTag = "menu_tile_services",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuFeatureTile(
                    title = tr("জরুরি হেল্পলাইন", "Helplines"),
                    subtitle = tr("১-ট্যাপে কল", "1-Tap Call"),
                    icon = Icons.Outlined.SupportAgent,
                    accent = tertiary,
                    onClick = onOpenHelplines,
                    testTag = "menu_tile_helplines",
                    modifier = Modifier.weight(1f)
                )
                MenuFeatureTile(
                    title = tr("কার্যক্রমসমূহ", "Activities"),
                    subtitle = tr("সংগঠনের কাজ", "Field Work"),
                    icon = Icons.Outlined.VolunteerActivism,
                    accent = primary,
                    onClick = onOpenActivities,
                    testTag = "menu_tile_activities",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuFeatureTile(
                    title = tr("নোটিশ বোর্ড", "Notices"),
                    subtitle = tr("ঘোষণা ও ইভেন্ট", "Updates & Events"),
                    icon = Icons.Outlined.Campaign,
                    accent = secondary,
                    onClick = onOpenNotices,
                    testTag = "menu_tile_notices",
                    modifier = Modifier.weight(1f)
                )
                MenuFeatureTile(
                    title = tr("অভ্যন্তরীণ বার্তা", "Messages"),
                    subtitle = tr("সদস্য চ্যাট", "Member Chat"),
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    accent = secondary,
                    onClick = onOpenMessages,
                    testTag = "menu_tile_messages",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuFeatureTile(
                    title = tr("বিজ্ঞপ্তি ও ইতিহাস", "Notifications"),
                    subtitle = if (unreadNotificationsCount > 0) tr("$unreadNotificationsCount টি নতুন", "$unreadNotificationsCount unread")
                    else tr("সকল অ্যালার্ট দেখুন", "View Alert History"),
                    icon = Icons.Outlined.Notifications,
                    accent = primary,
                    onClick = onOpenNotifications,
                    badge = if (unreadNotificationsCount > 0) unreadNotificationsCount.toString() else null,
                    testTag = "menu_tile_notifications",
                    modifier = Modifier.weight(1f)
                )
                if (isOrgUser && userProfile != null) {
                    MenuFeatureTile(
                        title = tr("স্মার্ট আইডি কার্ড", "Smart ID Card"),
                        subtitle = tr("QR ও PDF ডাউনলোড", "QR & PDF Export"),
                        icon = Icons.Outlined.Badge,
                        accent = secondary,
                        onClick = { showIdCardDialog = true },
                        testTag = "menu_tile_id_card",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    MenuFeatureTile(
                        title = tr("সদস্য / স্বেচ্ছাসেবক", "Join Org"),
                        subtitle = tr("আবেদন ফরম", "Apply Now"),
                        icon = Icons.Outlined.PersonAdd,
                        accent = secondary,
                        onClick = onOpenJoinApply,
                        testTag = "menu_tile_join",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Organization & Admin quick entries
        if (isOrgUser || userProfile?.isAdminOrAbove == true) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isOrgUser) {
                        AnimatedOutlinedButton(
                            text = tr("সংগঠন সদস্য পোর্টাল ও ডিরেক্টরি", "Org Member Portal & Directory"),
                            onClick = onOpenOrgPortal,
                            icon = Icons.Outlined.Groups,
                            accentColor = secondary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "menu_open_org_portal_btn"
                        )
                    }
                    if (userProfile?.isAdminOrAbove == true) {
                        AnimatedOutlinedButton(
                            text = tr("অ্যাডমিন প্যানেল পরিচালনা করুন", "Open Admin Panel"),
                            onClick = onOpenAdminPanel,
                            icon = Icons.Outlined.AdminPanelSettings,
                            accentColor = primary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "menu_open_admin_btn"
                        )
                    }
                }
            }
        }

        // Section: Profile & App Settings (Moved from ProfileScreen into Menu)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            MenuSectionTitle(
                icon = Icons.Outlined.Settings,
                title = tr("প্রোফাইল ও অ্যাপ সেটিংস", "Profile & App Settings"),
                accent = secondary
            )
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

        if (isLoggedIn && userProfile != null) {
            item {
                AccountSecurityCard(
                    email = userProfile.email,
                    hasPasswordLogin = hasEmailPasswordProvider,
                    onOpenChangePassword = { showChangePasswordDialog = true },
                    onSendPasswordReset = {
                        if (userProfile.email.isNotBlank()) {
                            onSendPasswordReset(userProfile.email)
                        }
                    }
                )
            }

            item {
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

        // Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${tr(AppConstants.APP_TITLE, "Manobotar Seba")} • ${orgConfig.name.ifBlank { AppConstants.ORGANIZATION_NAME }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = onSurfaceVariant
                )
                Text(
                    text = orgConfig.tagline.ifBlank { AppConstants.TAGLINE },
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }

    if (showChangePasswordDialog && userProfile != null) {
        ChangePasswordDialog(
            userEmail = userProfile.email,
            onDismiss = { showChangePasswordDialog = false },
            onSubmit = onChangePassword,
            onSendResetEmail = {
                if (userProfile.email.isNotBlank()) {
                    onSendPasswordReset(userProfile.email)
                }
            }
        )
    }

    if (showIdCardDialog && userProfile != null && isOrgUser) {
        val approvedApp = myJoinApplications.firstOrNull { it.status == "approved" }
        val defaultJoinedDate = remember(userProfile.uid, userProfile.createdAt, myMemberRecord?.joiningDate, myVolunteerRecord?.joiningDate) {
            val fromRecord = myMemberRecord?.joiningDate?.trim().orEmpty()
                .ifBlank { myVolunteerRecord?.joiningDate?.trim().orEmpty() }
            if (fromRecord.isNotBlank()) fromRecord
            else {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                userProfile.createdAt?.toDate()?.let { fmt.format(it) } ?: fmt.format(Date())
            }
        }
        val cardType = when {
            userProfile.isAdminOrAbove -> tr("অ্যাডমিন আইডি", "Admin ID")
            myVolunteerRecord != null || approvedApp?.applyType == "volunteer" -> tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID")
            else -> tr("সাংগঠনিক সদস্য আইডি", "Org Member ID")
        }
        val effectiveDob = IdCardSignatureStore
            .loadDateOfBirthOverride(context, userProfile.uid)
            .ifBlank { userProfile.dateOfBirth.ifBlank { myMemberRecord?.dateOfBirth.orEmpty() } }
        val effectiveAddress = IdCardSignatureStore
            .loadAddressOverride(context, userProfile.uid)
            .ifBlank { userProfile.address.ifBlank { myMemberRecord?.address.orEmpty().ifBlank { approvedApp?.address.orEmpty() } } }
        val effectiveIssueDate = IdCardSignatureStore
            .loadIssueDateOverride(context, userProfile.uid)
            .ifBlank { defaultJoinedDate }
        DigitalIdCardDialog(
            name = userProfile.name,
            roleOrPosition = userProfile.officialPosition.ifBlank {
                myMemberRecord?.position?.ifBlank { "" }
                    ?: myVolunteerRecord?.badgeLevel?.ifBlank { "" }
                    ?: if (approvedApp?.applyType == "volunteer") tr("সক্রিয় স্বেচ্ছাসেবক", "Active Volunteer")
                    else tr("কার্যকরী সদস্য", "Active Member")
            },
            bloodGroup = userProfile.bloodGroup,
            phone = userProfile.phone,
            memberCode = userProfile.uid,
            photoUrl = userProfile.photoURL,
            statusLabel = if (userProfile.status == "active") tr("সক্রিয়", "Active") else tr("নিষ্ক্রিয়", "Inactive"),
            extraLine = myVolunteerRecord?.skills?.takeIf { it.isNotBlank() }?.let { "${tr("দক্ষতা", "Skills")}: $it" }
                ?: approvedApp?.skills?.takeIf { it.isNotBlank() }?.let { "${tr("দক্ষতা", "Skills")}: $it" }.orEmpty(),
            email = userProfile.email,
            dateOfBirth = effectiveDob,
            address = effectiveAddress,
            joiningDate = effectiveIssueDate,
            cardTypeLabel = cardType,
            orgName = orgConfig.name,
            orgTagline = orgConfig.tagline,
            onDismiss = { showIdCardDialog = false }
        )
    }
}

@Composable
private fun MenuSectionTitle(
    icon: ImageVector,
    title: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MenuFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    EmbossedCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (!badge.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
