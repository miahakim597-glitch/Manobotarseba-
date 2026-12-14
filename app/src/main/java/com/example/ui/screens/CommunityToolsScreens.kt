package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppConstants
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.EmergencyHelpline
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill

@Composable
fun DigitalIdCardDialog(
    name: String,
    roleOrPosition: String,
    bloodGroup: String,
    phone: String,
    memberCode: String,
    photoUrl: String,
    statusLabel: String,
    extraLine: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = remember(memberCode, name, roleOrPosition, bloodGroup, statusLabel) {
        "CUMILLA_SHEBA|ID:$memberCode|NAME:$name|POS:$roleOrPosition|BG:$bloodGroup|STATUS:$statusLabel"
    }
    val qrBitmap = remember(qrPayload) {
        QrAndPdfGenerator.generateQrBitmap(qrPayload, 360)?.asImageBitmap()
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("ডিজিটাল পরিচয়পত্র (QR ID)", "Digital ID Card (QR)"), color = onSurface) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.2.dp, primary.copy(alpha = 0.45f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.org_logo),
                                contentDescription = AppConstants.ORGANIZATION_NAME,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr(AppConstants.APP_TITLE, "Manobotar Seba"), style = MaterialTheme.typography.titleSmall, color = primary)
                                Text(tr(AppConstants.ORGANIZATION_NAME, "Cumilla Social Welfare Org."), style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                            }
                            StatusPill(label = statusLabel, color = primary)
                        }

                        if (photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = primary, modifier = Modifier.size(36.dp))
                                }
                            }
                        }

                        Text(name, style = MaterialTheme.typography.titleMedium, color = onSurface, textAlign = TextAlign.Center)
                        Text(roleOrPosition, style = MaterialTheme.typography.bodyMedium, color = secondary, textAlign = TextAlign.Center)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (bloodGroup.isNotBlank()) {
                                StatusPill(label = "${tr("রক্ত", "Blood")}: $bloodGroup", color = tertiary)
                            }
                            StatusPill(label = "ID: ${memberCode.take(10)}", color = onSurfaceVariant)
                        }

                        if (phone.isNotBlank()) {
                            Text("${tr("ফোন", "Phone")}: $phone", style = MaterialTheme.typography.bodySmall, color = onSurfaceVariant)
                        }
                        if (extraLine.isNotBlank()) {
                            Text(extraLine, style = MaterialTheme.typography.labelSmall, color = primary, textAlign = TextAlign.Center)
                        }

                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = Color.White
                            ) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "সদস্য QR কোড",
                                    modifier = Modifier
                                        .size(145.dp)
                                        .padding(6.dp)
                                )
                            }
                            Text(
                                tr("যাচাই করতে QR কোড স্ক্যান করুন", "Scan QR code to verify"),
                                style = MaterialTheme.typography.labelSmall,
                                color = onSurfaceVariant
                            )
                        }
                    }
                }

                AnimatedOutlinedButton(
                    text = tr("PDF কার্ড শেয়ার / সেভ করুন", "Save / Share PDF Card"),
                    onClick = {
                        QrAndPdfGenerator.generateIdCardPdf(
                            context = context,
                            name = name,
                            roleOrPosition = roleOrPosition,
                            bloodGroup = bloodGroup,
                            phone = phone,
                            memberCode = memberCode,
                            statusLabel = statusLabel,
                            extraLine = extraLine
                        )
                    },
                    icon = Icons.Outlined.PictureAsPdf,
                    filledTint = true,
                    accentColor = primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("বন্ধ করুন", "Close"), color = primary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelplinesScreen(
    helplinesState: UiState<List<EmergencyHelpline>>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    var selectedCategory by remember { mutableStateOf("all") }
    val categories = listOf(
        "all" to tr("সব", "All"),
        "blood" to tr("রক্ত", "Blood"),
        "ambulance" to tr("অ্যাম্বুলেন্স", "Ambulance"),
        "hospital" to tr("হাসপাতাল", "Hospital"),
        "police" to tr("পুলিশ", "Police"),
        "fire" to tr("ফায়ার সার্ভিস", "Fire"),
        "org_lead" to tr("সংগঠন লিড", "Org Leads")
    )

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = { Text(tr("জরুরি হেল্পলাইন ডিরেক্টরি", "Emergency Helplines"), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("ফিরে যান", "Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bg)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .padding(padding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label) }
                    )
                }
            }

            when (helplinesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = tertiary)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                    Text(helplinesState.message, color = tertiary)
                }
                is UiState.Success -> {
                    val filtered = helplinesState.data.filter {
                        selectedCategory == "all" || it.category == selectedCategory
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                            BengaliEmptyState(
                                icon = Icons.Outlined.SupportAgent,
                                title = tr("কোনো জরুরি হেল্পলাইন নম্বর নেই", "No Emergency Helplines"),
                                subtitle = tr("অ্যাডমিন প্যানেলের 'হেল্পলাইন' বিভাগ থেকে জরুরি নম্বর যুক্ত করা হলে এখানে দেখা যাবে।", "Numbers added by Admin will appear here.")
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { h ->
                                EmbossedCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(h.title, style = MaterialTheme.typography.titleMedium, color = onSurface)
                                            if (h.area.isNotBlank()) {
                                                Text("${tr("এলাকা", "Area")}: ${h.area}", style = MaterialTheme.typography.bodySmall, color = onSurfaceVariant)
                                            }
                                            Text("${tr("সময়", "Hours")}: ${h.availableHours.ifBlank { "২৪ ঘণ্টা" }}", style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                                        }
                                        StatusPill(label = helplineCategoryLabel(h.category), color = tertiary)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedOutlinedButton(
                                            text = tr("১-ট্যাপে কল করুন (${h.phone})", "1-Tap Call (${h.phone})"),
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${h.phone}"))
                                                context.startActivity(intent)
                                            },
                                            icon = Icons.Outlined.Call,
                                            filledTint = true,
                                            accentColor = primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "জরুরি হেল্পলাইন: ${h.title} (${helplineCategoryLabel(h.category)}) — ${h.phone}")
                                                }
                                                context.startActivity(Intent.createChooser(share, "নম্বর শেয়ার করুন"))
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = tr("শেয়ার", "Share"), tint = secondary)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinApplicationDialog(
    defaultName: String,
    defaultPhone: String,
    defaultEmail: String,
    defaultBloodGroup: String,
    defaultAddress: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var applyType by remember { mutableStateOf("volunteer") }
    var name by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf(defaultPhone) }
    var email by remember { mutableStateOf(defaultEmail) }
    var bloodGroup by remember { mutableStateOf(defaultBloodGroup.ifBlank { "O+" }) }
    var bgExpanded by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(defaultAddress) }
    var skills by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf("সপ্তাহান্তে ও জরুরি প্রয়োজনে") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("সদস্য / স্বেচ্ছাসেবক আবেদন ফরম", "Member / Volunteer Application"), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tr("আবেদনের ধরন:", "Application Type:"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = applyType == "volunteer",
                        onClick = { applyType = "volunteer" },
                        label = { Text(tr("স্বেচ্ছাসেবক", "Volunteer")) }
                    )
                    FilterChip(
                        selected = applyType == "member",
                        onClick = { applyType = "member" },
                        label = { Text(tr("সাধারণ সদস্য", "General Member")) }
                    )
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("পূর্ণ নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("ইমেইল (ঐচ্ছিক)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = bgExpanded, onExpandedChange = { bgExpanded = !bgExpanded }) {
                    OutlinedTextField(
                        value = bloodGroup, onValueChange = {}, readOnly = true, label = { Text("রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bgExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = bgExpanded, onDismissRequest = { bgExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; bgExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (applyType == "volunteer") {
                    OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text("দক্ষতা (যেমন: প্রাথমিক চিকিৎসা, ত্রাণ সমন্বয়)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = availability, onValueChange = { availability = it }, label = { Text("কাজের সময়সূচি") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("আগ্রহের কারণ / মন্তব্য") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && phone.isNotBlank()) {
                    onSubmit(name, phone, email, bloodGroup, address, applyType, skills, availability, reason)
                }
            }) { Text(tr("আবেদন জমা দিন", "Submit"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

fun helplineCategoryLabel(cat: String): String = when (cat) {
    "blood" -> "রক্ত"
    "ambulance" -> "অ্যাম্বুলেন্স"
    "hospital" -> "হাসপাতাল"
    "police" -> "পুলিশ"
    "fire" -> "ফায়ার সার্ভিস"
    else -> "সংগঠন লিড"
}

fun joinStatusLabel(status: String): String = when (status) {
    "approved" -> "অনুমোদিত"
    "rejected" -> "প্রত্যাখ্যাত"
    else -> "অপেক্ষমাণ"
}
