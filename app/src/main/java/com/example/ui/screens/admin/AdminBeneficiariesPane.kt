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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Diversity1
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlusOne
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.model.Beneficiary
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.ReliefTokenDialog
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminBeneficiariesPane(
    beneficiaries: List<Beneficiary>,
    onSaveBeneficiary: (String?, String, String, String, String, Long, String, String, String) -> Unit,
    onRecordRepeatAid: (Beneficiary, String, String) -> Unit,
    onDeleteBeneficiary: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") } // "all" | "repeat"
    var editingBeneficiary by remember { mutableStateOf<Beneficiary?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var repeatTarget by remember { mutableStateOf<Beneficiary?>(null) }
    var tokenTarget by remember { mutableStateOf<Beneficiary?>(null) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errorCol = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val totalFamilies = beneficiaries.size
    val totalAidGiven = beneficiaries.sumOf { it.aidCount }

    val filtered = remember(beneficiaries, search, filterMode) {
        beneficiaries.filter { b ->
            val modeOk = filterMode != "repeat" || b.aidCount > 1L
            val queryOk = search.isBlank() ||
                b.name.contains(search, ignoreCase = true) ||
                b.phone.contains(search) ||
                b.nidOrId.contains(search, ignoreCase = true) ||
                b.area.contains(search, ignoreCase = true) ||
                b.aidType.contains(search, ignoreCase = true)
            modeOk && queryOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EmbossedCard(modifier = Modifier.weight(1f)) {
                Text(
                    tr("নিবন্ধিত পরিবার", "Registered Families"),
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    tr("$totalFamilies টি", "$totalFamilies"),
                    style = MaterialTheme.typography.titleLarge,
                    color = primary
                )
            }
            EmbossedCard(modifier = Modifier.weight(1f)) {
                Text(
                    tr("মোট সহায়তা প্রদান", "Total Aid Logs"),
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    tr("$totalAidGiven বার", "$totalAidGiven times"),
                    style = MaterialTheme.typography.titleLarge,
                    color = secondary
                )
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text(tr("নাম, ফোন, এনআইডি বা এলাকা দিয়ে খুঁজুন", "Search by name, phone, NID, or area")) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = filterMode == "all",
                    onClick = { filterMode = "all" },
                    label = { Text(tr("সকল ($totalFamilies)", "All ($totalFamilies)")) }
                )
            }
            item {
                val repeatCount = beneficiaries.count { it.aidCount > 1L }
                FilterChip(
                    selected = filterMode == "repeat",
                    onClick = { filterMode = "repeat" },
                    label = { Text(tr("একাধিকবার সহায়তা ($repeatCount)", "Repeat Aid ($repeatCount)")) }
                )
            }
            item {
                AnimatedOutlinedButton(
                    text = tr("নতুন উপকারভোগী", "Add Beneficiary"),
                    onClick = {
                        editingBeneficiary = null
                        showForm = true
                    },
                    icon = Icons.Outlined.Add,
                    filledTint = true,
                    testTag = "add_beneficiary_btn"
                )
            }
        }

        if (filtered.isEmpty()) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Diversity1,
                        title = tr("কোনো উপকারভোগীর তথ্য নেই", "No Beneficiary Records"),
                        subtitle = tr(
                            "ত্রাণ বা সহায়তা গ্রহণকারী পরিবারের তথ্য এখানে সংরক্ষণ করুন। ডুপ্লিকেট ফোন বা এনআইডি স্বয়ংক্রিয়ভাবে যাচাই হবে।",
                            "Save families receiving relief or aid here. Duplicate phones or NIDs are automatically flagged."
                        )
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { b ->
                    EmbossedCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.name, style = MaterialTheme.typography.titleMedium, color = onSurface)
                                Text(
                                    "${b.phone} • ${b.area}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = primary
                                )
                                if (b.nidOrId.isNotBlank()) {
                                    Text(
                                        tr("এনআইডি/আইডি: ${b.nidOrId}", "NID/ID: ${b.nidOrId}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = onSurfaceVariant
                                    )
                                }
                                Text(
                                    tr(
                                        "সদস্য: ${b.familyMembers} জন • শেষ সহায়তা: ${b.aidType} (${b.lastAidDate})",
                                        "Family: ${b.familyMembers} • Last Aid: ${b.aidType} (${b.lastAidDate})"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = onSurfaceVariant
                                )
                                if (b.notes.isNotBlank()) {
                                    Text(b.notes, style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                }
                            }
                            StatusPill(
                                label = tr("${b.aidCount} বার সহায়তা", "${b.aidCount}x Aid"),
                                color = if (b.aidCount > 1L) secondary else primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedOutlinedButton(
                                text = tr("QR টোকেন", "QR Token"),
                                onClick = { tokenTarget = b },
                                icon = Icons.Outlined.QrCode2,
                                filledTint = true,
                                accentColor = primary,
                                modifier = Modifier.weight(1f),
                                testTag = "beneficiary_qr_token_btn"
                            )
                            AnimatedOutlinedButton(
                                text = tr("+১ সহায়তা", "+1 Aid"),
                                onClick = { repeatTarget = b },
                                icon = Icons.Outlined.PlusOne,
                                accentColor = secondary
                            )
                            IconButton(onClick = { editingBeneficiary = b; showForm = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = tr("সম্পাদনা", "Edit"), tint = primary)
                            }
                            IconButton(onClick = { onDeleteBeneficiary(b.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = tr("মুছুন", "Delete"), tint = errorCol)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        BeneficiaryFormDialog(
            initial = editingBeneficiary,
            existingBeneficiaries = beneficiaries,
            onDismiss = { showForm = false },
            onSave = { id, name, phone, nid, area, fam, aidType, date, notes ->
                onSaveBeneficiary(id, name, phone, nid, area, fam, aidType, date, notes)
                showForm = false
            },
            onAddRepeatExisting = { existing, aidType, date ->
                onRecordRepeatAid(existing, aidType, date)
                showForm = false
            }
        )
    }

    repeatTarget?.let { target ->
        RepeatAidDialog(
            beneficiary = target,
            onDismiss = { repeatTarget = null },
            onConfirm = { aidType, date ->
                onRecordRepeatAid(target, aidType, date)
                repeatTarget = null
            }
        )
    }

    tokenTarget?.let { target ->
        ReliefTokenDialog(
            beneficiary = target,
            onDismiss = { tokenTarget = null }
        )
    }
}

@Composable
fun BeneficiaryFormDialog(
    initial: Beneficiary?,
    existingBeneficiaries: List<Beneficiary>,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, Long, String, String, String) -> Unit,
    onAddRepeatExisting: (Beneficiary, String, String) -> Unit
) {
    val today = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var nidOrId by remember { mutableStateOf(initial?.nidOrId.orEmpty()) }
    var area by remember { mutableStateOf(initial?.area.orEmpty()) }
    var familyMembersStr by remember { mutableStateOf((initial?.familyMembers ?: 4L).toString()) }
    var aidType by remember { mutableStateOf(initial?.aidType.orEmpty().ifBlank { "খাদ্য / ত্রাণ সহায়তা" }) }
    var aidDate by remember { mutableStateOf(initial?.lastAidDate.orEmpty().ifBlank { today }) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    val duplicateMatch = remember(phone, nidOrId, existingBeneficiaries, initial?.id) {
        val phoneDigits = phone.filter { it.isDigit() }
        val cleanPhone = if (phoneDigits.length >= 6) phoneDigits else phone.trim().lowercase()
        val cleanNid = nidOrId.trim().replace(" ", "").lowercase()
        if (cleanPhone.isBlank() && cleanNid.isBlank()) null
        else existingBeneficiaries.firstOrNull { item ->
            if (initial != null && item.id == initial.id) return@firstOrNull false
            val itemDigits = item.phone.filter { it.isDigit() }
            val itemPhone = if (itemDigits.length >= 6) itemDigits else item.phone.trim().lowercase()
            val itemNid = item.nidOrId.trim().replace(" ", "").lowercase()
            (cleanPhone.length >= 6 && itemPhone == cleanPhone) ||
                (cleanNid.isNotBlank() && itemNid == cleanNid)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (initial == null) tr("নতুন উপকারভোগী যুক্ত করুন", "Add New Beneficiary")
                else tr("উপকারভোগীর তথ্য সম্পাদনা", "Edit Beneficiary"),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (duplicateMatch != null) {
                    EmbossedCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                tr("সতর্কতা: ডুপ্লিকেট তথ্য শনাক্ত!", "Alert: Duplicate Record Found!"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            tr(
                                "${duplicateMatch.name} (${duplicateMatch.phone}, ${duplicateMatch.area}) ইতোমধ্যে ${duplicateMatch.aidCount} বার সহায়তা পেয়েছেন (সর্বশেষ: ${duplicateMatch.lastAidDate})।",
                                "${duplicateMatch.name} (${duplicateMatch.phone}, ${duplicateMatch.area}) already received aid ${duplicateMatch.aidCount} time(s) (Last: ${duplicateMatch.lastAidDate})."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedOutlinedButton(
                            text = tr("পূর্ববর্তী রেকর্ডে +১ সহায়তা যোগ করুন", "Log +1 Aid on Existing Record"),
                            onClick = { onAddRepeatExisting(duplicateMatch, aidType, aidDate) },
                            icon = Icons.Outlined.PlusOne,
                            filledTint = true,
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("উপকারভোগী / পরিবার প্রধানের নাম *", "Beneficiary / Head Name *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(tr("মোবাইল নম্বর (ডুপ্লিকেট যাচাই) *", "Mobile Number (Duplicate Check) *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nidOrId,
                    onValueChange = { nidOrId = it },
                    label = { Text(tr("এনআইডি / জন্ম সনদ নম্বর (ঐচ্ছিক)", "NID / Birth ID (Optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text(tr("এলাকা / ওয়ার্ড / গ্রাম *", "Area / Ward / Village *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = familyMembersStr,
                    onValueChange = { familyMembersStr = it },
                    label = { Text(tr("পরিবারের সদস্য সংখ্যা *", "Family Members Count *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = aidType,
                    onValueChange = { aidType = it },
                    label = { Text(tr("সহায়তার ধরন *", "Aid Type *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = aidDate,
                    onValueChange = { aidDate = it },
                    label = { Text(tr("সহায়তার তারিখ *", "Distribution Date *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(tr("মন্তব্য (ঐচ্ছিক)", "Notes (Optional)")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = duplicateMatch == null && name.isNotBlank() && phone.isNotBlank() && area.isNotBlank() && aidType.isNotBlank(),
                onClick = {
                    onSave(
                        initial?.id,
                        name,
                        phone,
                        nidOrId,
                        area,
                        (familyMembersStr.toLongOrNull() ?: 1L).coerceIn(1L, 30L),
                        aidType,
                        aidDate,
                        notes
                    )
                }
            ) {
                Text(
                    tr("সংরক্ষণ করুন", "Save"),
                    color = if (duplicateMatch == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun RepeatAidDialog(
    beneficiary: Beneficiary,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    var aidType by remember { mutableStateOf(beneficiary.aidType) }
    var date by remember { mutableStateOf(today) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("পুনরায় সহায়তা প্রদান", "Log Repeat Aid"), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr(
                        "${beneficiary.name} পূর্বে ${beneficiary.aidCount} বার সহায়তা পেয়েছেন।",
                        "${beneficiary.name} has already received aid ${beneficiary.aidCount} time(s)."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedTextField(
                    value = aidType,
                    onValueChange = { aidType = it },
                    label = { Text(tr("নতুন সহায়তার ধরন *", "New Aid Type *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(tr("তারিখ *", "Date *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (aidType.isNotBlank()) onConfirm(aidType, date) }) {
                Text(tr("যোগ করুন (+১)", "Add (+1)"), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
