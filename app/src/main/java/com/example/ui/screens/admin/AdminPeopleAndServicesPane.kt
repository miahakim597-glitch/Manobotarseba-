package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.core.QrAndPdfGenerator
import com.example.data.model.JoinApplication
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceRequest
import com.example.data.model.Volunteer
import com.example.data.model.VolunteerLog
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill
import com.example.core.tr
import com.example.ui.screens.DigitalIdCardDialog
import com.example.ui.screens.joinStatusLabel
import com.example.ui.theme.AmberWarm

import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.ui.unit.dp

@Composable
fun AdminPeoplePane(
    initialSubTab: Int = 0,
    isSuperAdmin: Boolean = false,
    allUsers: List<com.example.data.model.UserProfile> = emptyList(),
    members: List<OrgMember>,
    volunteers: List<Volunteer>,
    volunteerLogs: List<VolunteerLog>,
    joinApplications: List<JoinApplication>,
    orgConfig: OrganizationConfig,
    onSaveMember: (String?, String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onSaveVolunteer: (String?, String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteVolunteer: (String) -> Unit,
    onLogVolunteerAttendance: (Volunteer, String, String, Long, String) -> Unit,
    onProcessJoinApplication: (JoinApplication, Boolean, String, String) -> Unit,
    onCreateOrgUser: (String, String, String, String, String, String, String, String, String, String, String, String, String, List<String>, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, cb -> cb(false, "") },
    onUpdateUserRole: (String, String, List<String>, String, String) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    var peopleTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0 = members, 1 = volunteers, 2 = applications
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var appStatusFilter by remember { mutableStateOf("pending") }
    var reviewingApp by remember { mutableStateOf<JoinApplication?>(null) }

    var editingMember by remember { mutableStateOf<OrgMember?>(null) }
    var showMemberForm by remember { mutableStateOf(false) }
    var editingVolunteer by remember { mutableStateOf<Volunteer?>(null) }
    var showVolunteerForm by remember { mutableStateOf(false) }
    var attendanceVolunteer by remember { mutableStateOf<Volunteer?>(null) }
    var showCreateOrgUserDialog by remember { mutableStateOf(false) }
    var editingLinkedUserRole by remember { mutableStateOf<com.example.data.model.UserProfile?>(null) }

    var idCardMember by remember { mutableStateOf<OrgMember?>(null) }
    var idCardVolunteer by remember { mutableStateOf<Volunteer?>(null) }
    var idCardApplication by remember { mutableStateOf<JoinApplication?>(null) }

    val pendingApps = joinApplications.count { it.status == "pending" }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedOutlinedButton(
                text = "${tr("সদস্য", "Members")} (${members.size})",
                onClick = { peopleTab = 0 },
                filledTint = peopleTab == 0,
                accentColor = if (peopleTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AnimatedOutlinedButton(
                text = "${tr("স্বেচ্ছাসেবক", "Volunteers")} (${volunteers.size})",
                onClick = { peopleTab = 1 },
                filledTint = peopleTab == 1,
                accentColor = if (peopleTab == 1) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AnimatedOutlinedButton(
                text = if (pendingApps > 0) "${tr("আবেদন", "Apps")} ($pendingApps)" else "${tr("আবেদন", "Apps")} (${joinApplications.size})",
                onClick = { peopleTab = 2 },
                filledTint = peopleTab == 2,
                accentColor = if (peopleTab == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        if (peopleTab != 2) {
            AnimatedOutlinedButton(
                text = tr("সরাসরি সংগঠন ইউজার তৈরি (ইমেইল ও পাসওয়ার্ড)", "Create Org User (Email & Password)"),
                onClick = { showCreateOrgUserDialog = true },
                icon = Icons.Outlined.PersonAdd,
                filledTint = true,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                testTag = "admin_people_create_org_user_btn"
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("নাম, ফোন বা রক্তের গ্রুপ দিয়ে খুঁজুন") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = statusFilter == "all", onClick = { statusFilter = "all" }, label = { Text("সব") })
                FilterChip(selected = statusFilter == "active", onClick = { statusFilter = "active" }, label = { Text("সক্রিয়") })
                FilterChip(selected = statusFilter == "inactive", onClick = { statusFilter = "inactive" }, label = { Text("নিষ্ক্রিয়") })
                Spacer(modifier = Modifier.weight(1f))
                AnimatedOutlinedButton(
                    text = "যুক্ত করুন",
                    onClick = {
                        if (peopleTab == 1) {
                            editingVolunteer = null
                            showVolunteerForm = true
                        } else {
                            editingMember = null
                            showMemberForm = true
                        }
                    },
                    icon = Icons.Outlined.Add,
                    filledTint = true
                )
            }
        }

        when (peopleTab) {
            0 -> {
                val filtered = members.filter {
                    (statusFilter == "all" || it.status == statusFilter) &&
                        (search.isBlank() || it.name.contains(search, true) || it.phone.contains(search) || it.bloodGroup.contains(search, true))
                }
                if (filtered.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.Group,
                                title = "কোনো সদস্য পাওয়া যায়নি",
                                subtitle = "উপরের 'যুক্ত করুন' বোতাম থেকে সংগঠনের সদস্য যোগ করুন।"
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { m ->
                            val linkedUser = if (m.linkedUid.isNotBlank()) allUsers.firstOrNull { it.uid == m.linkedUid } else null
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${m.position} • রক্ত: ${m.bloodGroup}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        Text("ফোন: ${m.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (m.linkedUid.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            StatusPill(
                                                label = tr("অ্যাপ অ্যাকাউন্ট যুক্ত ✓", "App Account Linked ✓"),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    StatusPill(
                                        label = if (m.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
                                        color = if (m.status == "active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (isSuperAdmin && linkedUser != null && linkedUser.uid != AppConstants.SUPER_ADMIN_UID) {
                                        IconButton(onClick = { editingLinkedUserRole = linkedUser }) {
                                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = tr("অ্যাকাউন্ট ও অনুমতি", "Manage Account & Role"), tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                    IconButton(onClick = { idCardMember = m }) {
                                        Icon(Icons.Outlined.Badge, contentDescription = "QR আইডি কার্ড", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = {
                                        val nextStatus = if (m.status == "active") "inactive" else "active"
                                        onSaveMember(m.id, m.name, m.photoURL, m.phone, m.email, m.bloodGroup, m.position, m.joiningDate, m.address, nextStatus)
                                    }) {
                                        Text(if (m.status == "active") "বন্ধ" else "চালু", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { editingMember = m; showMemberForm = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDeleteMember(m.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val filtered = volunteers.filter {
                    (statusFilter == "all" || it.status == statusFilter) &&
                        (search.isBlank() || it.name.contains(search, true) || it.phone.contains(search) || it.skills.contains(search, true))
                }
                if (filtered.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.VolunteerActivism,
                                title = "কোনো স্বেচ্ছাসেবক পাওয়া যায়নি",
                                subtitle = "উপরের 'যুক্ত করুন' বোতাম থেকে স্বেচ্ছাসেবক যোগ করুন।"
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { v ->
                            val linkedUser = if (v.linkedUid.isNotBlank()) allUsers.firstOrNull { it.uid == v.linkedUid } else null
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("দক্ষতা: ${v.skills}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                        Text("সময়: ${v.availability} • রক্ত: ${v.bloodGroup} • ${v.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "কার্যক্রম: ${v.eventsParticipated}টি • শ্রমঘণ্টা: ${v.totalHours} ঘণ্টা • ${v.badgeLevel.ifBlank { "সক্রিয় স্বেচ্ছাসেবক" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (v.linkedUid.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            StatusPill(
                                                label = tr("অ্যাপ অ্যাকাউন্ট যুক্ত ✓", "App Account Linked ✓"),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    StatusPill(
                                        label = if (v.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
                                        color = if (v.status == "active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    if (isSuperAdmin && linkedUser != null && linkedUser.uid != AppConstants.SUPER_ADMIN_UID) {
                                        IconButton(onClick = { editingLinkedUserRole = linkedUser }) {
                                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = tr("অ্যাকাউন্ট ও অনুমতি", "Manage Account & Role"), tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                    IconButton(onClick = { attendanceVolunteer = v }) {
                                        Icon(Icons.Outlined.EventAvailable, contentDescription = "উপস্থিতি", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { QrAndPdfGenerator.generateVolunteerCertificatePdf(context, v) }) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "সার্টিফিকেট PDF", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { idCardVolunteer = v }) {
                                        Icon(Icons.Outlined.Badge, contentDescription = "QR আইডি কার্ড", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { editingVolunteer = v; showVolunteerForm = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDeleteVolunteer(v.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val approvedAppsCount = joinApplications.count { it.status == "approved" }
                val rejectedAppsCount = joinApplications.count { it.status == "rejected" }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = appStatusFilter == "pending",
                        onClick = { appStatusFilter = "pending" },
                        label = { Text("অপেক্ষমাণ ($pendingApps)") }
                    )
                    FilterChip(
                        selected = appStatusFilter == "approved",
                        onClick = { appStatusFilter = "approved" },
                        label = { Text("অনুমোদিত ($approvedAppsCount)") }
                    )
                    FilterChip(
                        selected = appStatusFilter == "rejected",
                        onClick = { appStatusFilter = "rejected" },
                        label = { Text("বাতিল ($rejectedAppsCount)") }
                    )
                    FilterChip(
                        selected = appStatusFilter == "all",
                        onClick = { appStatusFilter = "all" },
                        label = { Text("সব (${joinApplications.size})") }
                    )
                }

                val filteredApps = joinApplications.filter { appStatusFilter == "all" || it.status == appStatusFilter }
                if (filteredApps.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.PersonAdd,
                                title = if (appStatusFilter == "pending") "কোনো অপেক্ষমাণ আবেদন নেই" else "কোনো যোগদানের আবেদন নেই",
                                subtitle = "সাধারণ ব্যবহারকারীরা স্বেচ্ছাসেবক বা সাংগঠনিক সদস্য হওয়ার আবেদন করলে এখানে যাচাইয়ের জন্য দেখা যাবে।"
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredApps, key = { it.id }) { app ->
                            val submittedStr = app.createdAt?.toDate()?.let { d ->
                                java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()).format(d)
                            }.orEmpty()
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.applicantName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            "${if (app.applyType == "member") "সাংগঠনিক সদস্য আবেদন" else "স্বেচ্ছাসেবক আবেদন"} • রক্ত: ${app.bloodGroup.ifBlank { "অজানা" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    StatusPill(
                                        label = joinStatusLabel(app.status),
                                        color = when (app.status) {
                                            "approved" -> MaterialTheme.colorScheme.primary
                                            "rejected" -> MaterialTheme.colorScheme.error
                                            else -> AmberWarm
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("ফোন: ${app.phone.ifBlank { "দেওয়া হয়নি" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                if (app.email.isNotBlank()) {
                                    Text("ইমেইল: ${app.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (app.address.isNotBlank()) {
                                    Text("ঠিকানা: ${app.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (app.skills.isNotBlank()) {
                                    Text("দক্ষতা: ${app.skills}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (app.availability.isNotBlank()) {
                                    Text("সময়: ${app.availability}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (app.reason.isNotBlank()) {
                                    Text("আবেদনের কারণ: ${app.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (submittedStr.isNotBlank()) {
                                    Text("আবেদনের সময়: $submittedStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                if (app.status == "pending") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedOutlinedButton(
                                            text = "যাচাই ও অনুমোদন",
                                            onClick = { reviewingApp = app },
                                            icon = Icons.Outlined.CheckCircle,
                                            filledTint = true,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f).testTag("approve_join_app_${app.id}")
                                        )
                                        AnimatedOutlinedButton(
                                            text = "প্রত্যাখ্যান",
                                            onClick = { onProcessJoinApplication(app, false, app.applyType, "") },
                                            icon = Icons.Outlined.Close,
                                            accentColor = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.weight(1f).testTag("reject_join_app_${app.id}")
                                        )
                                    }
                                } else if (app.status == "approved") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    AnimatedOutlinedButton(
                                        text = "অফিসিয়াল স্মার্ট আইডি কার্ড",
                                        onClick = { idCardApplication = app },
                                        icon = Icons.Outlined.Badge,
                                        filledTint = true,
                                        accentColor = MaterialTheme.colorScheme.secondary,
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

    if (showMemberForm) {
        MemberFormDialog(
            initial = editingMember,
            positions = orgConfig.positions.ifEmpty { com.example.core.AppConstants.DEFAULT_POSITIONS },
            orgConfig = orgConfig,
            onDismiss = { showMemberForm = false },
            onSave = { id, name, photo, phone, email, bg, pos, joinDate, addr, st ->
                onSaveMember(id, name, photo, phone, email, bg, pos, joinDate, addr, st)
                showMemberForm = false
            }
        )
    }

    if (showVolunteerForm) {
        VolunteerFormDialog(
            initial = editingVolunteer,
            orgConfig = orgConfig,
            onDismiss = { showVolunteerForm = false },
            onSave = { id, name, photo, phone, skills, avail, bg, joinDate, addr, st ->
                onSaveVolunteer(id, name, photo, phone, skills, avail, bg, joinDate, addr, st)
                showVolunteerForm = false
            }
        )
    }

    attendanceVolunteer?.let { vol ->
        VolunteerAttendanceDialog(
            volunteer = vol,
            recentLogs = volunteerLogs.filter { it.volunteerId == vol.id },
            onDismiss = { attendanceVolunteer = null },
            onSave = { actTitle, dt, hrs, rem ->
                onLogVolunteerAttendance(vol, actTitle, dt, hrs, rem)
                attendanceVolunteer = null
            }
        )
    }

    reviewingApp?.let { app ->
        ApproveJoinApplicationDialog(
            app = app,
            positions = orgConfig.positions.ifEmpty { AppConstants.DEFAULT_POSITIONS },
            onDismiss = { reviewingApp = null },
            onConfirm = { approvedType, assignedPosition ->
                onProcessJoinApplication(app, true, approvedType, assignedPosition)
                reviewingApp = null
            }
        )
    }

    if (showCreateOrgUserDialog) {
        CreateOrgUserDialog(
            orgConfig = orgConfig,
            isSuperAdmin = isSuperAdmin,
            onDismiss = { showCreateOrgUserDialog = false },
            onSubmit = onCreateOrgUser
        )
    }

    editingLinkedUserRole?.let { target ->
        UserRolePermissionDialog(
            user = target,
            positions = orgConfig.positions.ifEmpty { AppConstants.DEFAULT_POSITIONS },
            onDismiss = { editingLinkedUserRole = null },
            onSave = { role, perms, status, pos ->
                onUpdateUserRole(target.uid, role, perms, status, pos)
                editingLinkedUserRole = null
            }
        )
    }

    val todayFormatted = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(java.util.Date())
    }

    fun findLinkedUser(uid: String, phone: String): com.example.data.model.UserProfile? {
        if (uid.isNotBlank()) {
            allUsers.firstOrNull { it.uid == uid }?.let { return it }
        }
        val digits = phone.filter { it.isDigit() }
        if (digits.length >= 6) {
            return allUsers.firstOrNull { it.phone.filter { c -> c.isDigit() } == digits }
        }
        return null
    }

    idCardMember?.let { m ->
        val linkedUser = findLinkedUser(m.linkedUid, m.phone)
        DigitalIdCardDialog(
            name = m.name,
            roleOrPosition = m.position.ifBlank { linkedUser?.position.orEmpty().ifBlank { "কার্যকরী সদস্য" } },
            bloodGroup = m.bloodGroup.ifBlank { linkedUser?.bloodGroup.orEmpty() },
            phone = m.phone.ifBlank { linkedUser?.phone.orEmpty() },
            memberCode = m.linkedUid.ifBlank { m.id },
            photoUrl = m.photoURL.ifBlank { linkedUser?.photoURL.orEmpty() },
            statusLabel = if (m.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
            extraLine = "",
            email = m.email.ifBlank { linkedUser?.email.orEmpty() },
            dateOfBirth = m.dateOfBirth.ifBlank { linkedUser?.dateOfBirth.orEmpty() },
            address = m.address.ifBlank { linkedUser?.address.orEmpty() },
            joiningDate = m.joiningDate.ifBlank { todayFormatted },
            cardTypeLabel = tr("সাংগঠনিক সদস্য আইডি", "Org Member ID"),
            orgName = orgConfig.name,
            orgTagline = orgConfig.tagline,
            onDismiss = { idCardMember = null }
        )
    }

    idCardVolunteer?.let { v ->
        val linkedUser = findLinkedUser(v.linkedUid, v.phone)
        DigitalIdCardDialog(
            name = v.name,
            roleOrPosition = v.badgeLevel.ifBlank { linkedUser?.position.orEmpty().ifBlank { "সক্রিয় স্বেচ্ছাসেবক" } },
            bloodGroup = v.bloodGroup.ifBlank { linkedUser?.bloodGroup.orEmpty() },
            phone = v.phone.ifBlank { linkedUser?.phone.orEmpty() },
            memberCode = v.linkedUid.ifBlank { v.id },
            photoUrl = v.photoURL.ifBlank { linkedUser?.photoURL.orEmpty() },
            statusLabel = if (v.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
            extraLine = buildList {
                if (v.skills.isNotBlank()) add("দক্ষতা: ${v.skills}")
                add("কার্যক্রম: ${v.eventsParticipated}টি • ${v.totalHours} ঘণ্টা")
            }.joinToString(" • "),
            email = linkedUser?.email.orEmpty(),
            dateOfBirth = v.dateOfBirth.ifBlank { linkedUser?.dateOfBirth.orEmpty() },
            address = v.address.ifBlank { linkedUser?.address.orEmpty() },
            joiningDate = v.joiningDate.ifBlank { todayFormatted },
            cardTypeLabel = tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID"),
            orgName = orgConfig.name,
            orgTagline = orgConfig.tagline,
            onDismiss = { idCardVolunteer = null }
        )
    }

    idCardApplication?.let { app ->
        val isMem = app.applyType == "member"
        val linkedUser = findLinkedUser(app.applicantUid, app.phone)
        val joinDate = app.updatedAt?.toDate()?.let { d ->
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(d)
        }.orEmpty().ifBlank { todayFormatted }
        DigitalIdCardDialog(
            name = app.applicantName,
            roleOrPosition = linkedUser?.officialPosition.orEmpty().ifBlank {
                if (isMem) "কার্যকরী সদস্য" else "সক্রিয় স্বেচ্ছাসেবক"
            },
            bloodGroup = app.bloodGroup.ifBlank { linkedUser?.bloodGroup.orEmpty() },
            phone = app.phone.ifBlank { linkedUser?.phone.orEmpty() },
            memberCode = app.applicantUid.ifBlank { app.id },
            photoUrl = linkedUser?.photoURL.orEmpty(),
            statusLabel = "সক্রিয়",
            extraLine = app.skills.takeIf { it.isNotBlank() }?.let { "দক্ষতা: $it" }.orEmpty(),
            email = app.email.ifBlank { linkedUser?.email.orEmpty() },
            dateOfBirth = app.dateOfBirth.ifBlank { linkedUser?.dateOfBirth.orEmpty() },
            address = app.address.ifBlank { linkedUser?.address.orEmpty() },
            joiningDate = joinDate,
            cardTypeLabel = if (isMem) tr("সাংগঠনিক সদস্য আইডি", "Org Member ID") else tr("স্বেচ্ছাসেবক আইডি", "Volunteer ID"),
            orgName = orgConfig.name,
            orgTagline = orgConfig.tagline,
            onDismiss = { idCardApplication = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApproveJoinApplicationDialog(
    app: JoinApplication,
    positions: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var selectedType by remember(app.id) { mutableStateOf(app.applyType.ifBlank { "volunteer" }) }
    val defaultPosForType = { type: String ->
        if (type == "member") (positions.firstOrNull() ?: "কার্যকরী সদস্য") else "সক্রিয় স্বেচ্ছাসেবক"
    }
    var assignedPosition by remember(app.id) { mutableStateOf(defaultPosForType(selectedType)) }
    var posMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("আবেদন যাচাই ও পদবী নির্ধারণ") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${app.applicantName} • ফোন: ${app.phone} • রক্ত: ${app.bloodGroup}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (app.address.isNotBlank()) {
                    Text("ঠিকানা: ${app.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (app.skills.isNotBlank()) {
                    Text("দক্ষতা: ${app.skills}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (app.reason.isNotBlank()) {
                    Text("কারণ: ${app.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Text("অনুমোদিত ধরন:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == "volunteer",
                        onClick = {
                            selectedType = "volunteer"
                            if (assignedPosition == defaultPosForType("member")) {
                                assignedPosition = defaultPosForType("volunteer")
                            }
                        },
                        label = { Text("স্বেচ্ছাসেবক") }
                    )
                    FilterChip(
                        selected = selectedType == "member",
                        onClick = {
                            selectedType = "member"
                            if (assignedPosition == defaultPosForType("volunteer")) {
                                assignedPosition = defaultPosForType("member")
                            }
                        },
                        label = { Text("সাংগঠনিক সদস্য") }
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = posMenuExpanded,
                    onExpandedChange = { posMenuExpanded = !posMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = assignedPosition,
                        onValueChange = { assignedPosition = it },
                        label = { Text("সংগঠনে প্রদত্ত পদবী *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(posMenuExpanded) },
                        singleLine = true,
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                    )
                    val suggestions = (listOf("সক্রিয় স্বেচ্ছাসেবক", "কার্যকরী সদস্য") + positions).distinct()
                    ExposedDropdownMenu(
                        expanded = posMenuExpanded,
                        onDismissRequest = { posMenuExpanded = false }
                    ) {
                        suggestions.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    assignedPosition = suggestion
                                    posMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "অনুমোদন করলে আবেদনকারীর প্রোফাইলে এই পদবী যুক্ত হবে এবং স্বয়ংক্রিয় স্বাক্ষর ও নীল সিলযুক্ত অফিসিয়াল স্মার্ট আইডি কার্ড সক্রিয় হবে।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalPos = assignedPosition.trim().ifBlank { defaultPosForType(selectedType) }
                    onConfirm(selectedType, finalPos)
                },
                modifier = Modifier.testTag("confirm_approve_join_app_btn")
            ) {
                Text("অনুমোদন করুন", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun AdminServicesPane(
    services: List<ServiceCategory>,
    requests: List<ServiceRequest>,
    onSaveCategory: (String?, String, String, String, String, Boolean, Long) -> Unit,
    onAddStandardTwelve: () -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpdateRequestStatus: (String, String) -> Unit
) {
    var showCategories by remember { mutableStateOf(true) }
    var editingCat by remember { mutableStateOf<ServiceCategory?>(null) }
    var showCatForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedOutlinedButton(
                text = "সেবা বিভাগ (${services.size})",
                onClick = { showCategories = true },
                filledTint = showCategories,
                accentColor = if (showCategories) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AnimatedOutlinedButton(
                text = "সেবার অনুরোধ (${requests.size})",
                onClick = { showCategories = false },
                filledTint = !showCategories,
                accentColor = if (!showCategories) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        if (showCategories) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedOutlinedButton(
                    text = "নতুন বিভাগ",
                    onClick = { editingCat = null; showCatForm = true },
                    icon = Icons.Outlined.Add,
                    filledTint = true,
                    modifier = Modifier.weight(1f)
                )
                if (services.isEmpty()) {
                    AnimatedOutlinedButton(
                        text = "মূল ১২টি সেবা যুক্ত করুন",
                        onClick = onAddStandardTwelve,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (services.isEmpty()) {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.MedicalServices,
                            title = "কোনো সেবা বিভাগ নেই",
                            subtitle = "নতুন বিভাগ যোগ করুন অথবা 'মূল ১২টি সেবা যুক্ত করুন' বোতামে ট্যাপ করে ১২টি মৌলিক সেবা সংরক্ষণ করুন।"
                        )
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(services, key = { it.id }) { s ->
                        EmbossedCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(s.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(label = if (s.active) "সক্রিয়" else "বন্ধ", color = if (s.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { editingCat = s; showCatForm = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeleteCategory(s.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (requests.isEmpty()) {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.MedicalServices,
                            title = "কোনো সেবার অনুরোধ নেই",
                            subtitle = "সদস্যরা কোনো সেবার আবেদন করলে এখানে দেখা যাবে।"
                        )
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(requests, key = { it.id }) { r ->
                        EmbossedCard {
                            Text("${r.serviceTitle} — ${r.requesterName}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(r.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("স্থান: ${r.location} • ফোন: ${r.contactPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("in_review" to "পর্যালোচনা", "approved" to "অনুমোদন", "completed" to "সম্পন্ন", "rejected" to "বাতিল").forEach { (st, lbl) ->
                                    FilterChip(
                                        selected = r.status == st,
                                        onClick = { onUpdateRequestStatus(r.id, st) },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCatForm) {
        ServiceCategoryFormDialog(
            initial = editingCat,
            onDismiss = { showCatForm = false },
            onSave = { id, title, en, desc, icon, active, order ->
                onSaveCategory(id, title, en, desc, icon, active, order)
                showCatForm = false
            }
        )
    }
}
