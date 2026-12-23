package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.HelpPost
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.ImagePickerUploadField
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Locale

private val HELP_CATEGORIES = listOf(
    "medical" to ("চিকিৎসা" to "Medical"),
    "food" to ("খাদ্য ও ত্রাণ" to "Food & Relief"),
    "financial" to ("আর্থিক সহায়তা" to "Financial Aid"),
    "education" to ("শিক্ষা" to "Education"),
    "shelter" to ("আশ্রয় / বাসস্থান" to "Shelter"),
    "emergency" to ("জরুরি উদ্ধার" to "Emergency"),
    "general" to ("সাধারণ সহায়তা" to "General Help")
)

private val HELP_URGENCIES = listOf(
    "critical" to ("অতি জরুরি" to "Critical"),
    "urgent" to ("জরুরি" to "Urgent"),
    "normal" to ("সাধারণ" to "Normal")
)

@Composable
private fun helpCategoryLabel(key: String): String {
    val pair = HELP_CATEGORIES.firstOrNull { it.first == key }?.second ?: ("সাধারণ সহায়তা" to "General Help")
    return tr(pair.first, pair.second)
}

@Composable
private fun helpUrgencyLabel(key: String): String {
    val pair = HELP_URGENCIES.firstOrNull { it.first == key }?.second ?: ("জরুরি" to "Urgent")
    return tr(pair.first, pair.second)
}

private fun dialPhoneNumber(context: Context, phone: String) {
    val cleaned = phone.trim().replace(Regex("[^+0-9]"), "")
    if (cleaned.isNotBlank()) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
        }
    }
}

private fun shareHelpPost(context: Context, post: HelpPost) {
    val header = post.title.ifBlank { "মানবিক সহায়তার অনুরোধ" }
    val locLine = if (post.location.isNotBlank()) "\nএলাকা: ${post.location}" else ""
    val shareText = buildString {
        append("মানবতার সেবা — সহায়তার আহ্বান\n")
        append(header)
        append("\n\nসমস্যা: ${post.problemDescription}")
        append(locLine)
        append("\nযোগাযোগ (কল করুন): ${post.contactPhone}")
        append("\nপোস্ট করেছেন: ${post.authorName}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
    }
}

private fun formatHelpPostTime(post: HelpPost): String {
    val ts = post.createdAt ?: return ""
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    return sdf.format(ts.toDate())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpPostsScreen(
    isLoggedIn: Boolean,
    userProfile: UserProfile?,
    orgConfig: OrganizationConfig,
    helpPostsState: UiState<List<HelpPost>>,
    onRequireAuth: (Boolean) -> Unit,
    onSaveHelpPost: (
        postId: String?,
        title: String,
        problemDescription: String,
        contactPhone: String,
        location: String,
        category: String,
        urgency: String,
        imageUrl: String,
        status: String,
        onError: () -> Unit,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateHelpPostStatus: (postId: String, newStatus: String) -> Unit,
    onDeleteHelpPost: (postId: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    var selectedFilter by remember { mutableStateOf("all") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<HelpPost?>(null) }
    var postToDelete by remember { mutableStateOf<HelpPost?>(null) }
    var zoomedPost by remember { mutableStateOf<HelpPost?>(null) }

    val canModerate = userProfile != null && (
        userProfile.isSuperAdmin ||
            userProfile.hasPermission("manage_services") ||
            userProfile.hasPermission("manage_activities")
        )

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surface),
                title = {
                    Column {
                        Text(
                            text = tr("সহায়তার ছবি পোস্ট", "Help Photo Posts"),
                            style = MaterialTheme.typography.titleMedium,
                            color = onSurface
                        )
                        Text(
                            text = tr("ছবি দেখুন, সমস্যা জানুন ও কল করে সাহায্য করুন", "View photos, read issues & call to help"),
                            style = MaterialTheme.typography.labelSmall,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("help_posts_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("পেছনে যান", "Go back"),
                            tint = onSurface
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (isLoggedIn) {
                        editingPost = null
                        showCreateDialog = true
                    } else {
                        onRequireAuth(false)
                    }
                },
                containerColor = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null
                    )
                },
                text = { Text(tr("সহায়তার পোস্ট", "Post for Help")) },
                modifier = Modifier.testTag("help_posts_create_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(bg)
        ) {
            val filters = listOf(
                "all" to tr("সব", "All"),
                "open" to tr("চলমান", "Open"),
                "urgent" to tr("জরুরি", "Urgent"),
                "helped" to tr("সাহায্য সম্পন্ন", "Helped"),
                "medical" to tr("চিকিৎসা", "Medical"),
                "food" to tr("খাদ্য ও ত্রাণ", "Food"),
                "financial" to tr("আর্থিক", "Financial"),
                "education" to tr("শিক্ষা", "Education"),
                "shelter" to tr("আশ্রয়", "Shelter"),
                "emergency" to tr("উদ্ধার", "Emergency")
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters, key = { it.first }) { (key, label) ->
                    val selected = selectedFilter == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("help_filter_$key")
                    )
                }
            }

            when (helpPostsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = primary)
                }

                is UiState.Error -> Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BengaliEmptyState(
                        icon = Icons.Outlined.VolunteerActivism,
                        title = tr("পোস্ট লোড করতে সমস্যা হয়েছে", "Could Not Load Posts"),
                        subtitle = helpPostsState.message
                    )
                }

                is UiState.Success -> {
                    val allPosts = helpPostsState.data
                    val filtered = remember(allPosts, selectedFilter) {
                        when (selectedFilter) {
                            "all" -> allPosts
                            "open" -> allPosts.filter { it.status == "open" }
                            "helped" -> allPosts.filter { it.status == "helped" }
                            "urgent" -> allPosts.filter { it.status == "open" && (it.urgency == "critical" || it.urgency == "urgent") }
                            else -> allPosts.filter { it.category == selectedFilter }
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BengaliEmptyState(
                                icon = Icons.Outlined.AddPhotoAlternate,
                                title = if (allPosts.isEmpty()) {
                                    tr("এখনো কোনো সহায়তার পোস্ট নেই", "No Help Posts Yet")
                                } else {
                                    tr("এই ফিল্টারে কোনো পোস্ট পাওয়া যায়নি", "No Posts Match This Filter")
                                },
                                subtitle = tr(
                                    "কারো সাহায্য প্রয়োজন হলে ছবি, সমস্যা ও মোবাইল নম্বর দিয়ে পোস্ট করুন—সবাই দেখে সরাসরি কল করে সাহায্য করতে পারবে।",
                                    "Share a photo, problem description, and phone number so anyone can call and help."
                                ),
                                actionLabel = tr("প্রথম পোস্ট করুন", "Create Help Post"),
                                onAction = {
                                    if (isLoggedIn) {
                                        editingPost = null
                                        showCreateDialog = true
                                    } else {
                                        onRequireAuth(false)
                                    }
                                }
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = primary.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.VolunteerActivism,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = tr(
                                                "যেকোনো সাধারণ ব্যবহারকারীও সাহায্য চেয়ে ছবি পোস্ট করতে পারবেন। ছবিতে ট্যাপ করে বড় করে দেখুন ও 'কল করুন' বাটনে ট্যাপ করুন।",
                                                "Any general user can post a photo requesting help. Tap a photo to zoom and tap Call to reach them directly."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurface
                                        )
                                    }
                                }
                            }

                            items(filtered, key = { it.id }) { post ->
                                val isOwner = userProfile != null && post.authorUid == userProfile.uid
                                val canEditOrDelete = isOwner || canModerate
                                HelpPostCard(
                                    post = post,
                                    canManage = canEditOrDelete,
                                    onZoomPhoto = { zoomedPost = post },
                                    onCall = { dialPhoneNumber(context, post.contactPhone) },
                                    onShare = { shareHelpPost(context, post) },
                                    onEdit = {
                                        editingPost = post
                                        showCreateDialog = true
                                    },
                                    onToggleStatus = {
                                        val next = if (post.status == "helped") "open" else "helped"
                                        onUpdateHelpPostStatus(post.id, next)
                                    },
                                    onDelete = { postToDelete = post }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && isLoggedIn) {
        HelpPostFormDialog(
            existing = editingPost,
            defaultPhone = userProfile?.phone.orEmpty(),
            defaultLocation = userProfile?.address.orEmpty(),
            orgConfig = orgConfig,
            onDismiss = {
                showCreateDialog = false
                editingPost = null
            },
            onSubmit = { title, desc, phone, loc, cat, urg, img, status, onDone, onErr ->
                onSaveHelpPost(
                    editingPost?.id,
                    title,
                    desc,
                    phone,
                    loc,
                    cat,
                    urg,
                    img,
                    status,
                    onErr
                ) {
                    onDone()
                    showCreateDialog = false
                    editingPost = null
                }
            }
        )
    }

    zoomedPost?.let { post ->
        Dialog(
            onDismissRequest = { zoomedPost = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f)),
                color = Color.Black
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = post.title.ifBlank { post.authorName },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { zoomedPost = null },
                            modifier = Modifier.testTag("help_zoom_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = tr("বন্ধ করুন", "Close"),
                                tint = Color.White
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = post.imageUrl,
                            contentDescription = post.title.ifBlank { post.problemDescription },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = post.problemDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Button(
                            onClick = { dialPhoneNumber(context, post.contactPhone) },
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("help_zoom_call_btn")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("কল করুন: ${post.contactPhone}", "Call: ${post.contactPhone}"))
                        }
                    }
                }
            }
        }
    }

    postToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            containerColor = surface,
            title = { Text(tr("পোস্ট মুছে ফেলবেন?", "Delete Help Post?"), color = onSurface) },
            text = {
                Text(
                    text = tr(
                        "এই সহায়তার পোস্টটি স্থায়ীভাবে মুছে যাবে।",
                        "This help post will be permanently deleted."
                    ),
                    color = onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = target.id
                        postToDelete = null
                        onDeleteHelpPost(id)
                    },
                    modifier = Modifier.testTag("help_confirm_delete_btn")
                ) {
                    Text(tr("মুছে ফেলুন", "Delete"), color = errorCol)
                }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) {
                    Text(tr("বাতিল", "Cancel"), color = onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun HelpPostCard(
    post: HelpPost,
    canManage: Boolean,
    onZoomPhoto: () -> Unit,
    onCall: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val urgencyColor = when (post.urgency) {
        "critical" -> errorCol
        "urgent" -> secondary
        else -> primary
    }
    val isHelped = post.status == "helped"

    EmbossedCard(modifier = Modifier.fillMaxWidth()) {
        // Author & Status Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (post.authorPhotoUrl.isNotBlank()) {
                AsyncImage(
                    model = post.authorPhotoUrl,
                    contentDescription = post.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorName.ifBlank { tr("সদস্য", "Member") },
                    style = MaterialTheme.typography.titleSmall,
                    color = onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val ts = formatHelpPostTime(post)
                Text(
                    text = if (ts.isNotBlank()) "${helpCategoryLabel(post.category)} • $ts"
                    else helpCategoryLabel(post.category),
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            StatusPill(
                label = if (isHelped) tr("সাহায্য সম্পন্ন", "Helped") else helpUrgencyLabel(post.urgency),
                color = if (isHelped) primary else urgencyColor
            )
        }

        // Uploaded Photo (tappable to view fullscreen)
        if (post.imageUrl.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onZoomPhoto)
                    .testTag("help_post_image_${post.id}")
            ) {
                AsyncImage(
                    model = post.imageUrl,
                    contentDescription = post.title.ifBlank { post.problemDescription },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = tr("বড় করে দেখুন", "Tap to zoom"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Title & Problem Description
        Spacer(modifier = Modifier.height(10.dp))
        if (post.title.isNotBlank()) {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        Text(
            text = post.problemDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = onSurface
        )

        // Location & Phone meta
        if (post.location.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = post.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVariant
                )
            }
        }

        // Prominent 1-tap Call & Share Row
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCall,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isHelped) secondary else primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("help_post_call_btn_${post.id}")
            ) {
                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("কল করুন • ${post.contactPhone}", "Call • ${post.contactPhone}"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("help_post_share_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = tr("শেয়ার করুন", "Share post"),
                        tint = secondary
                    )
                }
            }
        }

        // Author / Admin Management Controls
        if (canManage) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleStatus,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("help_post_status_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isHelped) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isHelped) tr("চলমান করুন", "Reopen") else tr("সাহায্য সম্পন্ন", "Mark Helped"),
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("help_post_edit_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = tr("সম্পাদনা", "Edit post"),
                        tint = secondary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("help_post_delete_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = tr("মুছে ফেলুন", "Delete post"),
                        tint = errorCol
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelpPostFormDialog(
    existing: HelpPost?,
    defaultPhone: String,
    defaultLocation: String,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        problemDescription: String,
        contactPhone: String,
        location: String,
        category: String,
        urgency: String,
        imageUrl: String,
        status: String,
        onDone: () -> Unit,
        onError: () -> Unit
    ) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var problemDescription by remember(existing) { mutableStateOf(existing?.problemDescription.orEmpty()) }
    var contactPhone by remember(existing) { mutableStateOf(existing?.contactPhone ?: defaultPhone) }
    var location by remember(existing) { mutableStateOf(existing?.location ?: defaultLocation) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "general") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var urgency by remember(existing) { mutableStateOf(existing?.urgency ?: "urgent") }
    var imageUrl by remember(existing) { mutableStateOf(existing?.imageUrl.orEmpty()) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errDesc = tr("অনুগ্রহ করে কী সমস্যা হয়েছে তা বিস্তারিত লিখুন।", "Please describe what happened.")
    val errPhone = tr("অনুগ্রহ করে যোগাযোগের সঠিক মোবাইল নম্বর দিন।", "Please enter a valid contact phone number.")
    val errWait = tr("ছবি প্রস্তুত হচ্ছে, একটু অপেক্ষা করুন।", "Photo is still processing, please wait.")

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (existing == null) tr("সহায়তার জন্য ছবি পোস্ট করুন", "Post a Help Request Photo")
                else tr("পোস্ট সম্পাদনা করুন", "Edit Help Post"),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ImagePickerUploadField(
                    label = tr("সমস্যার ছবি যুক্ত করুন (গ্যালারি থেকে)", "Attach Problem Photo"),
                    imageUrl = imageUrl,
                    onImageUrlChange = { imageUrl = it; errorMessage = null },
                    orgConfig = orgConfig,
                    onPendingLocalSelectionChange = { isUploadingPhoto = it }
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr("শিরোনাম (ঐচ্ছিক)", "Headline (Optional)")) },
                    placeholder = { Text(tr("যেমন: জরুরি চিকিৎসার সাহায্য প্রয়োজন", "e.g., Urgent medical help needed")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("help_post_title_input")
                )

                OutlinedTextField(
                    value = problemDescription,
                    onValueChange = { problemDescription = it; errorMessage = null },
                    label = { Text(tr("কী সমস্যা হয়েছে? বিস্তারিত লিখুন *", "Describe the problem *")) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("help_post_desc_input")
                )

                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it; errorMessage = null },
                    label = { Text(tr("কল করার মোবাইল নম্বর *", "Contact Phone Number *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("help_post_phone_input")
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(tr("এলাকা / ঠিকানা (ঐচ্ছিক)", "Location / Area (Optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("help_post_location_input")
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = helpCategoryLabel(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr("সহায়তার ধরন", "Category")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        HELP_CATEGORIES.forEach { (key, labels) ->
                            DropdownMenuItem(
                                text = { Text(tr(labels.first, labels.second)) },
                                onClick = {
                                    category = key
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = tr("জরুরি মাত্রা", "Urgency Level"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HELP_URGENCIES.forEach { (key, labels) ->
                            FilterChip(
                                selected = urgency == key,
                                onClick = { urgency = key },
                                label = { Text(tr(labels.first, labels.second), maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (isSubmitting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("পোস্ট সংরক্ষণ হচ্ছে...", "Publishing post..."), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting && !isUploadingPhoto,
                onClick = {
                    val cleanDesc = problemDescription.trim()
                    val cleanPhone = contactPhone.trim()
                    when {
                        isUploadingPhoto -> errorMessage = errWait
                        cleanDesc.isBlank() -> errorMessage = errDesc
                        cleanPhone.length < 3 -> errorMessage = errPhone
                        else -> {
                            isSubmitting = true
                            errorMessage = null
                            onSubmit(
                                title,
                                cleanDesc,
                                cleanPhone,
                                location,
                                category,
                                urgency,
                                imageUrl,
                                existing?.status ?: "open",
                                { isSubmitting = false },
                                { isSubmitting = false }
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("help_post_submit_btn")
            ) {
                Text(
                    text = if (existing == null) tr("প্রকাশ করুন", "Publish") else tr("হালনাগাদ করুন", "Update"),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
