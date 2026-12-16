package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.AppConstants
import com.example.core.QrAndPdfGenerator
import com.example.core.ReliefTokenGenerator
import com.example.core.tr
import com.example.data.model.Beneficiary
import kotlinx.coroutines.launch

@Composable
fun ReliefTokenDialog(
    beneficiary: Beneficiary,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingType by remember { mutableStateOf<String?>(null) }

    val tokenCode = remember(beneficiary) { ReliefTokenGenerator.reliefTokenCode(beneficiary) }
    val qrPayload = remember(beneficiary) { ReliefTokenGenerator.reliefQrPayload(beneficiary) }
    val qrBitmap = remember(qrPayload) {
        QrAndPdfGenerator.generateQrBitmap(qrPayload, 680)?.asImageBitmap()
    }

    val emerald = Color(0xFF0A7D3B)
    val trustBlue = Color(0xFF0D47A1)
    val slateInk = Color(0xFF0F172A)
    val slateMuted = Color(0xFF475569)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("ত্রাণ বিতরণ QR টোকেন স্লিপ", "Relief Distribution QR Token"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$tokenCode • ${beneficiary.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_relief_token_btn")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = tr("বন্ধ করুন", "Close"))
                    }
                }

                // Printable White-Theme Token Slip Preview
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top Gradient Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF065A2A), emerald, trustBlue)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.org_logo),
                                    contentDescription = AppConstants.ORGANIZATION_NAME,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = AppConstants.APP_TITLE,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${AppConstants.ORGANIZATION_NAME} • ত্রাণ টোকেন স্লিপ",
                                        color = Color(0xFFDCFCE7),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Gold accent bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color(0xFFD97706))
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Token Code + Aid Count Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(1.dp, trustBlue.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(tr("টোকেন কোড", "TOKEN ID"), fontSize = 10.sp, color = slateMuted, fontWeight = FontWeight.Bold)
                                        Text(tokenCode, fontSize = 13.sp, color = trustBlue, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (beneficiary.aidCount > 1L) Color(0xFFFEF3C7) else Color(0xFFEAF7EF),
                                    border = BorderStroke(1.dp, if (beneficiary.aidCount > 1L) Color(0xFFD97706) else emerald)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(tr("সহায়তা ক্রম", "AID SEQUENCE"), fontSize = 10.sp, color = slateMuted, fontWeight = FontWeight.Bold)
                                        Text(
                                            tr("#${beneficiary.aidCount} বার", "#${beneficiary.aidCount} Time(s)"),
                                            fontSize = 13.sp,
                                            color = if (beneficiary.aidCount > 1L) Color(0xFFB45309) else emerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Beneficiary Info Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    SlipInfoRow(tr("নাম", "Name"), beneficiary.name, slateInk)
                                    SlipInfoRow(tr("ফোন", "Phone"), beneficiary.phone, trustBlue)
                                    if (beneficiary.nidOrId.isNotBlank()) {
                                        SlipInfoRow(tr("এনআইডি/আইডি", "NID/ID"), beneficiary.nidOrId, slateInk)
                                    }
                                    SlipInfoRow(
                                        tr("এলাকা ও পরিবার", "Area & Family"),
                                        "${beneficiary.area} (${beneficiary.familyMembers} জন)",
                                        slateInk
                                    )
                                    SlipInfoRow(
                                        tr("সহায়তার ধরন", "Aid Type"),
                                        "${beneficiary.aidType} (${beneficiary.lastAidDate})",
                                        emerald
                                    )
                                }
                            }

                            // Crisp QR Box
                            if (qrBitmap != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, emerald.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = tokenCode,
                                            filterQuality = FilterQuality.None,
                                            modifier = Modifier.size(168.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.VerifiedUser,
                                                contentDescription = null,
                                                tint = emerald,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = tr("স্ক্যান করে যাচাইযোগ্য • ডুপ্লিকেট সুরক্ষিত টোকেন", "Scannable & Anti-Duplicate Verified"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = emerald,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFE2E8F0))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tr("উপকারভোগীর স্বাক্ষর", "Receiver Signature"), fontSize = 10.sp, color = slateMuted)
                                Text(tr("বিতরণকারীর স্বাক্ষর ও সিল", "Distributor Sign & Seal"), fontSize = 10.sp, color = emerald)
                            }
                        }
                    }
                }

                // Export Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedOutlinedButton(
                        text = if (exportingType == "png") tr("তৈরি হচ্ছে...", "Saving...") else tr("HD স্লিপ (PNG)", "HD Slip (PNG)"),
                        onClick = {
                            if (exportingType == null) {
                                exportingType = "png"
                                scope.launch {
                                    runCatching { ReliefTokenGenerator.shareReliefTokenHdPng(context, beneficiary) }
                                    exportingType = null
                                }
                            }
                        },
                        icon = Icons.Outlined.Image,
                        filledTint = true,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        testTag = "export_relief_png_btn"
                    )
                    AnimatedOutlinedButton(
                        text = if (exportingType == "pdf") tr("তৈরি হচ্ছে...", "Saving...") else tr("প্রিন্টেবল PDF", "Printable PDF"),
                        onClick = {
                            if (exportingType == null) {
                                exportingType = "pdf"
                                scope.launch {
                                    runCatching { ReliefTokenGenerator.generateReliefTokenPdf(context, beneficiary) }
                                    exportingType = null
                                }
                            }
                        },
                        icon = Icons.Outlined.PictureAsPdf,
                        filledTint = true,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        testTag = "export_relief_pdf_btn"
                    )
                }

                if (exportingType != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            tr("প্রিন্টেবল টোকেন স্লিপ প্রস্তুত হচ্ছে...", "Rendering printable relief slip..."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlipInfoRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = "$label:", fontSize = 11.sp, color = Color(0xFF475569))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}
