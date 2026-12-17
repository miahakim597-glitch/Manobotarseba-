package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Payments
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.NotificationRetention
import com.example.core.tr
import com.example.data.model.AppNotification
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminNotificationsPane(
    notifications: List<AppNotification>,
    allUsers: List<UserProfile> = emptyList(),
    onDeleteNotification: (String) -> Unit,
    onPurgeExpiredNotifications: () -> Unit,
    onClearAllNotifications: () -> Unit,
    onSendNotification: (String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, done -> done() },
    onAutoCheckExpired: () -> Unit = {}
) {
    var confirmClearAll by remember { mutableStateOf(false) }
    var showSendDialog by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorCol = MaterialTheme.colorScheme.error
    val timeFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH) }

    LaunchedEffect(Unit) {
        onAutoCheckExpired()
    }
    LaunchedEffect(notifications.size) {
        onAutoCheckExpired()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmbossedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AutoDelete,
                            contentDescription = null,
                            tint = primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("নোটিফিকেশন নিয়ন্ত্রণ ও অটো-রিমুভ", "Notification Control & Auto-Removal"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            "প্রতিদিন রাত ১২:০০টার পর ২৪ ঘণ্টার পুরোনো বিজ্ঞপ্তি স্বয়ংক্রিয়ভাবে রিমুভ হয়। এখান থেকে নতুন বিজ্ঞপ্তি পাঠাতে এবং যেকোনো বিজ্ঞপ্তি মুছতে পারবেন।",
                            "Notifications older than midnight / 24h auto-remove daily at 12:00 AM. You can send new alerts or remove any item anytime."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            AnimatedOutlinedButton(
                text = tr("নতুন বিজ্ঞপ্তি পাঠান", "Send New Notification"),
                onClick = { showSendDialog = true },
                icon = Icons.AutoMirrored.Outlined.Send,
                filledTint = true,
                accentColor = primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_send_notification_btn")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedOutlinedButton(
                    text = tr("পুরোনো পরিষ্কার", "Purge Expired"),
                    onClick = onPurgeExpiredNotifications,
                    icon = Icons.Outlined.AutoDelete,
                    accentColor = secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_purge_expired_notifications_btn")
                )
                AnimatedOutlinedButton(
                    text = tr("সব মুছুন (${notifications.size})", "Clear All (${notifications.size})"),
                    onClick = { if (notifications.isNotEmpty()) confirmClearAll = true },
                    icon = Icons.Outlined.DeleteSweep,
                    filledTint = notifications.isNotEmpty(),
                    accentColor = errorCol,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_clear_all_notifications_btn")
                )
            }
        }

        if (notifications.isEmpty()) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.NotificationsNone,
                        title = tr("কোনো সক্রিয় বিজ্ঞপ্তি নেই", "No Notifications"),
                        subtitle = tr(
                            "নতুন নোটিশ, রক্তের অনুরোধ বা সিস্টেম বিজ্ঞপ্তি তৈরি হলে এখানে দেখা যাবে এবং প্রয়োজনে মুছে ফেলা যাবে।",
                            "System notifications appear here and can be removed anytime."
                        )
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    val isToday = NotificationRetention.isActiveToday(notif)
                    val timeLabel = notif.createdAt?.toDate()?.let { timeFmt.format(it) }.orEmpty()
                    val audienceLabel = if (notif.targetUid == "all_members") {
                        tr("সকল সদস্য", "All Members")
                    } else {
                        val userMatch = allUsers.firstOrNull { it.uid == notif.targetUid }?.name
                        if (!userMatch.isNullOrBlank()) userMatch else tr("ব্যক্তিগত", "Direct")
                    }

                    EmbossedCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when (notif.type) {
                                            "message" -> Icons.AutoMirrored.Outlined.Chat
                                            "blood_request" -> Icons.Outlined.Bloodtype
                                            "event" -> Icons.Outlined.Event
                                            "payment_update" -> Icons.Outlined.Payments
                                            else -> Icons.Outlined.Campaign
                                        },
                                        contentDescription = null,
                                        tint = if (notif.type == "blood_request") tertiary else primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusPill(
                                        label = if (isToday) tr("আজকের", "Active") else tr("মেয়াদোত্তীর্ণ", "Expired"),
                                        color = if (isToday) primary else tertiary
                                    )
                                }
                                if (notif.body.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = notif.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildList {
                                        add(audienceLabel)
                                        if (timeLabel.isNotBlank()) add(timeLabel)
                                    }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondary
                                )
                            }
                            IconButton(
                                onClick = { onDeleteNotification(notif.id) },
                                modifier = Modifier.testTag("admin_delete_notification_${notif.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = tr("বিজ্ঞপ্তি মুছুন", "Delete Notification"),
                                    tint = errorCol
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("সকল বিজ্ঞপ্তি মুছে ফেলবেন?", "Clear All Notifications?")) },
            text = {
                Text(
                    tr(
                        "অ্যাডমিন প্যানেল থেকে সকল (${notifications.size}টি) বিজ্ঞপ্তি স্থায়ীভাবে মুছে যাবে।",
                        "This will permanently remove all ${notifications.size} notification(s)."
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearAll = false
                        onClearAllNotifications()
                    }
                ) {
                    Text(tr("সব মুছুন", "Clear All"), color = errorCol)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) {
                    Text(tr("বাতিল", "Cancel"))
                }
            }
        )
    }

    if (showSendDialog) {
        SendNotificationDialog(
            allUsers = allUsers,
            onDismiss = { showSendDialog = false },
            onSend = { title, body, type, targetUid ->
                onSendNotification(title, body, type, targetUid) {
                    showSendDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SendNotificationDialog(
    allUsers: List<UserProfile>,
    onDismiss: () -> Unit,
    onSend: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("announcement") }
    var targetUid by remember { mutableStateOf("all_members") }
    var targetExpanded by remember { mutableStateOf(false) }

    val selectedTargetLabel = if (targetUid == "all_members") {
        tr("সকল সদস্য", "All Members")
    } else {
        allUsers.firstOrNull { it.uid == targetUid }?.let { "${it.name} (${it.phone.ifBlank { it.email }})" }
            ?: tr("সকল সদস্য", "All Members")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("নতুন বিজ্ঞপ্তি পাঠান", "Send Notification")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = targetExpanded,
                    onExpandedChange = { targetExpanded = !targetExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedTargetLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr("প্রাপক", "Recipient")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = targetExpanded,
                        onDismissRequest = { targetExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(tr("সকল সদস্য (All Members)", "All Members")) },
                            onClick = {
                                targetUid = "all_members"
                                targetExpanded = false
                            }
                        )
                        allUsers.filter { it.status == "active" }.forEach { user ->
                            DropdownMenuItem(
                                text = { Text("${user.name} • ${user.phone.ifBlank { user.email }}") },
                                onClick = {
                                    targetUid = user.uid
                                    targetExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(tr("বিজ্ঞপ্তির ধরন", "Type"), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = type == "announcement",
                        onClick = { type = "announcement" },
                        label = { Text(tr("ঘোষণা", "Announcement")) }
                    )
                    FilterChip(
                        selected = type == "notice",
                        onClick = { type = "notice" },
                        label = { Text(tr("নোটিশ", "Notice")) }
                    )
                    FilterChip(
                        selected = type == "event",
                        onClick = { type = "event" },
                        label = { Text(tr("ইভেন্ট", "Event")) }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 150) title = it },
                    label = { Text(tr("শিরোনাম *", "Title *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("send_notif_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 500) body = it },
                    label = { Text(tr("বিজ্ঞপ্তির বার্তা *", "Message *")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("send_notif_body_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && body.isNotBlank(),
                onClick = { onSend(title, body, type, targetUid) },
                modifier = Modifier.testTag("confirm_send_notif_btn")
            ) {
                Text(tr("পাঠান", "Send"), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
