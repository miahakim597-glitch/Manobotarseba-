package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlusOne
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppConstants
import com.example.core.BloodDonationUtils
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.ImagePickerUploadField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarm

@Composable
fun BloodDonationPane(
    userProfile: UserProfile?,
    orgConfig: OrganizationConfig,
    bloodDonorsState: UiState<List<BloodDonor>>,
    bloodRequestsState: UiState<List<BloodRequest>>,
    onOpenHelplines: () -> Unit,
    onSaveBloodDonor: (String?, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onSaveBloodRequest: (String?, String, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onUpdateBloodRequestStatus: (String, String) -> Unit,
    onDeleteBloodRequest: (String) -> Unit = {},
    onSendTargetedBloodAlert: (String, String, String, String, Long, String, String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var showDonors by remember { mutableStateOf(false) }
    var filterGroup by remember { mutableStateOf("সব") }
    var eligibilityFilter by remember { mutableStateOf("all") } // all | ready | cooldown
    var showDonorDialog by remember { mutableStateOf(false) }
    var editingDonor by remember { mutableStateOf<BloodDonor?>(null) }
    var showRequestDialog by remember { mutableStateOf(false) }
    var showUrgentAlertDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1-Tap Urgent Targeted Blood Alert Card (#4)
        EmbossedCard(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("এক ক্লিকে জরুরি রক্তের অ্যালার্ট", "1-Click Urgent Blood Alert"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            "নির্দিষ্ট গ্রুপের প্রস্তুত রক্তদাতাদের তাৎক্ষণিক অ্যালার্ট পাঠান",
                            "Notify matching available blood donors instantly"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedOutlinedButton(
                    text = tr("অ্যালার্ট", "Alert"),
                    onClick = { showUrgentAlertDialog = true },
                    icon = Icons.Outlined.NotificationsActive,
                    filledTint = true,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    testTag = "urgent_blood_alert_banner_btn"
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedOutlinedButton(
                text = tr("রক্তের অনুরোধ", "Blood Requests"),
                onClick = { showDonors = false },
                filledTint = !showDonors,
                accentColor = if (!showDonors) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                testTag = "blood_requests_tab_btn"
            )
            AnimatedOutlinedButton(
                text = tr("রক্তদাতা তালিকা", "Blood Donors"),
                onClick = { showDonors = true },
                filledTint = showDonors,
                accentColor = if (showDonors) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                testTag = "blood_donors_tab_btn"
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filterGroup == "সব",
                    onClick = { filterGroup = "সব" },
                    label = { Text(tr("সব গ্রুপ", "All Groups")) }
                )
            }
            items(AppConstants.BLOOD_GROUPS) { bg ->
                FilterChip(
                    selected = filterGroup == bg,
                    onClick = { filterGroup = bg },
                    label = { Text(bg) }
                )
            }
        }

        if (showDonors) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = eligibilityFilter == "all",
                        onClick = { eligibilityFilter = "all" },
                        label = { Text(tr("সবাই", "All")) }
                    )
                }
                item {
                    FilterChip(
                        selected = eligibilityFilter == "ready",
                        onClick = { eligibilityFilter = "ready" },
                        label = { Text(tr("রক্তদানে প্রস্তুত", "Ready to Donate")) }
                    )
                }
                item {
                    FilterChip(
                        selected = eligibilityFilter == "cooldown",
                        onClick = { eligibilityFilter = "cooldown" },
                        label = { Text(tr("বিরতি (<৯০ দিন)", "Cooldown (<90d)")) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedOutlinedButton(
                text = if (showDonors) tr("রক্তদাতা হিসেবে যুক্ত হোন", "Join as Donor") else tr("নতুন রক্তের অনুরোধ করুন", "Request Blood"),
                onClick = {
                    if (showDonors) {
                        editingDonor = null
                        showDonorDialog = true
                    } else {
                        showRequestDialog = true
                    }
                },
                icon = Icons.Outlined.Add,
                filledTint = true,
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
                testTag = "blood_primary_action_btn"
            )
            AnimatedOutlinedButton(
                text = tr("হেল্পলাইন", "Helpline"),
                onClick = onOpenHelplines,
                icon = Icons.Outlined.SupportAgent,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (!showDonors) {
            BloodRequestsList(
                bloodRequestsState = bloodRequestsState,
                filterGroup = filterGroup,
                userProfile = userProfile,
                onCall = { phone ->
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                },
                onShare = { req -> QrAndPdfGenerator.shareBloodRequestText(context, req) },
                onAlertDonors = { req ->
                    onSendTargetedBloodAlert(
                        req.bloodGroup,
                        req.patientName,
                        req.hospital,
                        req.location,
                        req.units,
                        req.contact,
                        req.id
                    ) {}
                },
                onUpdateStatus = onUpdateBloodRequestStatus,
                onDeleteRequest = onDeleteBloodRequest
            )
        } else {
            BloodDonorsList(
                bloodDonorsState = bloodDonorsState,
                filterGroup = filterGroup,
                eligibilityFilter = eligibilityFilter,
                userProfile = userProfile,
                onCall = { phone ->
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                },
                onLogDonation = { donor ->
                    onSaveBloodDonor(
                        donor.id,
                        donor.donorName,
                        donor.photoURL,
                        donor.bloodGroup,
                        donor.phone,
                        donor.donationCount + 1L,
                        BloodDonationUtils.todayIsoDate(),
                        "unavailable"
                    ) {}
                },
                onEditDonor = { donor ->
                    editingDonor = donor
                    showDonorDialog = true
                }
            )
        }
    }

    if (showDonorDialog) {
        BloodDonorFormDialog(
            initialDonor = editingDonor,
            initialName = editingDonor?.donorName ?: userProfile?.name.orEmpty(),
            initialPhone = editingDonor?.phone ?: userProfile?.phone.orEmpty(),
            initialBloodGroup = editingDonor?.bloodGroup ?: userProfile?.bloodGroup.orEmpty().ifBlank { "O+" },
            initialPhoto = editingDonor?.photoURL ?: userProfile?.photoURL.orEmpty(),
            orgConfig = orgConfig,
            onDismiss = { showDonorDialog = false },
            onSubmit = { name, photo, group, phone, count, lastDate, availability ->
                onSaveBloodDonor(editingDonor?.id, name, photo, group, phone, count, lastDate, availability) {
                    showDonorDialog = false
                }
            }
        )
    }

    if (showRequestDialog) {
        BloodRequestFormDialog(
            defaultContact = userProfile?.phone.orEmpty(),
            onDismiss = { showRequestDialog = false },
            onSendUrgentAlert = { pat, bg, hosp, loc, un, cnt ->
                onSendTargetedBloodAlert(bg, pat, hosp, loc, un, cnt, "") {}
            },
            onSubmit = { patient, group, hospital, loc, reqDate, units, contact, urgency ->
                onSaveBloodRequest(null, patient, group, hospital, loc, reqDate, units, contact, urgency) {
                    showRequestDialog = false
                }
            }
        )
    }

    if (showUrgentAlertDialog) {
        UrgentBloodAlertDialog(
            defaultContact = userProfile?.phone.orEmpty(),
            onDismiss = { showUrgentAlertDialog = false },
            onSendAlert = { bg, pat, hosp, loc, un, cnt, alsoSaveRequest ->
                if (alsoSaveRequest) {
                    onSaveBloodRequest(
                        null,
                        pat.ifBlank { "জরুরি রোগী" },
                        bg,
                        hosp,
                        loc,
                        "আজই (জরুরি)",
                        un,
                        cnt,
                        "critical"
                    ) {}
                }
                onSendTargetedBloodAlert(bg, pat.ifBlank { "জরুরি রোগী" }, hosp, loc, un, cnt, "") {
                    showUrgentAlertDialog = false
                }
            }
        )
    }
}

@Composable
private fun BloodRequestsList(
    bloodRequestsState: UiState<List<BloodRequest>>,
    filterGroup: String,
    userProfile: UserProfile?,
    onCall: (String) -> Unit,
    onShare: (BloodRequest) -> Unit,
    onAlertDonors: (BloodRequest) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onDeleteRequest: (String) -> Unit
) {
    var requestToDelete by remember { mutableStateOf<BloodRequest?>(null) }
    when (bloodRequestsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
            Text(bloodRequestsState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val list = bloodRequestsState.data.filter { filterGroup == "সব" || it.bloodGroup == filterGroup }
            if (list.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Bloodtype,
                        title = tr("কোনো রক্তের অনুরোধ নেই", "No blood requests"),
                        subtitle = tr("জরুরি রক্তের প্রয়োজনে উপরের বোতাম থেকে অনুরোধ যুক্ত করুন।", "Add an urgent blood request using the button above.")
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { req ->
                        EmbossedCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Surface(
                                        modifier = Modifier.size(44.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = req.bloodGroup,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(req.patientName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${req.hospital}, ${req.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                StatusPill(
                                    label = when (req.urgency) {
                                        "critical" -> tr("অতি জরুরি", "Critical")
                                        "urgent" -> tr("জরুরি", "Urgent")
                                        else -> tr("সাধারণ", "Normal")
                                    },
                                    color = if (req.urgency == "critical") MaterialTheme.colorScheme.tertiary else AmberWarm
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${tr("তারিখ", "Date")}: ${req.requiredDate} • ${tr("পরিমাণ", "Units")}: ${req.units} • ${bloodStatusLabel(req.status)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnimatedOutlinedButton(
                                    text = tr("কল", "Call"),
                                    onClick = { onCall(req.contact) },
                                    icon = Icons.Outlined.Call,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedOutlinedButton(
                                    text = tr("শেয়ার", "Share"),
                                    onClick = { onShare(req) },
                                    icon = Icons.Outlined.Share,
                                    accentColor = MaterialTheme.colorScheme.secondary
                                )
                                if (req.status == "open") {
                                    AnimatedOutlinedButton(
                                        text = tr("অ্যালার্ট", "Alert"),
                                        onClick = { onAlertDonors(req) },
                                        icon = Icons.Outlined.NotificationsActive,
                                        filledTint = true,
                                        accentColor = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            val canManageReq = req.requesterUid == userProfile?.uid ||
                                userProfile?.hasPermission("manage_blood") == true ||
                                userProfile?.isSuperAdmin == true
                            val canClose = canManageReq && req.status == "open"
                            if (canClose || canManageReq) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (canClose) {
                                        AnimatedOutlinedButton(
                                            text = tr("সংগ্রহ সম্পন্ন", "Mark Fulfilled"),
                                            onClick = { onUpdateStatus(req.id, "fulfilled") },
                                            icon = Icons.Outlined.CheckCircle,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (canManageReq) {
                                        AnimatedOutlinedButton(
                                            text = tr("অনুরোধ মুছুন", "Delete"),
                                            onClick = { requestToDelete = req },
                                            icon = Icons.Outlined.Delete,
                                            accentColor = MaterialTheme.colorScheme.error,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("delete_blood_request_${req.id}")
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

    requestToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { requestToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("রক্তের অনুরোধ মুছে ফেলবেন?", "Delete Blood Request?")) },
            text = {
                Text(
                    text = tr(
                        "${target.patientName} (${target.bloodGroup})-এর রক্তের অনুরোধটি স্থায়ীভাবে মুছে যাবে।",
                        "This blood request for ${target.patientName} (${target.bloodGroup}) will be permanently deleted."
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = target.id
                        requestToDelete = null
                        onDeleteRequest(id)
                    },
                    modifier = Modifier.testTag("confirm_delete_blood_request_btn")
                ) {
                    Text(tr("মুছুন", "Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { requestToDelete = null }) {
                    Text(tr("বাতিল", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun BloodDonorsList(
    bloodDonorsState: UiState<List<BloodDonor>>,
    filterGroup: String,
    eligibilityFilter: String,
    userProfile: UserProfile?,
    onCall: (String) -> Unit,
    onLogDonation: (BloodDonor) -> Unit,
    onEditDonor: (BloodDonor) -> Unit
) {
    when (bloodDonorsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
            Text(bloodDonorsState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val donors = remember(bloodDonorsState.data, filterGroup, eligibilityFilter) {
                bloodDonorsState.data.filter { donor ->
                    val groupOk = filterGroup == "সব" || donor.bloodGroup == filterGroup
                    val status = BloodDonationUtils.evaluateEligibility(donor)
                    val eligOk = when (eligibilityFilter) {
                        "ready" -> status.isActuallyReady
                        "cooldown" -> !status.isReadyByCalendar
                        else -> true
                    }
                    groupOk && eligOk
                }
            }
            if (donors.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Bloodtype,
                        title = tr("কোনো রক্তদাতা খুঁজে পাওয়া যায়নি", "No matching donors found"),
                        subtitle = tr("স্বেচ্ছায় রক্তদানে আগ্রহীরা রক্তদাতা তালিকায় নাম যুক্ত করতে পারেন।", "Volunteers willing to donate blood can register here.")
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(donors, key = { it.id }) { donor ->
                        val eligibility = remember(donor) { BloodDonationUtils.evaluateEligibility(donor) }
                        val badgeColor = when (eligibility.badge.tier) {
                            4 -> MaterialTheme.colorScheme.tertiary
                            3 -> AmberWarm
                            2 -> MaterialTheme.colorScheme.primary
                            1 -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val canManage = donor.userId == userProfile?.uid || userProfile?.hasPermission("manage_blood") == true

                        EmbossedCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (donor.photoURL.isNotBlank()) {
                                    AsyncImage(
                                        model = donor.photoURL,
                                        contentDescription = donor.donorName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(50.dp).clip(CircleShape)
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(50.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                donor.bloodGroup,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(donor.donorName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "${tr("রক্তের গ্রুপ", "Blood")}: ${donor.bloodGroup} • ${tr("মোট দান", "Donations")}: ${donor.donationCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (donor.lastDonation.isNotBlank()) {
                                        Text(
                                            text = "${tr("শেষ রক্তদান", "Last donation")}: ${donor.lastDonation}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(
                                    label = if (eligibility.isActuallyReady) tr("প্রস্তুত", "Ready")
                                    else if (!eligibility.isReadyByCalendar) tr("অপেক্ষমাণ", "Cooldown")
                                    else tr("ব্যস্ত", "Busy"),
                                    color = if (eligibility.isActuallyReady) MaterialTheme.colorScheme.primary else AmberWarm
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Tiered Donor Badge + 90-day Countdown Progress (#2)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WorkspacePremium,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                StatusPill(
                                    label = tr(eligibility.badge.titleBn, eligibility.badge.titleEn),
                                    color = badgeColor
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { eligibility.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (eligibility.isReadyByCalendar) MaterialTheme.colorScheme.primary else AmberWarm,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (eligibility.isReadyByCalendar) {
                                    tr("রক্তদানের জন্য উপযুক্ত (৯০+ দিন সম্পন্ন)", "Eligible to donate blood (90+ days complete)")
                                } else {
                                    tr(
                                        "আর ${eligibility.daysRemaining} দিন বাকি • পরবর্তী তারিখ: ${eligibility.nextEligibleDate}",
                                        "${eligibility.daysRemaining} days left • Next eligible: ${eligibility.nextEligibleDate}"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (eligibility.isReadyByCalendar) MaterialTheme.colorScheme.primary else AmberWarm
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedOutlinedButton(
                                    text = tr("কল করুন", "Call"),
                                    onClick = { onCall(donor.phone) },
                                    icon = Icons.Outlined.Call,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canManage) {
                                    AnimatedOutlinedButton(
                                        text = tr("+১ রক্তদান", "+1 Donate"),
                                        onClick = { onLogDonation(donor) },
                                        icon = Icons.Outlined.PlusOne,
                                        filledTint = true,
                                        accentColor = MaterialTheme.colorScheme.tertiary
                                    )
                                    IconButton(onClick = { onEditDonor(donor) }) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = tr("সম্পাদনা", "Edit"),
                                            tint = MaterialTheme.colorScheme.secondary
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodDonorFormDialog(
    initialDonor: BloodDonor? = null,
    initialName: String,
    initialPhone: String,
    initialBloodGroup: String,
    initialPhoto: String,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, Long, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialDonor?.donorName ?: initialName) }
    var photo by remember { mutableStateOf(initialDonor?.photoURL ?: initialPhoto) }
    var group by remember { mutableStateOf((initialDonor?.bloodGroup ?: initialBloodGroup).ifBlank { "O+" }) }
    var groupExpanded by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf(initialDonor?.phone ?: initialPhone) }
    var countStr by remember { mutableStateOf((initialDonor?.donationCount ?: 0L).toString()) }
    var lastDate by remember { mutableStateOf(initialDonor?.lastDonation.orEmpty()) }
    var availability by remember { mutableStateOf(initialDonor?.availability ?: "available") }

    var hasPendingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val errRequired = tr("নাম এবং ফোন নম্বর অবশ্যই লিখুন।", "Please enter donor name and phone number.")
    val errPhotoProcessing = tr("ছবি প্রস্তুত হচ্ছে, কয়েক সেকেন্ড অপেক্ষা করুন।", "Photo is still processing, please wait.")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (initialDonor == null) tr("রক্তদাতার তথ্য", "Blood Donor Info")
                else tr("রক্তদাতার তথ্য সম্পাদনা", "Edit Donor Info")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it; validationError = null }, label = { Text("নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = groupExpanded, onExpandedChange = { groupExpanded = !groupExpanded }) {
                    OutlinedTextField(
                        value = group,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = groupExpanded, onDismissRequest = { groupExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { group = bg; groupExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it; validationError = null }, label = { Text("ফোন নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = countStr, onValueChange = { countStr = it }, label = { Text("মোট রক্তদানের সংখ্যা") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = lastDate,
                    onValueChange = { lastDate = it },
                    label = { Text("শেষ রক্তদানের তারিখ (yyyy-MM-dd)") },
                    trailingIcon = {
                        IconButton(onClick = { lastDate = BloodDonationUtils.todayIsoDate() }) {
                            Icon(Icons.Outlined.Today, contentDescription = tr("আজকের তারিখ", "Today"))
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = availability == "available", onClick = { availability = "available" }, label = { Text("রক্তদানে প্রস্তুত") })
                    FilterChip(selected = availability == "unavailable", onClick = { availability = "unavailable" }, label = { Text("আপাতত ব্যস্ত") })
                }
                ImagePickerUploadField(
                    label = "রক্তদাতার ছবি (ঐচ্ছিক)",
                    imageUrl = photo,
                    onImageUrlChange = { photo = it; validationError = null },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { hasPendingPhoto = it }
                )
                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !hasPendingPhoto,
                onClick = {
                    when {
                        hasPendingPhoto -> validationError = errPhotoProcessing
                        name.isBlank() || phone.isBlank() -> validationError = errRequired
                        else -> onSubmit(name, photo, group, phone, countStr.toLongOrNull() ?: 0L, lastDate, availability)
                    }
                }
            ) { Text(tr("সংরক্ষণ করুন", "Save"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodRequestFormDialog(
    defaultContact: String,
    onDismiss: () -> Unit,
    onSendUrgentAlert: ((String, String, String, String, Long, String) -> Unit)? = null,
    onSubmit: (String, String, String, String, String, Long, String, String) -> Unit
) {
    var patientName by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var groupExpanded by remember { mutableStateOf(false) }
    var hospital by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("কুমিল্লা") }
    var requiredDate by remember { mutableStateOf("") }
    var unitsStr by remember { mutableStateOf("1") }
    var contact by remember { mutableStateOf(defaultContact) }
    var urgency by remember { mutableStateOf("urgent") }
    var sendAlertOnPost by remember { mutableStateOf(onSendUrgentAlert != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("নতুন রক্তের অনুরোধ", "New Blood Request")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("রোগীর নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = groupExpanded, onExpandedChange = { groupExpanded = !groupExpanded }) {
                    OutlinedTextField(
                        value = bloodGroup,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("প্রয়োজনীয় রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = groupExpanded, onDismissRequest = { groupExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; groupExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = hospital, onValueChange = { hospital = it }, label = { Text("হাসপাতালের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("অবস্থান / এলাকা *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = requiredDate, onValueChange = { requiredDate = it }, label = { Text("কবে প্রয়োজন (তারিখ/সময়) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unitsStr, onValueChange = { unitsStr = it }, label = { Text("কত ব্যাগ প্রয়োজন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("যোগাযোগের ফোন নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = urgency == "normal", onClick = { urgency = "normal" }, label = { Text("সাধারণ") })
                    FilterChip(selected = urgency == "urgent", onClick = { urgency = "urgent" }, label = { Text("জরুরি") })
                    FilterChip(selected = urgency == "critical", onClick = { urgency = "critical" }, label = { Text("অতি জরুরি") })
                }
                if (onSendUrgentAlert != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sendAlertOnPost, onCheckedChange = { sendAlertOnPost = it })
                        Text(
                            text = tr("প্রকাশের সাথে সাথে ম্যাচিং ডোনারদের অ্যালার্ট পাঠান", "Notify matching blood donors immediately"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (patientName.isNotBlank() && hospital.isNotBlank() && location.isNotBlank() && contact.isNotBlank()) {
                    val units = (unitsStr.toLongOrNull() ?: 1L).coerceIn(1L, 20L)
                    onSubmit(
                        patientName,
                        bloodGroup,
                        hospital,
                        location,
                        requiredDate.ifBlank { "আজই" },
                        units,
                        contact,
                        urgency
                    )
                    if (sendAlertOnPost) {
                        onSendUrgentAlert?.invoke(patientName, bloodGroup, hospital, location, units, contact)
                    }
                }
            }) { Text(tr("প্রকাশ করুন", "Post"), color = MaterialTheme.colorScheme.tertiary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UrgentBloodAlertDialog(
    defaultContact: String,
    onDismiss: () -> Unit,
    onSendAlert: (String, String, String, String, Long, String, Boolean) -> Unit
) {
    var bloodGroup by remember { mutableStateOf("O+") }
    var groupExpanded by remember { mutableStateOf(false) }
    var patientName by remember { mutableStateOf("") }
    var hospital by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("কুমিল্লা") }
    var unitsStr by remember { mutableStateOf("1") }
    var contact by remember { mutableStateOf(defaultContact) }
    var alsoPostRequest by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                tr("জরুরি রক্তের অ্যালার্ট পাঠান", "Send Urgent Blood Alert"),
                color = MaterialTheme.colorScheme.tertiary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = groupExpanded, onExpandedChange = { groupExpanded = !groupExpanded }) {
                    OutlinedTextField(
                        value = bloodGroup,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("জরুরি রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = groupExpanded, onDismissRequest = { groupExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; groupExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = hospital, onValueChange = { hospital = it }, label = { Text("হাসপাতাল / ক্লিনিক *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("এলাকা / শহর *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("রোগীর নাম (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unitsStr, onValueChange = { unitsStr = it }, label = { Text("কত ব্যাগ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("যোগাযোগের ফোন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = alsoPostRequest, onCheckedChange = { alsoPostRequest = it })
                    Text(
                        text = tr("রক্তের অনুরোধ তালিকাতেও প্রকাশ করুন", "Also publish on Blood Requests list"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (hospital.isNotBlank() && location.isNotBlank() && contact.isNotBlank()) {
                    onSendAlert(
                        bloodGroup,
                        patientName,
                        hospital,
                        location,
                        (unitsStr.toLongOrNull() ?: 1L).coerceIn(1L, 20L),
                        contact,
                        alsoPostRequest
                    )
                }
            }) {
                Text(tr("অ্যালার্ট পাঠান", "Send Alert"), color = MaterialTheme.colorScheme.tertiary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

private fun bloodStatusLabel(status: String): String = when (status) {
    "fulfilled" -> "সম্পন্ন হয়েছে"
    "cancelled" -> "বাতিল"
    else -> "খোলা আছে"
}
