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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppConstants
import com.example.core.IdCardSignatureStore
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.JoinApplication
import com.example.data.model.MemberContribution
import com.example.data.model.MemberDirectoryEntry
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrgMemberHubScreen(
    profile: UserProfile,
    orgConfig: OrganizationConfig,
    memberDirectoryState: UiState<List<MemberDirectoryEntry>>,
    myContributionsState: UiState<List<MemberContribution>>,
    myJoinApplications: List<JoinApplication>,
    myMemberRecord: OrgMember?,
    myVolunteerRecord: Volunteer?,
    onStartChatWith: (MemberDirectoryEntry) -> Unit,
    onOpenServices: () -> Unit,
    onOpenBloodDonation: () -> Unit,
    onOpenActivities: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Portal & ID, 1 = Directory, 2 = Contributions
    var directoryQuery by remember { mutableStateOf("") }
    var showIdCardDialog by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val approvedApp = remember(myJoinApplications) { myJoinApplications.firstOrNull { it.status == "approved" } }
    val effectivePosition = profile.officialPosition.ifBlank {
        myMemberRecord?.position?.ifBlank { "" }
            ?: myVolunteerRecord?.badgeLevel?.ifBlank { "" }
            ?: if (approvedApp?.applyType == "volunteer") tr("সক্রিয় স্বেচ্ছাসেবক", "Active Volunteer")
            else tr("কার্যকরী সদস্য", "Active Member")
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tr("সংগঠন সদস্য পোর্টাল", "Organization Member Portal"), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = orgConfig.name.ifBlank { AppConstants.ORGANIZATION_NAME },
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("ফিরে যান", "Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedOutlinedButton(
                    text = tr("পরিচিতি ও সেবা", "Overview"),
                    onClick = { selectedTab = 0 },
                    filledTint = selectedTab == 0,
                    accentColor = if (selectedTab == 0) primary else onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    testTag = "org_portal_tab_overview"
                )
                AnimatedOutlinedButton(
                    text = tr("সদস্য ডিরেক্টরি", "Directory"),
                    onClick = { selectedTab = 1 },
                    filledTint = selectedTab == 1,
                    accentColor = if (selectedTab == 1) secondary else onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    testTag = "org_portal_tab_directory"
                )
                AnimatedOutlinedButton(
                    text = tr("চাঁদা ও রসিদ", "Dues"),
                    onClick = { selectedTab = 2 },
                    filledTint = selectedTab == 2,
                    accentColor = if (selectedTab == 2) primary else onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    testTag = "org_portal_tab_contributions"
                )
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        EmbossedCard(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (profile.photoURL.isNotBlank()) {
                                    AsyncImage(
                                        model = profile.photoURL,
                                        contentDescription = profile.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(56.dp).clip(CircleShape)
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(56.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, primary)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = primary, modifier = Modifier.size(28.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = onSurface)
                                    Text(effectivePosition, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = primary)
                                    Text(
                                        text = "${tr("যোগদান", "Joined")}: $defaultJoinedDate • ${tr("রক্ত", "Blood")}: ${profile.bloodGroup.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = when {
                                        profile.isSuperAdmin -> tr("সুপার অ্যাডমিন", "Super Admin")
                                        profile.isAdminOrAbove -> tr("অ্যাডমিন", "Admin")
                                        else -> tr("সদস্য ✓", "Org ✓")
                                    },
                                    color = if (profile.isAdminOrAbove) secondary else primary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            AnimatedOutlinedButton(
                                text = tr("অফিসিয়াল স্মার্ট আইডি কার্ড দেখুন", "View Official Smart ID Card"),
                                onClick = { showIdCardDialog = true },
                                icon = Icons.Outlined.Badge,
                                filledTint = true,
                                accentColor = primary,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "org_portal_id_card_btn"
                            )
                            if (profile.isAdminOrAbove) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = tr("অ্যাডমিন প্যানেল খুলুন", "Open Admin Panel"),
                                    onClick = onOpenAdminPanel,
                                    icon = Icons.Outlined.AdminPanelSettings,
                                    filledTint = true,
                                    accentColor = secondary,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "org_portal_admin_btn"
                                )
                            }
                        }
                    }

                    if (myVolunteerRecord != null) {
                        item {
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("স্বেচ্ছাসেবী কার্যক্রমের সারসংক্ষেপ", "Volunteer Activity Summary"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = onSurface
                                    )
                                    StatusPill(
                                        label = myVolunteerRecord.badgeLevel.ifBlank { tr("সক্রিয়", "Active") },
                                        color = secondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = primary.copy(alpha = 0.08f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(tr("অংশগ্রহণকৃত কার্যক্রম", "Events"), style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                            Text("${myVolunteerRecord.eventsParticipated}টি", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primary)
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = secondary.copy(alpha = 0.08f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(tr("মোট স্বেচ্ছাশ্রম", "Hours"), style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                            Text("${myVolunteerRecord.totalHours} ঘণ্টা", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = secondary)
                                        }
                                    }
                                }
                                if (myVolunteerRecord.skills.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("${tr("দক্ষতা", "Skills")}: ${myVolunteerRecord.skills}", style = MaterialTheme.typography.bodySmall, color = onSurfaceVariant)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = tr("সংগঠনের দ্রুত বিভাগসমূহ", "Organization Tools"),
                            style = MaterialTheme.typography.titleMedium,
                            color = onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedOutlinedButton(
                                text = tr("মানবিক কার্যক্রম", "Activities"),
                                onClick = onOpenActivities,
                                icon = Icons.Outlined.VolunteerActivism,
                                accentColor = primary,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedOutlinedButton(
                                text = tr("নোটিশ বোর্ড", "Notices"),
                                onClick = onOpenNotices,
                                icon = Icons.Outlined.Campaign,
                                accentColor = secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedOutlinedButton(
                                text = tr("সেবাসমূহ", "Services"),
                                onClick = onOpenServices,
                                icon = Icons.Outlined.MedicalServices,
                                accentColor = primary,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedOutlinedButton(
                                text = tr("রক্তদান সেবা", "Blood"),
                                onClick = onOpenBloodDonation,
                                icon = Icons.Outlined.Bloodtype,
                                accentColor = tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                1 -> {
                    val entries = (memberDirectoryState as? UiState.Success)?.data.orEmpty()
                        .filter { it.status == AppConstants.STATUS_ACTIVE }
                    val filtered = entries.filter {
                        directoryQuery.isBlank() ||
                            it.name.contains(directoryQuery, ignoreCase = true) ||
                            it.position.contains(directoryQuery, ignoreCase = true)
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = directoryQuery,
                            onValueChange = { directoryQuery = it },
                            label = { Text(tr("নাম বা পদবী দিয়ে সদস্য খুঁজুন", "Search member by name or position")) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        when (memberDirectoryState) {
                            is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                                CircularProgressIndicator(color = primary)
                            }
                            is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                                Text(memberDirectoryState.message, color = errorCol)
                            }
                            is UiState.Success -> {
                                if (filtered.isEmpty()) {
                                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                                        item {
                                            BengaliEmptyState(
                                                icon = Icons.Outlined.Groups,
                                                title = tr("কোনো সদস্য পাওয়া যায়নি", "No Members Found"),
                                                subtitle = tr("সংগঠনের নিবন্ধিত সক্রিয় সদস্যরা এখানে প্রদর্শিত হবেন।", "Active registered members appear here.")
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(filtered, key = { it.uid }) { entry ->
                                            EmbossedCard {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (entry.photoURL.isNotBlank()) {
                                                        AsyncImage(
                                                            model = entry.photoURL,
                                                            contentDescription = entry.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                                        )
                                                    } else {
                                                        Surface(
                                                            modifier = Modifier.size(44.dp),
                                                            shape = CircleShape,
                                                            color = MaterialTheme.colorScheme.primaryContainer
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(Icons.Outlined.Person, contentDescription = null, tint = primary)
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = entry.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        val badgeLabel = when {
                                                            entry.uid == AppConstants.SUPER_ADMIN_UID -> tr("সুপার অ্যাডমিন", "Super Admin")
                                                            entry.role == AppConstants.ROLE_ADMIN -> entry.position.ifBlank { tr("অ্যাডমিন", "Admin") }
                                                            entry.position.isNotBlank() && entry.position != "সাধারণ সদস্য" -> entry.position
                                                            else -> tr("নিবন্ধিত সদস্য", "Registered Member")
                                                        }
                                                        Text(
                                                            text = badgeLabel,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (entry.position.isNotBlank() || entry.role != AppConstants.ROLE_MEMBER) primary else onSurfaceVariant
                                                        )
                                                    }
                                                    if (entry.uid != profile.uid) {
                                                        IconButton(
                                                            onClick = { onStartChatWith(entry) },
                                                            modifier = Modifier.testTag("dir_chat_${entry.uid}")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Outlined.Chat,
                                                                contentDescription = tr("বার্তা পাঠান", "Send Message"),
                                                                tint = secondary
                                                            )
                                                        }
                                                    } else {
                                                        StatusPill(label = tr("আপনি", "You"), color = primary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    when (myContributionsState) {
                        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                            CircularProgressIndicator(color = primary)
                        }
                        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                            Text(myContributionsState.message, color = errorCol)
                        }
                        is UiState.Success -> {
                            val list = myContributionsState.data
                            val totalPaid = list.sumOf { it.paidAmount }
                            val totalDue = list.sumOf { it.dueAmount }
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        EmbossedCard(modifier = Modifier.weight(1f)) {
                                            Text(tr("মোট পরিশোধিত", "Total Paid"), style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                            Text("৳${totalPaid.toInt()}", style = MaterialTheme.typography.titleLarge, color = primary)
                                        }
                                        EmbossedCard(modifier = Modifier.weight(1f)) {
                                            Text(tr("মোট বকেয়া", "Total Due"), style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                            Text("৳${totalDue.toInt()}", style = MaterialTheme.typography.titleLarge, color = if (totalDue > 0) errorCol else secondary)
                                        }
                                    }
                                }
                                if (list.isEmpty()) {
                                    item {
                                        BengaliEmptyState(
                                            icon = Icons.Outlined.Payments,
                                            title = tr("কোনো চাঁদার রেকর্ড নেই", "No Contribution Records"),
                                            subtitle = tr("অ্যাডমিন আপনার মাসিক চাঁদা বা অবদান রেকর্ড করলে এখানে ও ডিজিটাল রসিদ পাবেন।", "Monthly contributions recorded by admin appear here with PDF receipts.")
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
                    }
                }
            }
        }
    }

    if (showIdCardDialog) {
        val cardType = when {
            profile.isAdminOrAbove -> tr("অ্যাডমিন আইডি", "Admin ID")
            myVolunteerRecord != null || approvedApp?.applyType == "volunteer" -> tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID")
            else -> tr("সাংগঠনিক সদস্য আইডি", "Org Member ID")
        }
        val effectiveDob = IdCardSignatureStore.loadDateOfBirthOverride(context, profile.uid)
            .ifBlank { profile.dateOfBirth.ifBlank { myMemberRecord?.dateOfBirth.orEmpty() } }
        val effectiveAddress = IdCardSignatureStore.loadAddressOverride(context, profile.uid)
            .ifBlank { profile.address.ifBlank { myMemberRecord?.address.orEmpty().ifBlank { approvedApp?.address.orEmpty() } } }
        val effectiveIssueDate = IdCardSignatureStore.loadIssueDateOverride(context, profile.uid)
            .ifBlank { defaultJoinedDate }
        DigitalIdCardDialog(
            name = profile.name,
            roleOrPosition = effectivePosition,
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
}
