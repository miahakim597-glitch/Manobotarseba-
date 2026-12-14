package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.HumanitarianActivity
import com.example.data.model.NoticeItem
import com.example.data.model.OrganizationConfig
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.admin.ActivityFormDialog

@Composable
fun ActivitiesScreen(
    activitiesState: UiState<List<HumanitarianActivity>>,
    canManageActivities: Boolean = false,
    orgConfig: OrganizationConfig = OrganizationConfig(),
    onSaveActivity: ((String?, String, String, String, String, List<String>, String, String, Long, Long, Double, String, () -> Unit) -> Unit)? = null
) {
    var statusFilter by remember { mutableStateOf("all") }
    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<HumanitarianActivity?>(null) }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = statusFilter == "all", onClick = { statusFilter = "all" }, label = { Text(tr("সব কার্যক্রম", "All")) })
                FilterChip(selected = statusFilter == "ongoing", onClick = { statusFilter = "ongoing" }, label = { Text(tr("চলমান", "Ongoing")) })
                FilterChip(selected = statusFilter == "completed", onClick = { statusFilter = "completed" }, label = { Text(tr("সম্পন্ন", "Completed")) })
            }

            when (activitiesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = primary)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                    Text(activitiesState.message, color = errorCol)
                }
                is UiState.Success -> {
                    val filtered = activitiesState.data.filter {
                        statusFilter == "all" || it.status == statusFilter
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                            BengaliEmptyState(
                                icon = Icons.Outlined.VolunteerActivism,
                                title = tr("কোনো মানবিক কার্যক্রম পাওয়া যায়নি", "No Activities Found"),
                                subtitle = if (canManageActivities) {
                                    tr("নিচের 'কার্যক্রম পোস্ট' বাটনে ট্যাপ করে ছবিসহ নতুন কার্যক্রম যুক্ত করুন।", "Tap 'Post Activity' below to add a new activity with photos.")
                                } else {
                                    tr("অ্যাডমিন প্যানেল থেকে নতুন কার্যক্রম যুক্ত হলে এখানে দেখা যাবে।", "New activities posted by admins will appear here.")
                                }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 16.dp,
                                end = 16.dp,
                                bottom = if (canManageActivities && onSaveActivity != null) 88.dp else 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { act ->
                                val allImages = remember(act.imageUrl, act.galleryUrls) {
                                    (listOf(act.imageUrl) + act.galleryUrls).map { it.trim() }.filter { it.isNotBlank() }.distinct()
                                }
                                EmbossedCard {
                                    if (allImages.size == 1) {
                                        Surface(
                                            onClick = { previewPhotoUrl = allImages.first() },
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            AsyncImage(
                                                model = allImages.first(),
                                                contentDescription = act.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(170.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                    } else if (allImages.size > 1) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(allImages) { url ->
                                                Surface(
                                                    onClick = { previewPhotoUrl = url },
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    AsyncImage(
                                                        model = url,
                                                        contentDescription = act.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .width(220.dp)
                                                            .height(155.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(tr("ফটো গ্যালারি (${allImages.size}টি ছবি • বড় দেখতে ট্যাপ করুন)", "Photo Gallery (${allImages.size} photos • tap to enlarge)"), style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = act.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(
                                                label = if (act.status == "completed") tr("সম্পন্ন", "Completed") else tr("চলমান", "Ongoing"),
                                                color = if (act.status == "completed") primary else secondary
                                            )
                                            if (canManageActivities && onSaveActivity != null) {
                                                IconButton(
                                                    onClick = {
                                                        editingActivity = act
                                                        showActivityDialog = true
                                                    },
                                                    modifier = Modifier.testTag("edit_activity_button_${act.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Edit,
                                                        contentDescription = tr("কার্যক্রম সম্পাদনা", "Edit activity"),
                                                        tint = secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(act.category, style = MaterialTheme.typography.labelMedium, color = primary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(act.description, style = MaterialTheme.typography.bodyMedium, color = onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = onSurfaceVariant, modifier = Modifier.height(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(act.date, style = MaterialTheme.typography.bodySmall, color = onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = onSurfaceVariant, modifier = Modifier.height(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(act.location, style = MaterialTheme.typography.bodySmall, color = onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = tr(
                                            "অংশগ্রহণকারী: ${act.participants} জন • উপকারভোগী: ${act.beneficiaries} জন • বাজেট: ৳${act.budget.toInt()}",
                                            "Participants: ${act.participants} • Beneficiaries: ${act.beneficiaries} • Budget: ৳${act.budget.toInt()}"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canManageActivities && onSaveActivity != null) {
            ExtendedFloatingActionButton(
                onClick = {
                    editingActivity = null
                    showActivityDialog = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(tr("কার্যক্রম পোস্ট", "Post Activity")) },
                containerColor = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_activity_fab")
            )
        }
    }

    if (showActivityDialog && canManageActivities && onSaveActivity != null) {
        ActivityFormDialog(
            initial = editingActivity,
            orgConfig = orgConfig,
            onDismiss = {
                showActivityDialog = false
                editingActivity = null
            },
            onSave = { id, title, desc, cat, img, gal, dt, loc, part, ben, bud, st ->
                onSaveActivity(id, title, desc, cat, img, gal, dt, loc, part, ben, bud, st) {
                    showActivityDialog = false
                    editingActivity = null
                }
            }
        )
    }

    if (previewPhotoUrl != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { previewPhotoUrl = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("কার্যক্রমের ছবি", "Activity Photo")) },
            text = {
                AsyncImage(
                    model = previewPhotoUrl,
                    contentDescription = "বড় ছবি",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { previewPhotoUrl = null }) {
                    Text(tr("বন্ধ করুন", "Close"), color = primary)
                }
            }
        )
    }
}

@Composable
fun NoticesScreen(
    noticesState: UiState<List<NoticeItem>>
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    var typeFilter by remember { mutableStateOf("all") }
    val types = listOf(
        "all" to tr("সব", "All"),
        "notice" to tr("নোটিশ", "Notice"),
        "announcement" to tr("ঘোষণা", "Announcement"),
        "meeting" to tr("মিটিং", "Meeting"),
        "event" to tr("ইভেন্ট", "Event"),
        "activity_update" to tr("কার্যক্রম আপডেট", "Updates")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(types) { (key, label) ->
                FilterChip(
                    selected = typeFilter == key,
                    onClick = { typeFilter = key },
                    label = { Text(label) }
                )
            }
        }

        when (noticesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = primary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                Text(noticesState.message, color = errorCol)
            }
            is UiState.Success -> {
                val filtered = noticesState.data.filter {
                    typeFilter == "all" || it.type == typeFilter
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Campaign,
                            title = tr("কোনো নোটিশ বা ইভেন্ট নেই", "No Notices or Events"),
                            subtitle = tr("সংগঠনের নতুন ঘোষণা, মিটিং ও ইভেন্টগুলো এখানে প্রকাশিত হবে।", "Organization announcements, meetings, and events will appear here.")
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { notice ->
                            EmbossedCard {
                                if (notice.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = notice.imageUrl,
                                        contentDescription = notice.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (notice.pinned) {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = "পিন করা",
                                                tint = primary,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = notice.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = onSurface
                                        )
                                    }
                                    StatusPill(label = noticeTypeLabel(notice.type), color = secondary)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(notice.body, style = MaterialTheme.typography.bodyMedium, color = onSurfaceVariant)
                                if (notice.eventDate.isNotBlank() || notice.location.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = listOfNotNull(
                                            notice.eventDate.takeIf { it.isNotBlank() }?.let { "তারিখ: $it" },
                                            notice.location.takeIf { it.isNotBlank() }?.let { "স্থান: $it" }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = tr("প্রকাশক: ${notice.authorName.ifBlank { "সংগঠন অ্যাডমিন" }}", "Published by: ${notice.authorName.ifBlank { "Org Admin" }}"),
                                    style = MaterialTheme.typography.labelSmall,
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
