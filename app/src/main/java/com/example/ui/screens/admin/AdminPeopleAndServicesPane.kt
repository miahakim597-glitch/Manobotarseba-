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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

@Composable
fun AdminPeoplePane(
    members: List<OrgMember>,
    volunteers: List<Volunteer>,
    volunteerLogs: List<VolunteerLog>,
    joinApplications: List<JoinApplication>,
    orgConfig: OrganizationConfig,
    onSaveMember: (String?, String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onSaveVolunteer: (String?, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteVolunteer: (String) -> Unit,
    onLogVolunteerAttendance: (Volunteer, String, String, Long, String) -> Unit,
    onProcessJoinApplication: (JoinApplication, Boolean) -> Unit
) {
    val context = LocalContext.current
    var peopleTab by remember { mutableIntStateOf(0) } // 0 = members, 1 = volunteers, 2 = applications
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    var editingMember by remember { mutableStateOf<OrgMember?>(null) }
    var showMemberForm by remember { mutableStateOf(false) }
    var editingVolunteer by remember { mutableStateOf<Volunteer?>(null) }
    var showVolunteerForm by remember { mutableStateOf(false) }
    var attendanceVolunteer by remember { mutableStateOf<Volunteer?>(null) }

    var idCardMember by remember { mutableStateOf<OrgMember?>(null) }
    var idCardVolunteer by remember { mutableStateOf<Volunteer?>(null) }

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
                                    }
                                    StatusPill(
                                        label = if (v.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
                                        color = if (v.status == "active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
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
                if (joinApplications.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.PersonAdd,
                                title = "কোনো যোগদানের আবেদন নেই",
                                subtitle = "সদস্য বা স্বেচ্ছাসেবক হওয়ার নতুন আবেদন এখানে দেখা যাবে।"
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(joinApplications, key = { it.id }) { app ->
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.applicantName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            "${if (app.applyType == "member") "সদস্য আবেদন" else "স্বেচ্ছাসেবক আবেদন"} • রক্ত: ${app.bloodGroup}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text("ফোন: ${app.phone} • ${app.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (app.skills.isNotBlank()) {
                                            Text("দক্ষতা: ${app.skills}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (app.reason.isNotBlank()) {
                                            Text("মন্তব্য: ${app.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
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
                                if (app.status == "pending") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedOutlinedButton(
                                            text = "অনুমোদন",
                                            onClick = { onProcessJoinApplication(app, true) },
                                            icon = Icons.Outlined.CheckCircle,
                                            filledTint = true,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        AnimatedOutlinedButton(
                                            text = "প্রত্যাখ্যান",
                                            onClick = { onProcessJoinApplication(app, false) },
                                            icon = Icons.Outlined.Close,
                                            accentColor = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.weight(1f)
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
            onSave = { id, name, photo, phone, skills, avail, bg, joinDate, st ->
                onSaveVolunteer(id, name, photo, phone, skills, avail, bg, joinDate, st)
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

    idCardMember?.let { m ->
        DigitalIdCardDialog(
            name = m.name,
            roleOrPosition = m.position.ifBlank { "সদস্য" },
            bloodGroup = m.bloodGroup,
            phone = m.phone,
            memberCode = m.id,
            photoUrl = m.photoURL,
            statusLabel = if (m.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
            extraLine = if (m.joiningDate.isNotBlank()) "যোগদান: ${m.joiningDate}" else "",
            onDismiss = { idCardMember = null }
        )
    }

    idCardVolunteer?.let { v ->
        DigitalIdCardDialog(
            name = v.name,
            roleOrPosition = "স্বেচ্ছাসেবক (${v.badgeLevel.ifBlank { "সক্রিয়" }})",
            bloodGroup = v.bloodGroup,
            phone = v.phone,
            memberCode = v.id,
            photoUrl = v.photoURL,
            statusLabel = if (v.status == "active") "সক্রিয়" else "নিষ্ক্রিয়",
            extraLine = "কার্যক্রম: ${v.eventsParticipated}টি • ${v.totalHours} ঘণ্টা",
            onDismiss = { idCardVolunteer = null }
        )
    }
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
