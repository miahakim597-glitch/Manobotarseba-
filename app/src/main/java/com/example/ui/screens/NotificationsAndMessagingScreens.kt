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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.AppNotification
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemberDirectoryEntry
import com.example.data.model.OrganizationConfig
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.ImagePickerUploadField
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    notificationsEnabled: Boolean,
    hasSystemPermission: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onMarkRead: (AppNotification) -> Unit,
    canDelete: (AppNotification) -> Boolean = { false },
    onDeleteNotification: (AppNotification) -> Unit = {},
    onBack: () -> Unit
) {
    val active = notificationsEnabled && hasSystemPermission
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(tr("বিজ্ঞপ্তিসমূহ", "Notifications"), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("ফিরে যান", "Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                EmbossedCard(
                    containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (active) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (active) tr("নোটিফিকেশন চালু আছে", "Notifications On") else tr("নোটিফিকেশন বন্ধ আছে", "Notifications Off"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    active -> tr(
                                        "নতুন নোটিশ, রক্তের অনুরোধ ও বার্তা রিয়েল-টাইমে পাবেন। প্রতিদিন রাত ১২:০০টার পর ২৪ ঘণ্টার পুরোনো বিজ্ঞপ্তি স্বয়ংক্রিয়ভাবে মুছে যায়।",
                                        "Receive real-time alerts. Notifications auto-clear daily after 12:00 AM midnight."
                                    )
                                    notificationsEnabled && !hasSystemPermission -> tr("ডিভাইসের নোটিফিকেশন অনুমতি প্রয়োজন।", "Device notification permission is required.")
                                    else -> tr("জরুরি রক্তের অনুরোধ ও নোটিশ পেতে চালু করুন।", "Enable to receive urgent blood alerts and notices.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = onToggleNotifications,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    if (!hasSystemPermission && notificationsEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedOutlinedButton(
                            text = tr("সিস্টেম সেটিংস থেকে অনুমতি দিন", "Grant Permission in Settings"),
                            onClick = onOpenSystemSettings,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            filledTint = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.NotificationsNone,
                        title = tr("কোনো বিজ্ঞপ্তি নেই", "No Notifications"),
                        subtitle = tr("নতুন বার্তা, রক্তের অনুরোধ, নোটিশ বা পেমেন্ট আপডেট এখানে দেখা যাবে।", "New messages, blood requests, notices, and payment updates will appear here.")
                    )
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    EmbossedCard(
                        onClick = { if (!notif.read) onMarkRead(notif) },
                        containerColor = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(40.dp),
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
                                        tint = if (notif.type == "blood_request") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!notif.read) {
                                StatusPill(label = tr("নতুন", "New"), color = MaterialTheme.colorScheme.primary)
                            }
                            if (canDelete(notif)) {
                                IconButton(onClick = { onDeleteNotification(notif) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = tr("বিজ্ঞপ্তি মুছুন", "Delete Notification"),
                                        tint = MaterialTheme.colorScheme.error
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingHubScreen(
    selfUid: String,
    orgConfig: OrganizationConfig,
    conversationsState: UiState<List<Conversation>>,
    memberDirectoryState: UiState<List<MemberDirectoryEntry>>,
    activeConversationId: String?,
    activeMessagesState: UiState<List<ChatMessage>>,
    onSelectConversation: (String?) -> Unit,
    onStartChatWith: (MemberDirectoryEntry) -> Unit,
    onSendMessage: (Conversation, String, String) -> Unit,
    onMarkSeen: (String, List<ChatMessage>) -> Unit,
    onBack: () -> Unit
) {
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val activeConv = conversations.firstOrNull { it.id == activeConversationId }

    if (activeConv != null) {
        ChatThreadScreen(
            selfUid = selfUid,
            conversation = activeConv,
            orgConfig = orgConfig,
            messagesState = activeMessagesState,
            onSend = { text, img -> onSendMessage(activeConv, text, img) },
            onMarkSeen = { msgs -> onMarkSeen(activeConv.id, msgs) },
            onBack = { onSelectConversation(null) }
        )
        return
    }

    var showNewChatPicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(tr("অভ্যন্তরীণ বার্তা", "Messages"), style = MaterialTheme.typography.titleLarge) },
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
                .padding(horizontal = 16.dp)
        ) {
            AnimatedOutlinedButton(
                text = tr("নতুন কথোপকথন শুরু করুন", "Start New Chat"),
                onClick = { showNewChatPicker = true },
                icon = Icons.Outlined.AddComment,
                filledTint = true,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            when (conversationsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                is UiState.Error -> Text(conversationsState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    if (conversations.isEmpty()) {
                        BengaliEmptyState(
                            icon = Icons.AutoMirrored.Outlined.Chat,
                            title = tr("কোনো কথোপকথন নেই", "No Conversations Yet"),
                            subtitle = tr("সংগঠনের যেকোনো সদস্যের সাথে এক-থেকে-এক বার্তা আদান-প্রদান করতে উপরের বোতামে ট্যাপ করুন।", "Tap the button above to chat 1-on-1 with any organization member.")
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(conversations, key = { it.id }) { conv ->
                                val otherUid = conv.participantUids.firstOrNull { it != selfUid }.orEmpty()
                                val otherName = conv.participantNames[otherUid].orEmpty().ifBlank { tr("সদস্য", "Member") }
                                val otherPhoto = conv.participantPhotos[otherUid].orEmpty()
                                EmbossedCard(onClick = { onSelectConversation(conv.id) }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (otherPhoto.isNotBlank()) {
                                            AsyncImage(
                                                model = otherPhoto,
                                                contentDescription = otherName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(46.dp).clip(CircleShape)
                                            )
                                        } else {
                                            Surface(
                                                modifier = Modifier.size(46.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(otherName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = conv.lastMessage.ifBlank { tr("কথোপকথন শুরু করুন", "Start chatting") },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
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

    if (showNewChatPicker) {
        val members = (memberDirectoryState as? UiState.Success)?.data
            ?.filter { it.uid != selfUid && it.status == "active" }
            .orEmpty()
        AlertDialog(
            onDismissRequest = { showNewChatPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("সদস্য নির্বাচন করুন", "Select Member")) },
            text = {
                if (members.isEmpty()) {
                    Text(tr("অন্য কোনো সক্রিয় নিবন্ধিত সদস্য এখনো পাওয়া যায়নি।", "No other active registered members found yet."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(members, key = { it.uid }) { entry ->
                            EmbossedCard(
                                onClick = {
                                    showNewChatPicker = false
                                    onStartChatWith(entry)
                                }
                            ) {
                                Text(entry.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                val displayPos = entry.position.trim().takeIf {
                                    it.isNotBlank() && (entry.role != com.example.core.AppConstants.ROLE_MEMBER || it != "সাধারণ সদস্য")
                                } ?: tr("সেবাগ্রহীতা", "Service User")
                                Text(displayPos, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatPicker = false }) { Text(tr("বন্ধ করুন", "Close")) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatThreadScreen(
    selfUid: String,
    conversation: Conversation,
    orgConfig: OrganizationConfig,
    messagesState: UiState<List<ChatMessage>>,
    onSend: (String, String) -> Unit,
    onMarkSeen: (List<ChatMessage>) -> Unit,
    onBack: () -> Unit
) {
    val otherUid = conversation.participantUids.firstOrNull { it != selfUid }.orEmpty()
    val otherName = conversation.participantNames[otherUid].orEmpty().ifBlank { tr("সদস্য", "Member") }

    var messageText by remember { mutableStateOf("") }
    var attachedImageUrl by remember { mutableStateOf("") }
    var showImageDialog by remember { mutableStateOf(false) }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages) {
        if (messages.any { it.senderUid != selfUid && !it.seen }) {
            onMarkSeen(messages)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(otherName, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("ফিরে যান", "Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showImageDialog = true }) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = tr("ছবি যুক্ত করুন", "Attach image"),
                            tint = if (attachedImageUrl.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text(tr("বার্তা লিখুন...", "Type a message...")) },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank() || attachedImageUrl.isNotBlank()) {
                                onSend(messageText, attachedImageUrl)
                                messageText = ""
                                attachedImageUrl = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = tr("পাঠান", "Send"), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    ) { padding ->
        when (messagesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Text(messagesState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (messages.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding).padding(16.dp), Alignment.Center) {
                        Text(tr("এখনো কোনো বার্তা নেই। সালাম দিয়ে কথা শুরু করুন।", "No messages yet. Say hello to start."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                            val isMe = msg.senderUid == selfUid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.widthIn(max = 290.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        if (msg.imageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = msg.imageUrl,
                                                contentDescription = tr("সংযুক্ত ছবি", "Attached image"),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(160.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            if (msg.text.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        if (msg.text.isNotBlank()) {
                                            Text(
                                                msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMe) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.align(Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = formatTime(msg.createdAt?.toDate()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isMe) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = if (msg.seen) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                                                    contentDescription = if (msg.seen) "Seen" else "Sent",
                                                    tint = if (msg.seen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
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
    }

    if (showImageDialog) {
        AlertDialog(
            onDismissRequest = { showImageDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("বার্তায় ছবি যুক্ত করুন", "Attach Image to Message")) },
            text = {
                ImagePickerUploadField(
                    label = tr("ছবি বাছাই ও আপলোড", "Select & Upload Image"),
                    imageUrl = attachedImageUrl,
                    onImageUrlChange = { attachedImageUrl = it },
                    orgConfig = orgConfig
                )
            },
            confirmButton = {
                TextButton(onClick = { showImageDialog = false }) { Text(tr("সম্পন্ন", "Done"), color = MaterialTheme.colorScheme.primary) }
            }
        )
    }
}

private fun formatTime(date: Date?): String {
    if (date == null) return "..."
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)
}
