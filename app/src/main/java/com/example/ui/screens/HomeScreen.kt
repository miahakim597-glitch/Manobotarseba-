package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppConstants
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.BloodRequest
import com.example.data.model.HumanitarianActivity
import com.example.data.model.NoticeItem
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill

import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Verified
import com.example.data.model.OrgMember
import com.example.data.model.Volunteer

@Composable
fun HomeScreen(
    isLoggedIn: Boolean,
    userProfile: UserProfile?,
    bloodRequestsState: UiState<List<BloodRequest>>,
    activitiesState: UiState<List<HumanitarianActivity>>,
    noticesState: UiState<List<NoticeItem>>,
    onOpenLogin: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenBloodDonation: () -> Unit,
    onOpenActivities: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenHelplines: () -> Unit,
    onOpenJoinApply: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    myJoinApplications: List<com.example.data.model.JoinApplication> = emptyList(),
    orgConfig: com.example.data.model.OrganizationConfig = com.example.data.model.OrganizationConfig(),
    isOrgUser: Boolean = false,
    myMemberRecord: OrgMember? = null,
    myVolunteerRecord: Volunteer? = null,
    onOpenOrgPortal: () -> Unit = {},
    onOpenHelpPosts: () -> Unit = {}
) {
    val context = LocalContext.current
    var showHomeIdCardDialog by remember { mutableStateOf(false) }
    val effectiveIsOrgUser = isOrgUser || (userProfile?.isOrganizationUser(myJoinApplications, myMemberRecord != null, myVolunteerRecord != null) == true)
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            EmbossedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        shadowElevation = 4.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.org_logo),
                            contentDescription = stringResource(id = R.string.org_logo_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.padding(3.dp).clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(AppConstants.APP_TITLE, "Manobotar Seba"),
                            style = MaterialTheme.typography.titleLarge,
                            color = onSurface,
                            textAlign = TextAlign.Start
                        )
                        Text(
                            text = tr(orgConfig.name.ifBlank { AppConstants.ORGANIZATION_NAME }, "Cumilla Social Welfare Org."),
                            style = MaterialTheme.typography.titleSmall,
                            color = primary,
                            textAlign = TextAlign.Start
                        )
                        Text(
                            text = tr(orgConfig.tagline.ifBlank { AppConstants.TAGLINE }, "Beside People, For Humanity"),
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }
                if (userProfile != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val officialPos = userProfile.officialPosition.ifBlank {
                        myMemberRecord?.position?.ifBlank { "" }
                            ?: myVolunteerRecord?.badgeLevel?.ifBlank { "" }
                            ?: ""
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("স্বাগতম, ${userProfile.name}", "Welcome, ${userProfile.name}"),
                                style = MaterialTheme.typography.titleMedium,
                                color = onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = officialPos.ifBlank {
                                    if (effectiveIsOrgUser) tr("সংগঠন সদস্য", "Organization Member")
                                    else tr("সেবাগ্রহীতা (সাধারণ ব্যবহারকারী)", "Service Recipient (General User)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (effectiveIsOrgUser) primary else onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = when {
                                userProfile.isSuperAdmin -> tr("সুপার অ্যাডমিন", "Super Admin")
                                userProfile.isAdminOrAbove -> tr("অ্যাডমিন", "Admin")
                                effectiveIsOrgUser -> tr("সংগঠন সদস্য", "Org Member")
                                else -> tr("সেবাগ্রহীতা", "Recipient")
                            },
                            color = if (userProfile.isAdminOrAbove) secondary else primary
                        )
                    }
                    if (effectiveIsOrgUser) {
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedOutlinedButton(
                            text = tr("সংগঠন সদস্য পোর্টাল ও ডিরেক্টরি", "Org Member Portal & Directory"),
                            onClick = onOpenOrgPortal,
                            icon = Icons.Outlined.Groups,
                            accentColor = secondary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_open_org_portal_btn"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedOutlinedButton(
                            text = tr("অফিসিয়াল স্মার্ট আইডি কার্ড দেখুন", "View Official Smart ID Card"),
                            onClick = { showHomeIdCardDialog = true },
                            icon = Icons.Outlined.Badge,
                            accentColor = primary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_view_id_card_btn"
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = secondary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, secondary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = tr("সাধারণ ব্যবহারকারী মোড (সেবাগ্রহীতা)", "General User Mode (Service Recipient)"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = secondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tr(
                                        "সংগঠনের সদস্য বা স্বেচ্ছাসেবক হলে স্মার্ট আইডি কার্ড, সদস্য ডিরেক্টরি, চাঁদার রসিদ ও সাংগঠনিক পোর্টাল পাবেন।",
                                        "Upgrade to an Organization Member or Volunteer to unlock Smart ID Card, Member Directory, Contribution Ledger & Org Portal."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = tr("সংগঠনের সদস্য হতে আবেদন করুন", "Apply to Join Organization"),
                                    onClick = onOpenJoinApply,
                                    icon = Icons.Outlined.PersonAdd,
                                    accentColor = secondary,
                                    filledTint = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "home_upgrade_org_user_btn"
                                )
                            }
                        }
                    }
                    if (userProfile.isAdminOrAbove) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedOutlinedButton(
                            text = tr("অ্যাডমিন প্যানেল পরিচালনা করুন", "Open Admin Panel"),
                            onClick = onOpenAdminPanel,
                            icon = Icons.Outlined.AdminPanelSettings,
                            accentColor = secondary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_open_admin_btn"
                        )
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            Text(
                text = tr("দ্রুত প্রবেশ", "Quick Access"),
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeQuickTile(
                    title = tr("রক্তদান সেবা", "Blood Donation"),
                    subtitle = tr("ডোনার ও অনুরোধ", "Donors & Requests"),
                    icon = Icons.Outlined.Bloodtype,
                    accent = tertiary,
                    onClick = onOpenBloodDonation,
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    title = tr("সেবাসমূহ", "Services"),
                    subtitle = tr("মানবিক সহায়তা", "Humanitarian Aid"),
                    icon = Icons.Outlined.MedicalServices,
                    accent = primary,
                    onClick = onOpenServices,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeQuickTile(
                    title = tr("অভ্যন্তরীণ বার্তা", "Messages"),
                    subtitle = tr("সদস্যদের সাথে চ্যাট", "Chat with members"),
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    accent = secondary,
                    onClick = onOpenMessages,
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    title = tr("আমার প্রোফাইল ও হিসাব", "Profile & Account"),
                    subtitle = tr("তথ্য, চাঁদা ও সেটিংস", "Info, Dues & Settings"),
                    icon = Icons.Outlined.Payments,
                    accent = primary,
                    onClick = onOpenProfile,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeQuickTile(
                    title = tr("জরুরি হেল্পলাইন", "Emergency Helplines"),
                    subtitle = tr("১-ট্যাপে কল করুন", "1-Tap Dial"),
                    icon = Icons.Outlined.SupportAgent,
                    accent = tertiary,
                    onClick = onOpenHelplines,
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    title = if (effectiveIsOrgUser) tr("সংগঠন পোর্টাল", "Org Portal") else tr("স্বেচ্ছাসেবক আবেদন", "Volunteer Apply"),
                    subtitle = if (effectiveIsOrgUser) tr("ডিরেক্টরি ও সদস্য সেবা", "Directory & Portal") else tr("সদস্য / স্বেচ্ছাসেবক ফরম", "Join Application"),
                    icon = if (effectiveIsOrgUser) Icons.Outlined.Verified else Icons.Outlined.PersonAdd,
                    accent = secondary,
                    onClick = { if (effectiveIsOrgUser) onOpenOrgPortal() else onOpenJoinApply() },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            EmbossedCard(
                onClick = onOpenHelpPosts,
                containerColor = primary.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = tr("সহায়তার ছবি পোস্ট", "Help Photo Posts"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("সহায়তার ছবি পোস্ট করুন ও দেখুন", "Post & Browse Help Photos"),
                            style = MaterialTheme.typography.titleSmall,
                            color = onSurface
                        )
                        Text(
                            text = tr(
                                "ছবি, সমস্যা ও নম্বর দিন—সবাই দেখে সরাসরি কল করে সাহায্য করতে পারবে",
                                "Share a photo, problem & phone number so others can call and help"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Active Blood Requests (Real Firestore Data Only)
        item {
            SectionHeaderRow(
                title = tr("জরুরি রক্তের অনুরোধ", "Urgent Blood Requests"),
                actionLabel = tr("সব দেখুন", "View All"),
                onAction = onOpenBloodDonation
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!isLoggedIn) {
                BengaliEmptyState(
                    icon = Icons.Outlined.Bloodtype,
                    title = tr("সদস্য হলে জরুরি রক্তের অনুরোধ দেখুন", "Sign in to View Blood Requests"),
                    subtitle = tr(
                        "রক্তদাতার তালিকা ও জরুরি রক্তের অনুরোধ দেখতে বা যোগ করতে লগইন অথবা নিবন্ধন করুন।",
                        "Sign in or register to view blood donors and emergency blood requests."
                    ),
                    actionLabel = tr("লগইন / নিবন্ধন করুন", "Sign In / Register"),
                    onAction = onOpenLogin
                )
            } else when (bloodRequestsState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                    CircularProgressIndicator(color = tertiary, modifier = Modifier.size(24.dp))
                }
                is UiState.Error -> Text(bloodRequestsState.message, color = tertiary, style = MaterialTheme.typography.bodySmall)
                is UiState.Success -> {
                    val openRequests = bloodRequestsState.data.filter { it.status == "open" }.take(3)
                    if (openRequests.isEmpty()) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Bloodtype,
                            title = tr("বর্তমানে কোনো রক্তের অনুরোধ নেই", "No Open Blood Requests"),
                            subtitle = tr("রক্তের প্রয়োজন হলে রক্তদান বিভাগ থেকে নতুন অনুরোধ যোগ করুন।", "Add a request from Blood Donation section if needed.")
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            openRequests.forEach { req ->
                                EmbossedCard(onClick = onOpenBloodDonation) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${req.patientName} (${req.bloodGroup})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(label = req.bloodGroup, color = tertiary)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr("${req.hospital}, ${req.location} • ${req.units} ব্যাগ", "${req.hospital}, ${req.location} • ${req.units} bag(s)"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { QrAndPdfGenerator.shareBloodRequestText(context, req) }
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = tr("শেয়ার করুন", "Share"), tint = secondary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Latest Notices
        item {
            SectionHeaderRow(
                title = tr("সাম্প্রতিক নোটিশ ও ইভেন্ট", "Recent Notices & Events"),
                actionLabel = tr("সব দেখুন", "View All"),
                onAction = onOpenNotices
            )
            Spacer(modifier = Modifier.height(8.dp))
            when (noticesState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                    CircularProgressIndicator(color = primary, modifier = Modifier.size(24.dp))
                }
                is UiState.Error -> Text(noticesState.message, color = tertiary, style = MaterialTheme.typography.bodySmall)
                is UiState.Success -> {
                    val latest = noticesState.data.take(3)
                    if (latest.isEmpty()) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Campaign,
                            title = tr("এখনো কোনো নোটিশ প্রকাশিত হয়নি", "No Notices Published Yet"),
                            subtitle = tr("সংগঠনের নতুন নোটিশ, মিটিং বা ইভেন্ট এখানে দেখা যাবে।", "Organization notices, meetings, and events will appear here.")
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            latest.forEach { notice ->
                                EmbossedCard(onClick = onOpenNotices) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = notice.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusPill(
                                            label = noticeTypeLabel(notice.type),
                                            color = secondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = notice.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Latest Activities
        item {
            SectionHeaderRow(
                title = tr("মানবিক কার্যক্রম", "Humanitarian Activities"),
                actionLabel = tr("সব দেখুন", "View All"),
                onAction = onOpenActivities
            )
            Spacer(modifier = Modifier.height(8.dp))
            when (activitiesState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                    CircularProgressIndicator(color = primary, modifier = Modifier.size(24.dp))
                }
                is UiState.Error -> Text(activitiesState.message, color = tertiary, style = MaterialTheme.typography.bodySmall)
                is UiState.Success -> {
                    val latest = activitiesState.data.take(2)
                    if (latest.isEmpty()) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.VolunteerActivism,
                            title = tr("এখনো কোনো কার্যক্রম যুক্ত হয়নি", "No Activities Added Yet"),
                            subtitle = tr("চলমান ও সম্পন্ন মানবিক কার্যক্রমসমূহ এখানে প্রদর্শিত হবে।", "Ongoing and completed humanitarian work will appear here.")
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            latest.forEach { act ->
                                EmbossedCard(onClick = onOpenActivities) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = act.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusPill(
                                            label = if (act.status == "completed") tr("সম্পন্ন", "Completed") else tr("চলমান", "Ongoing"),
                                            color = if (act.status == "completed") primary else secondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${act.location} • ${act.date}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHomeIdCardDialog && userProfile != null && effectiveIsOrgUser) {
        val approvedApp = myJoinApplications.firstOrNull { it.status == "approved" }
        val defaultJoinedDate = remember(userProfile.uid, userProfile.createdAt, myMemberRecord?.joiningDate, myVolunteerRecord?.joiningDate) {
            val fromRecord = myMemberRecord?.joiningDate?.trim().orEmpty()
                .ifBlank { myVolunteerRecord?.joiningDate?.trim().orEmpty() }
            if (fromRecord.isNotBlank()) fromRecord
            else {
                val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
                userProfile.createdAt?.toDate()?.let { fmt.format(it) } ?: fmt.format(java.util.Date())
            }
        }
        val cardType = when {
            userProfile.isAdminOrAbove -> tr("অ্যাডমিন আইডি", "Admin ID")
            myVolunteerRecord != null || approvedApp?.applyType == "volunteer" -> tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID")
            else -> tr("সাংগঠনিক সদস্য আইডি", "Org Member ID")
        }
        val effectiveDob = com.example.core.IdCardSignatureStore
            .loadDateOfBirthOverride(context, userProfile.uid)
            .ifBlank { userProfile.dateOfBirth.ifBlank { myMemberRecord?.dateOfBirth.orEmpty() } }
        val effectiveAddress = com.example.core.IdCardSignatureStore
            .loadAddressOverride(context, userProfile.uid)
            .ifBlank { userProfile.address.ifBlank { myMemberRecord?.address.orEmpty().ifBlank { approvedApp?.address.orEmpty() } } }
        val effectiveIssueDate = com.example.core.IdCardSignatureStore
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
            onDismiss = { showHomeIdCardDialog = false }
        )
    }
}

@Composable
private fun HomeQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmbossedCard(
        modifier = modifier,
        onClick = onClick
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

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(onClick = onAction) {
            Text(text = actionLabel, color = MaterialTheme.colorScheme.primary)
        }
    }
}

fun noticeTypeLabel(type: String): String = when (type) {
    "announcement" -> "ঘোষণা"
    "meeting" -> "মিটিং"
    "event" -> "ইভেন্ট"
    "activity_update" -> "কার্যক্রম আপডেট"
    else -> "নোটিশ"
}
