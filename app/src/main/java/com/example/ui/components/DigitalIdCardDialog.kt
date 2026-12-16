package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.DigitalIdCardData
import com.example.core.IdCardSignatureStore
import com.example.core.QrAndPdfGenerator
import com.example.core.tr
import kotlinx.coroutines.launch

@Composable
fun TwoSidedDigitalIdCardDialog(
    cardData: DigitalIdCardData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var viewMode by remember { mutableIntStateOf(0) } // 0 = Flip (Front/Back), 1 = Both Sides
    var isBackSide by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var showAddressEditor by remember { mutableStateOf(false) }
    var showZoomQr by remember { mutableStateOf(false) }
    var showFullHdPreview by remember { mutableStateOf(false) }
    var fullHdSheetBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exportingAction by remember { mutableStateOf<String?>(null) }

    var signatureBitmap by remember(cardData.memberCode) {
        mutableStateOf(IdCardSignatureStore.loadSignature(context, cardData.memberCode))
    }
    var addressOverride by remember(cardData.memberCode, cardData.address) {
        mutableStateOf(
            cardData.address.ifBlank {
                IdCardSignatureStore.loadAddressOverride(context, cardData.memberCode)
            }
        )
    }

    val effectiveData = remember(cardData, addressOverride) {
        if (addressOverride.isNotBlank() && addressOverride != cardData.address) {
            cardData.copy(address = addressOverride)
        } else {
            cardData
        }
    }

    val qrBitmap = remember(effectiveData.qrPayload) {
        QrAndPdfGenerator.generateQrBitmap(effectiveData.qrPayload, 768)?.asImageBitmap()
    }

    val flipRotation by animateFloatAsState(
        targetValue = if (isBackSide) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "id_card_flip"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val exportFailedMsg = tr("কার্ড প্রস্তুত বা শেয়ার করতে সমস্যা হয়েছে।", "Failed to generate or share ID card.")

    LaunchedEffect(showFullHdPreview, effectiveData, signatureBitmap) {
        if (showFullHdPreview) {
            fullHdSheetBitmap = runCatching {
                QrAndPdfGenerator.renderIdCardSheetPreviewBitmap(context, effectiveData, signatureBitmap)
            }.getOrNull()
        } else {
            fullHdSheetBitmap = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp)
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("স্মার্ট অফিসিয়াল আইডি কার্ড", "Smart Official ID Card"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${effectiveData.cardTypeLabel} • ${effectiveData.displayIdCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_id_card_btn")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = tr("বন্ধ করুন", "Close"))
                    }
                }

                // Segmented View Mode Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = viewMode == 0 && !isBackSide,
                        onClick = { viewMode = 0; isBackSide = false },
                        label = { Text(tr("সামনের দিক", "Front")) },
                        modifier = Modifier.weight(1f).testTag("id_tab_front")
                    )
                    FilterChip(
                        selected = viewMode == 0 && isBackSide,
                        onClick = { viewMode = 0; isBackSide = true },
                        label = { Text(tr("পিছনের দিক", "Back")) },
                        modifier = Modifier.weight(1f).testTag("id_tab_back")
                    )
                    FilterChip(
                        selected = viewMode == 1,
                        onClick = { viewMode = 1 },
                        label = { Text(tr("উভয় দিক", "Both")) },
                        modifier = Modifier.weight(1f).testTag("id_tab_both")
                    )
                }

                if (viewMode == 0) {
                    // 3D Flip Card Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = flipRotation
                                cameraDistance = 16f * density
                            }
                    ) {
                        if (flipRotation <= 90f) {
                            IdCardFrontView(
                                data = effectiveData,
                                qrImageBitmap = qrBitmap,
                                onQrClick = { showZoomQr = true }
                            )
                        } else {
                            Box(
                                modifier = Modifier.graphicsLayer { rotationY = 180f }
                            ) {
                                IdCardBackView(
                                    data = effectiveData,
                                    signatureBitmap = signatureBitmap,
                                    onEditSignature = { showSignaturePad = true },
                                    onEditAddress = { showAddressEditor = true }
                                )
                            }
                        }
                    }

                    AnimatedOutlinedButton(
                        text = if (isBackSide) tr("সামনের দিক দেখুন (Flip)", "Flip to Front Side")
                        else tr("পিছনের দিক দেখুন (Flip)", "Flip to Back Side"),
                        onClick = { isBackSide = !isBackSide },
                        icon = Icons.Outlined.FlipCameraAndroid,
                        accentColor = secondary,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "flip_id_card_btn"
                    )
                } else {
                    // Both Sides Stacked Preview
                    Text(
                        text = tr("সামনের দিক (Front Side)", "Front Side"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    IdCardFrontView(
                        data = effectiveData,
                        qrImageBitmap = qrBitmap,
                        onQrClick = { showZoomQr = true }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("পিছনের দিক (Back Side)", "Back Side"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                    IdCardBackView(
                        data = effectiveData,
                        signatureBitmap = signatureBitmap,
                        onEditSignature = { showSignaturePad = true },
                        onEditAddress = { showAddressEditor = true }
                    )
                }

                // Actions: Full HD In-App Preview + Signature + HD PNG + PDF
                AnimatedOutlinedButton(
                    text = tr("পূর্ণ HD প্রিন্ট প্রিভিউ (অ্যাপেই দেখুন)", "Full HD Sheet Preview (In-App)"),
                    onClick = { showFullHdPreview = true },
                    icon = Icons.Outlined.Fullscreen,
                    filledTint = true,
                    accentColor = primary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "preview_id_hd_sheet_btn"
                )

                AnimatedOutlinedButton(
                    text = if (signatureBitmap == null) tr("স্বাক্ষর কাস্টমাইজ করুন (নাম অনুযায়ী স্বয়ংক্রিয় চালু)", "Customize Signature (Auto Name Active)")
                    else tr("হাতে আঁকা স্বাক্ষর পরিবর্তন / রিসেট করুন", "Edit or Reset Signature"),
                    onClick = { showSignaturePad = true },
                    icon = Icons.Outlined.Draw,
                    accentColor = primary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "draw_signature_btn"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedOutlinedButton(
                        text = if (exportingAction == "png") tr("তৈরি হচ্ছে...", "Exporting...") else tr("HD ছবি (PNG)", "HD Image (PNG)"),
                        onClick = {
                            if (exportingAction == null) {
                                exportingAction = "png"
                                scope.launch {
                                    runCatching {
                                        QrAndPdfGenerator.shareIdCardHdPng(context, effectiveData, signatureBitmap)
                                    }.onFailure {
                                        Toast.makeText(context, exportFailedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    exportingAction = null
                                }
                            }
                        },
                        icon = Icons.Outlined.Image,
                        filledTint = true,
                        accentColor = secondary,
                        modifier = Modifier.weight(1f),
                        testTag = "export_id_png_btn"
                    )
                    AnimatedOutlinedButton(
                        text = if (exportingAction == "pdf") tr("তৈরি হচ্ছে...", "Exporting...") else tr("PDF কার্ড", "PDF Card"),
                        onClick = {
                            if (exportingAction == null) {
                                exportingAction = "pdf"
                                scope.launch {
                                    runCatching {
                                        QrAndPdfGenerator.generateIdCardPdf(context, effectiveData, signatureBitmap)
                                    }.onFailure {
                                        Toast.makeText(context, exportFailedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    exportingAction = null
                                }
                            }
                        },
                        icon = Icons.Outlined.PictureAsPdf,
                        filledTint = true,
                        accentColor = primary,
                        modifier = Modifier.weight(1f),
                        testTag = "export_id_pdf_btn"
                    )
                }

                if (exportingAction != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = primary)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            tr("HD দুই-পাশের আইডি কার্ড প্রস্তুত হচ্ছে...", "Rendering HD two-sided ID card..."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showFullHdPreview) {
        Dialog(
            onDismissRequest = { showFullHdPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 20.dp)
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("HD প্রিন্ট ও প্রিভিউ শিট (NID সাইজ)", "HD Print & Preview Sheet (NID Size)"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = tr("সামনে + পিছনে (৮৫.৬০ × ৫৩.৯৮ মি.মি.)", "Front + Back (85.60 × 53.98 mm)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = primary
                            )
                        }
                        IconButton(onClick = { showFullHdPreview = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = tr("বন্ধ করুন", "Close"))
                        }
                    }

                    val bmp = fullHdSheetBitmap
                    if (bmp == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = primary)
                        }
                    } else {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = tr("HD স্মার্ট আইডি কার্ড প্রিভিউ", "HD Smart ID Card Preview"),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            holderName = effectiveData.name,
            onDismiss = { showSignaturePad = false },
            onSaveBitmap = { bmp ->
                IdCardSignatureStore.saveSignature(context, effectiveData.memberCode, bmp)
                signatureBitmap = bmp
            },
            onClearSaved = {
                IdCardSignatureStore.clearSignature(context, effectiveData.memberCode)
                signatureBitmap = null
            }
        )
    }

    if (showAddressEditor) {
        AddressOverrideDialog(
            currentAddress = effectiveData.address,
            onDismiss = { showAddressEditor = false },
            onSave = { newAddr ->
                IdCardSignatureStore.saveAddressOverride(context, effectiveData.memberCode, newAddr)
                addressOverride = newAddr
            }
        )
    }

    if (showZoomQr && qrBitmap != null) {
        AlertDialog(
            onDismissRequest = { showZoomQr = false },
            containerColor = Color.White,
            title = {
                Text(
                    tr("যাচাইযোগ্য HD QR কোড", "Verifiable HD QR Code"),
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.clickable { showZoomQr = false }
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = effectiveData.name,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier
                                .size(250.dp)
                                .padding(10.dp)
                        )
                    }
                    Text(
                        text = "${effectiveData.name} • ${effectiveData.displayIdCode}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = tr("যেকোনো QR স্ক্যানার দিয়ে স্ক্যান করে তথ্য যাচাই করুন", "Scan with any QR scanner to verify identity"),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showZoomQr = false }) {
                    Text(tr("বন্ধ করুন", "Close"), color = Color(0xFF0A7D3B))
                }
            }
        )
    }
}

