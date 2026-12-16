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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill

@Composable
fun AdminRbacAndSettingsPane(
    currentUser: UserProfile,
    allUsers: List<UserProfile>,
    orgConfig: OrganizationConfig,
    onUpdateUserRole: (String, String, List<String>, String, String) -> Unit,
    onSaveOrgConfig: (OrganizationConfig) -> Unit
) {
    var showSettings by remember { mutableStateOf(!currentUser.isSuperAdmin) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (currentUser.isSuperAdmin) {
                AnimatedOutlinedButton(
                    text = "অ্যাডমিন ও অনুমতি (${allUsers.size})",
                    onClick = { showSettings = false },
                    filledTint = !showSettings,
                    accentColor = if (!showSettings) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            if (currentUser.hasPermission("manage_settings")) {
                AnimatedOutlinedButton(
                    text = "পদবী ও মিডিয়া সেটিংস",
                    onClick = { showSettings = true },
                    filledTint = showSettings,
                    accentColor = if (showSettings) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!showSettings && currentUser.isSuperAdmin) {
            if (allUsers.isEmpty()) {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.AdminPanelSettings,
                            title = "নিবন্ধিত ব্যবহারকারী পাওয়া যায়নি",
                            subtitle = "নতুন সদস্যরা নিবন্ধন করলে এখান থেকে অ্যাডমিন নিয়োগ ও অনুমতি প্রদান করা যাবে।"
                        )
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(allUsers, key = { it.uid }) { user ->
                        EmbossedCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${user.email} • ${user.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "পদবী: ${user.officialPosition.ifBlank { "সেবাগ্রহীতা (কোনো সাংগঠনিক পদ নেই)" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (user.officialPosition.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = when {
                                        user.uid == AppConstants.SUPER_ADMIN_UID -> "সুপার অ্যাডমিন"
                                        user.role == AppConstants.ROLE_ADMIN -> "অ্যাডমিন"
                                        user.officialPosition.isNotBlank() -> "সংগঠন সদস্য"
                                        else -> "সেবাগ্রহীতা"
                                    },
                                    color = when {
                                        user.uid == AppConstants.SUPER_ADMIN_UID -> MaterialTheme.colorScheme.secondary
                                        user.role == AppConstants.ROLE_ADMIN -> MaterialTheme.colorScheme.primary
                                        user.officialPosition.isNotBlank() -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (user.uid != AppConstants.SUPER_ADMIN_UID) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = "ভূমিকা ও অনুমতি নির্ধারণ করুন",
                                    onClick = { editingUser = user },
                                    icon = Icons.Outlined.AdminPanelSettings,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        } else if (currentUser.hasPermission("manage_settings")) {
            OrgAndMediaSettingsEditor(
                orgConfig = orgConfig,
                onSave = onSaveOrgConfig
            )
        }
    }

    editingUser?.let { target ->
        UserRolePermissionDialog(
            user = target,
            positions = orgConfig.positions.ifEmpty { AppConstants.DEFAULT_POSITIONS },
            onDismiss = { editingUser = null },
            onSave = { role, perms, status, pos ->
                onUpdateUserRole(target.uid, role, perms, status, pos)
                editingUser = null
            }
        )
    }
}

@Composable
private fun OrgAndMediaSettingsEditor(
    orgConfig: OrganizationConfig,
    onSave: (OrganizationConfig) -> Unit
) {
    var positionsText by remember(orgConfig) {
        mutableStateOf(orgConfig.positions.ifEmpty { AppConstants.DEFAULT_POSITIONS }.joinToString("\n"))
    }
    var uploadMode by remember(orgConfig) { mutableStateOf(orgConfig.imageUploadMode) }
    var cloudName by remember(orgConfig) { mutableStateOf(orgConfig.cloudinaryCloudName) }
    var uploadPreset by remember(orgConfig) { mutableStateOf(orgConfig.cloudinaryUploadPreset) }
    var customUrl by remember(orgConfig) { mutableStateOf(orgConfig.customUploadUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EmbossedCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Outlined.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("এক্সটার্নাল ইমেজ হোস্টিং / CDN", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "নিরাপত্তার জন্য APK-তে কোনো গোপন API Key রাখা হয় না। Unsigned Cloudinary Preset অথবা আপনার নিজস্ব HTTPS Upload Server ব্যবহার করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = uploadMode == "none", onClick = { uploadMode = "none" }, label = { Text("লিংক মাত্র") })
                FilterChip(selected = uploadMode == "cloudinary_unsigned", onClick = { uploadMode = "cloudinary_unsigned" }, label = { Text("Cloudinary") })
                FilterChip(selected = uploadMode == "custom_webhook", onClick = { uploadMode = "custom_webhook" }, label = { Text("HTTPS সার্ভার") })
            }
            if (uploadMode == "cloudinary_unsigned") {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = cloudName, onValueChange = { cloudName = it }, label = { Text("Cloudinary Cloud Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = uploadPreset, onValueChange = { uploadPreset = it }, label = { Text("Unsigned Upload Preset") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            } else if (uploadMode == "custom_webhook") {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = customUrl, onValueChange = { customUrl = it }, label = { Text("HTTPS Upload Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }

        EmbossedCard {
            Text("সংগঠনের পদবীর তালিকা (প্রতি লাইনে একটি)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = positionsText,
                onValueChange = { positionsText = it },
                minLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedOutlinedButton(
            text = "সেটিংস সংরক্ষণ করুন",
            onClick = {
                val parsedPositions = positionsText.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct()
                onSave(
                    orgConfig.copy(
                        positions = parsedPositions.ifEmpty { AppConstants.DEFAULT_POSITIONS },
                        imageUploadMode = uploadMode,
                        cloudinaryCloudName = cloudName,
                        cloudinaryUploadPreset = uploadPreset,
                        customUploadUrl = customUrl
                    )
                )
            },
            icon = Icons.Outlined.Save,
            filledTint = true,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun UserRolePermissionDialog(
    user: UserProfile,
    positions: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, List<String>, String, String) -> Unit
) {
    var role by remember { mutableStateOf(user.role) }
    var status by remember { mutableStateOf(user.status) }
    var position by remember { mutableStateOf(user.officialPosition) }
    val selectedPerms = remember { mutableStateListOf<String>().apply { addAll(user.permissions) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("${user.name} — ভূমিকা ও অনুমতি") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ভূমিকা:")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = role == AppConstants.ROLE_MEMBER, onClick = { role = AppConstants.ROLE_MEMBER }, label = { Text("সেবাগ্রহীতা / সদস্য") })
                    FilterChip(selected = role == AppConstants.ROLE_ADMIN, onClick = { role = AppConstants.ROLE_ADMIN }, label = { Text("অ্যাডমিন") })
                }
                Text("অ্যাকাউন্ট অবস্থা:")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = status == "active", onClick = { status = "active" }, label = { Text("সক্রিয়") })
                    FilterChip(selected = status == "inactive", onClick = { status = "inactive" }, label = { Text("নিষ্ক্রিয়") })
                }
                OutlinedTextField(
                    value = position,
                    onValueChange = { position = it },
                    label = { Text("পদবী (${positions.take(3).joinToString(", ")}...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "পদবী ফাঁকা রাখলে ব্যবহারকারী সাধারণ সেবাগ্রহীতা হিসেবে থাকবেন এবং কোনো ডিজিটাল আইডি কার্ড পাবেন না।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (role == AppConstants.ROLE_ADMIN) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("অ্যাডমিন অনুমতিসমূহ:", style = MaterialTheme.typography.titleSmall)
                    AppConstants.ALL_PERMISSIONS.forEach { perm ->
                        val checked = selectedPerms.contains(perm.key)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) selectedPerms.add(perm.key) else selectedPerms.remove(perm.key)
                                }
                            )
                            Text(perm.labelBn, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val finalPos = if (role == AppConstants.ROLE_ADMIN) position.trim().ifBlank { "অ্যাডমিন" } else position.trim()
                onSave(role, selectedPerms.toList(), status, finalPos)
            }) { Text("সংরক্ষণ করুন", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
