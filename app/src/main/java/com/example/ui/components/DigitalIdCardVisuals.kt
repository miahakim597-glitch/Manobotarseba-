package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DigitalIdCardData
import com.example.core.IdCardArtworkRenderer
import com.example.core.QrAndPdfGenerator
import com.example.core.tr

private val IdWhite = Color(0xFFFFFFFF)
private val IdPaper = Color(0xFFFFFFFF)
private val IdNavy = Color(0xFF1D3E6E)
private val IdFrameBorder = Color(0xFF315377)
private val IdEmerald = Color(0xFF0A6E35)
private val IdEmeraldDark = Color(0xFF0A6E35)
private val IdStatusGreen = Color(0xFF1F8A4C)
private val IdTrustBlue = Color(0xFF153B8C)
private val IdCrimson = Color(0xFFB91C1C)
private val IdInk = Color(0xFF0B1320)
private val IdMuted = Color(0xFF1E293B)
private val IdBorder = Color(0xFFB5C4D4)

private const val BD_NID_ASPECT_RATIO = 85.60f / 53.98f // Exact ISO CR-80 ratio (1.5858)

@Composable
fun IdCardFrontView(
    data: DigitalIdCardData,
    qrImageBitmap: ImageBitmap?,
    onQrClick: () -> Unit,
    onEditDateOfBirth: () -> Unit = {},
    onEditIssueDate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blurredLogoBitmap = remember(context) {
        runCatching {
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.id_card_center_logo)
                ?: BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
            raw?.let { src ->
                IdCardArtworkRenderer.renderBlurredLogoWatermarkBitmap(src, 1080).also {
                    if (src !== it) src.recycle()
                }.asImageBitmap()
            }
        }.getOrNull()
    }
    val effectiveQrBitmap = qrImageBitmap ?: remember(data.qrPayload) {
        QrAndPdfGenerator.generateQrBitmap(data.qrPayload, 1024)?.asImageBitmap()
    }
    val isActive = data.statusLabel.contains("সক্রিয়") || data.statusLabel.equals("Active", ignoreCase = true)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = IdPaper,
        border = BorderStroke(1.2.dp, IdBorder),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(BD_NID_ASPECT_RATIO)
            .testTag("id_card_front")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val s = (maxWidth.value / 330f).coerceIn(0.72f, 1.85f)
            val fontScaleSafe = LocalDensity.current.fontScale.coerceAtLeast(1f)
            fun cardSp(base: Float) = ((base * s) / fontScaleSafe).sp

            // Exact Reference Double-Rounded Navy-Slate Inset Frame
            val innerFrameShape = RoundedCornerShape((6.5f * s).dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(innerFrameShape)
                    .background(IdWhite)
                    .border(1.1.dp, IdFrameBorder, innerFrameShape)
            ) {
                // Crisp readable circular org emblem watermark centered behind the right-side details column
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(start = (54f * s).dp, top = (34f * s).dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (blurredLogoBitmap != null) {
                        Image(
                            bitmap = blurredLogoBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = 0.24f,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier
                                .size((122f * s).dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.id_card_center_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = 0.22f,
                            modifier = Modifier
                                .size((118f * s).dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Header: Circular Logo Left + 3 Centered Official Lines
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((44f * s).dp)
                            .padding(horizontal = (7f * s).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = IdWhite,
                            border = BorderStroke(0.9.dp, IdBorder),
                            modifier = Modifier.size((32f * s).dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.org_logo),
                                contentDescription = data.orgName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(1.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width((5f * s).dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = data.orgName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = cardSp(12.6f),
                                    lineHeight = cardSp(13.8f)
                                ),
                                color = IdNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${data.appTitle} • সেবামূলক ও স্বেচ্ছাসেবী সংস্থা",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = cardSp(8.4f),
                                    lineHeight = cardSp(9.8f)
                                ),
                                color = IdEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "OFFICIAL ID CARD / ${data.cardTypeLabel} পরিচয় পত্র",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = cardSp(8.0f),
                                    lineHeight = cardSp(9.4f)
                                ),
                                color = IdCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Crisp Full-Width Header Divider
                    HorizontalDivider(thickness = 1.05.dp, color = IdFrameBorder)

                    // Two-Column Body: Portrait + QR (Left) | Enlarged evenly distributed 7 rows filling next to Photo & QR (Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = (7f * s).dp, vertical = (4f * s).dp),
                        horizontalArrangement = Arrangement.spacedBy((7f * s).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Column: Portrait Photo + Crisp QR Code directly below
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width((60f * s).dp)
                                .fillMaxSize()
                        ) {
                            Surface(
                                shape = RoundedCornerShape((3.5f * s).dp),
                                color = IdWhite,
                                border = BorderStroke(0.95.dp, IdFrameBorder.copy(alpha = 0.78f)),
                                modifier = Modifier
                                    .width((58f * s).dp)
                                    .height((72f * s).dp)
                            ) {
                                if (data.photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = data.photoUrl,
                                        contentDescription = data.name,
                                        contentScale = ContentScale.Crop,
                                        filterQuality = FilterQuality.High,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(1.2.dp)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = data.name,
                                            tint = IdEmerald,
                                            modifier = Modifier.size((30f * s).dp)
                                        )
                                    }
                                }
                            }

                            if (effectiveQrBitmap != null) {
                                Surface(
                                    shape = RoundedCornerShape((2f * s).dp),
                                    color = IdWhite,
                                    border = BorderStroke(0.6.dp, IdBorder.copy(alpha = 0.55f)),
                                    modifier = Modifier.clickable(onClick = onQrClick)
                                ) {
                                    Image(
                                        bitmap = effectiveQrBitmap,
                                        contentDescription = tr("যাচাইযোগ্য QR কোড", "Verifiable QR Code"),
                                        filterQuality = FilterQuality.None,
                                        modifier = Modifier
                                            .size((55f * s).dp)
                                            .padding((1.5f * s).dp)
                                    )
                                }
                            }
                        }

                        // Right Column: Enlarged 7 rows distributed evenly top-to-bottom so QR side space is completely filled
                        val fieldLabelW = (65f * s).dp
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            ClassicNidFieldRow(
                                label = tr("নাম:", "Name:"),
                                value = data.name,
                                valueColor = IdInk,
                                valueSize = cardSp(11.3f),
                                labelSize = cardSp(9.0f),
                                labelWidthDp = fieldLabelW,
                                boldValue = true
                            )
                            ClassicNidFieldRow(
                                label = tr("পদবি:", "Role:"),
                                value = data.roleOrPosition,
                                valueColor = IdEmeraldDark,
                                valueSize = cardSp(10.0f),
                                labelSize = cardSp(9.0f),
                                labelWidthDp = fieldLabelW,
                                boldValue = true
                            )
                            // Row 3: অবস্থা: কার্ড টাইপ • [সক্রিয়] green badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("অবস্থা:", "Status:"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = cardSp(9.0f),
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = IdMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(fieldLabelW)
                                )
                                Text(
                                    text = "${data.cardTypeLabel} • ",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = cardSp(9.3f),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IdEmeraldDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape((3f * s).dp),
                                    color = if (isActive) IdStatusGreen else IdCrimson
                                ) {
                                    Text(
                                        text = data.statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = cardSp(7.9f),
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = IdWhite,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = (5f * s).dp, vertical = (1f * s).dp)
                                    )
                                }
                            }
                            ClassicNidFieldRow(
                                label = tr("মোবাইল:", "Mobile:"),
                                value = data.phone.ifBlank { "—" },
                                valueColor = IdInk,
                                valueSize = cardSp(9.8f),
                                labelSize = cardSp(9.0f),
                                labelWidthDp = fieldLabelW,
                                boldValue = true
                            )
                            val dobValue = data.formattedDateOfBirth
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onEditDateOfBirth),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("জন্ম তারিখ:", "Birth Date:"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = cardSp(8.9f),
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = IdMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(fieldLabelW)
                                )
                                Text(
                                    text = dobValue.ifBlank { tr("দিন-মাস-সাল দিন", "Set Day-Month-Year") },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = cardSp(9.7f),
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (dobValue.isNotBlank()) IdInk else IdTrustBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            val issueDateText = data.joiningDate.trim()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onEditIssueDate),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("ইস্যু তারিখ:", "Issue Date:"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = cardSp(8.9f),
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = IdMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(fieldLabelW)
                                )
                                Text(
                                    text = issueDateText.ifBlank { tr("তারিখ নির্ধারণ করুন", "Set Issue Date") },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = cardSp(9.7f),
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (issueDateText.isNotBlank()) IdInk else IdTrustBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // Row 7: Prominent Crimson ID NO line aligned cleanly beside bottom of QR code
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "ID NO:",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = cardSp(10.2f)
                                    ),
                                    color = IdInk,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(fieldLabelW)
                                )
                                Text(
                                    text = data.displayIdCode,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = cardSp(11.2f),
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = IdCrimson,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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

@Composable
private fun ClassicNidFieldRow(
    label: String,
    value: String,
    valueColor: Color,
    valueSize: androidx.compose.ui.unit.TextUnit,
    labelSize: androidx.compose.ui.unit.TextUnit,
    labelWidthDp: androidx.compose.ui.unit.Dp,
    boldValue: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = labelSize,
                fontWeight = FontWeight.Medium
            ),
            color = IdMuted,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(labelWidthDp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = valueSize,
                fontWeight = if (boldValue) FontWeight.ExtraBold else FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun IdCardBackView(
    data: DigitalIdCardData,
    signatureBitmap: Bitmap?,
    onEditSignature: () -> Unit,
    onEditAddress: () -> Unit,
    onEditIssueDate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blurredLogoBitmap = remember(context) {
        runCatching {
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.id_card_center_logo)
                ?: BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
            raw?.let { src ->
                IdCardArtworkRenderer.renderBlurredLogoWatermarkBitmap(src, 1080).also {
                    if (src !== it) src.recycle()
                }.asImageBitmap()
            }
        }.getOrNull()
    }
    val autoSignatureBitmap = remember(data.name, signatureBitmap) {
        (signatureBitmap ?: IdCardArtworkRenderer.renderAutoNameSignatureBitmap(data.name, 1600, 520)).asImageBitmap()
    }
    val adminSignatureBitmap = remember {
        IdCardArtworkRenderer.renderAuthorityAdminSignatureBitmap(1600, 520).asImageBitmap()
    }
    val blueOrgSealBitmap = remember(data.orgName, data.appTitle) {
        IdCardArtworkRenderer.renderBlueOrgSealBitmap(data.orgName, data.appTitle, 960).asImageBitmap()
    }
    val pdf417Bitmap = remember(data.barcodePayload) {
        IdCardArtworkRenderer.renderPdf417BarcodeBitmap(data.barcodePayload, 2400, 165).asImageBitmap()
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = IdPaper,
        border = BorderStroke(1.2.dp, IdBorder),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(BD_NID_ASPECT_RATIO)
            .testTag("id_card_back")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val s = (maxWidth.value / 330f).coerceIn(0.72f, 1.85f)
            val fontScaleSafe = LocalDensity.current.fontScale.coerceAtLeast(1f)
            fun cardSp(base: Float) = ((base * s) / fontScaleSafe).sp

            // Exact Reference Double-Rounded Navy-Slate Inset Frame (Back Side)
            val innerFrameShape = RoundedCornerShape((6.5f * s).dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(innerFrameShape)
                    .background(IdWhite)
                    .border(1.1.dp, IdFrameBorder, innerFrameShape)
            ) {
                // Crisp readable center org emblem watermark behind back details
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (blurredLogoBitmap != null) {
                        Image(
                            bitmap = blurredLogoBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = 0.24f,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier
                                .padding(top = (8f * s).dp)
                                .size((118f * s).dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.id_card_center_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = 0.22f,
                            modifier = Modifier
                                .padding(top = (8f * s).dp)
                                .size((114f * s).dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = (7.5f * s).dp, vertical = (4f * s).dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Section 1: Notice + Address/Email + Blood Group
                    Column(verticalArrangement = Arrangement.spacedBy((2.5f * s).dp)) {
                        Text(
                            text = tr(
                                "এই কার্ডটি ${data.orgName} (${data.appTitle})-এর সম্পত্তি। কার্ডটি ব্যবহারকারী ব্যতীত অন্য কোথাও পাওয়া গেলে নিকটস্থ অফিসে জমা দেয়ার জন্য অনুরোধ করা হলো।",
                                "This card is property of ${data.orgName} (${data.appTitle}). If found, please return to the nearest organization office."
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = cardSp(7.1f),
                                lineHeight = cardSp(8.8f),
                                fontWeight = FontWeight.Medium
                            ),
                            color = IdInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1.45f)
                                    .clickable(onClick = onEditAddress),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = tr("ঠিকানা: ", "Address: "),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = cardSp(7.7f),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IdInk
                                )
                                Text(
                                    text = data.address.ifBlank {
                                        tr("কুমিল্লা, বাংলাদেশ (ট্যাপ করুন)", "Cumilla, Bangladesh (Tap)")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = cardSp(7.7f),
                                        lineHeight = cardSp(9.4f),
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (data.address.isNotBlank()) IdInk else IdMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (data.email.isNotBlank()) {
                                Text(
                                    text = data.email,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = cardSp(7.0f),
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = IdInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = (6f * s).dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tr("রক্তের গ্রুপ: ", "Blood Group: "),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = cardSp(7.8f),
                                    fontWeight = FontWeight.Bold
                                ),
                                color = IdInk
                            )
                            Text(
                                text = data.bloodGroup.ifBlank { "N/A" },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = cardSp(9.0f),
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = IdCrimson
                            )
                        }
                    }

                    // Section 2: Exact 3-Column Holder Signature | Authority ADMIN Signature | Blue Seal + Issue Date
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy((6f * s).dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Column 1: Cardholder Signature (compact, neat size)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable(onClick = onEditSignature)
                                    .testTag("edit_signature_box")
                            ) {
                                Image(
                                    bitmap = autoSignatureBitmap,
                                    contentDescription = tr("কার্ডধারীর স্বাক্ষর", "Holder Signature"),
                                    contentScale = ContentScale.Fit,
                                    filterQuality = FilterQuality.High,
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .height((22f * s).dp)
                                )
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = IdMuted.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = (6f * s).dp)
                                )
                                Text(
                                    text = tr("কার্ডধারীর স্বাক্ষর", "Holder Signature"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = cardSp(6.9f),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IdInk,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = (1.5f * s).dp)
                                )
                            }

                            // Column 2: Authority Handwritten Signature #2 ('Admin')
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxSize()
                            ) {
                                Image(
                                    bitmap = adminSignatureBitmap,
                                    contentDescription = tr("কর্তৃপক্ষের স্বাক্ষর (ADMIN)", "Authority Signature (ADMIN)"),
                                    contentScale = ContentScale.Fit,
                                    filterQuality = FilterQuality.High,
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height((23f * s).dp)
                                )
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = IdMuted.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = (6f * s).dp)
                                )
                                Text(
                                    text = tr("প্রদানকারী কর্তৃপক্ষের স্বাক্ষর\n(ADMIN)", "Issuing Authority (ADMIN)"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = cardSp(6.5f),
                                        lineHeight = cardSp(7.8f),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IdInk,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = (1.5f * s).dp)
                                )
                            }

                            // Column 3: Blue Circular Organization Seal
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .fillMaxSize()
                            ) {
                                Image(
                                    bitmap = blueOrgSealBitmap,
                                    contentDescription = tr("${data.orgName}-এর নীল সিল", "Blue Seal of ${data.orgName}"),
                                    contentScale = ContentScale.Fit,
                                    filterQuality = FilterQuality.High,
                                    modifier = Modifier.size((45f * s).dp)
                                )
                            }
                        }
                        val backIssueText = data.joiningDate.trim()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = (1f * s).dp)
                                .clickable(onClick = onEditIssueDate),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = if (backIssueText.isNotBlank()) {
                                    "${tr("প্রদানের তারিখ", "Issued")}: $backIssueText"
                                } else {
                                    tr("প্রদানের তারিখ নির্ধারণ করুন", "Set Issue Date")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = cardSp(6.8f),
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (backIssueText.isNotBlank()) IdInk else IdTrustBlue,
                                maxLines = 1,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    // Section 3: Full-Width Crisp Barcode + Micro Org Footer Line
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = (3f * s).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((2f * s).dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((21f * s).dp)
                                .background(IdWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = pdf417Bitmap,
                                contentDescription = tr("যাচাইযোগ্য বারকোড", "Verification Barcode"),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.None,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text(
                            text = "${data.appTitle} • ${data.orgName} • মানবতার সেবায় নিয়োজিত • স্বেচ্ছাসেবী সংগঠন",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = cardSp(6.1f),
                                fontWeight = FontWeight.Bold
                            ),
                            color = IdMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignaturePadDialog(
    holderName: String,
    onDismiss: () -> Unit,
    onSaveBitmap: (Bitmap) -> Unit,
    onClearSaved: () -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(640, 240)) }
    var drawTick by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                tr("ডিজিটাল স্বাক্ষর আঁকুন", "Draw Digital Signature"),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr("নিচের সাদা বক্সে আঙুল দিয়ে '$holderName'-এর স্বাক্ষর আঁকুন।", "Draw signature for '$holderName' in the white box below."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IdWhite,
                    border = BorderStroke(1.5.dp, IdTrustBlue.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        currentStroke = listOf(offset)
                                        drawTick++
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        currentStroke = currentStroke + change.position
                                        drawTick++
                                    },
                                    onDragEnd = {
                                        if (currentStroke.size > 1) {
                                            strokes.add(currentStroke)
                                        }
                                        currentStroke = emptyList()
                                        drawTick++
                                    },
                                    onDragCancel = {
                                        currentStroke = emptyList()
                                        drawTick++
                                    }
                                )
                            }
                    ) {
                        // Read drawTick to ensure redraw on drag
                        @Suppress("UNUSED_VARIABLE")
                        val trigger = drawTick
                        val strokeStyle = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        (strokes + listOfNotNull(currentStroke.takeIf { it.isNotEmpty() })).forEach { pts ->
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].x, pts[i].y)
                                    }
                                }
                                drawPath(path, color = IdInk, style = strokeStyle)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        strokes.clear()
                        currentStroke = emptyList()
                        drawTick++
                    }) {
                        Text(tr("মুছে ফেলুন", "Clear Canvas"), color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = {
                        onClearSaved()
                        onDismiss()
                    }) {
                        Text(tr("নাম অনুযায়ী স্বয়ংক্রিয় রাখুন", "Use Auto Name Signature"), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        val outW = 640
                        val outH = 240
                        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        val c = AndroidCanvas(bmp)
                        val sx = outW.toFloat() / canvasSize.width.coerceAtLeast(1)
                        val sy = outH.toFloat() / canvasSize.height.coerceAtLeast(1)
                        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.parseColor("#0D3B99")
                            style = AndroidPaint.Style.STROKE
                            strokeWidth = 7f
                            strokeCap = AndroidPaint.Cap.ROUND
                            strokeJoin = AndroidPaint.Join.ROUND
                        }
                        strokes.forEach { pts ->
                            if (pts.size >= 2) {
                                val path = AndroidPath().apply {
                                    moveTo(pts.first().x * sx, pts.first().y * sy)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].x * sx, pts[i].y * sy)
                                    }
                                }
                                c.drawPath(path, p)
                            }
                        }
                        onSaveBitmap(bmp)
                    }
                    onDismiss()
                }
            ) {
                Text(tr("সংরক্ষণ করুন", "Save"), color = MaterialTheme.colorScheme.primary)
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
fun AddressOverrideDialog(
    currentAddress: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var addr by remember(currentAddress) { mutableStateOf(currentAddress) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("আইডি কার্ডের ঠিকানা লিখুন", "Set ID Card Address")) },
        text = {
            OutlinedTextField(
                value = addr,
                onValueChange = { addr = it },
                label = { Text(tr("পূর্ণ ঠিকানা", "Full Address")) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(addr.trim())
                onDismiss()
            }) {
                Text(tr("সংরক্ষণ", "Save"), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateOfBirthOverrideDialog(
    currentDateOfBirth: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val days = (1..31).map { it.toString().padStart(2, '0') }
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val years = (currentYear downTo 1945).map { it.toString() }

    val parsedParts = com.example.core.parseDateOfBirthParts(currentDateOfBirth)
    var selectedDay by remember(currentDateOfBirth) {
        mutableStateOf(parsedParts?.first?.takeIf { it in days } ?: "01")
    }
    var selectedMonth by remember(currentDateOfBirth) {
        mutableStateOf(parsedParts?.second?.takeIf { it in months } ?: "Jan")
    }
    var selectedYear by remember(currentDateOfBirth) {
        mutableStateOf(parsedParts?.third?.takeIf { it in years } ?: "2000")
    }
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("জন্ম তারিখ নির্বাচন করুন", "Set Date of Birth")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "আইডি কার্ডের সামনে স্পষ্টভাবে দেখানোর জন্য দিন, মাস ও সাল নির্বাচন করুন:",
                        "Choose day, month, and year for the front of the ID card:"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = dayExpanded,
                        onExpandedChange = { dayExpanded = !dayExpanded },
                        modifier = Modifier.weight(0.9f)
                    ) {
                        OutlinedTextField(
                            value = selectedDay,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("দিন", "Day")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dayExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dayExpanded, onDismissRequest = { dayExpanded = false }) {
                            days.forEach { d ->
                                DropdownMenuItem(text = { Text(d) }, onClick = { selectedDay = d; dayExpanded = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = !monthExpanded },
                        modifier = Modifier.weight(1.05f)
                    ) {
                        OutlinedTextField(
                            value = selectedMonth,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("মাস", "Month")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                            months.forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { selectedMonth = m; monthExpanded = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = yearExpanded,
                        onExpandedChange = { yearExpanded = !yearExpanded },
                        modifier = Modifier.weight(1.15f)
                    ) {
                        OutlinedTextField(
                            value = selectedYear,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("সাল", "Year")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(yearExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                            years.forEach { y ->
                                DropdownMenuItem(text = { Text(y) }, onClick = { selectedYear = y; yearExpanded = false })
                            }
                        }
                    }
                }
                Text(
                    text = "${tr("নির্বাচিত জন্ম তারিখ", "Selected DOB")}: $selectedDay $selectedMonth $selectedYear",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave("$selectedDay $selectedMonth $selectedYear")
                onDismiss()
            }) {
                Text(tr("সংরক্ষণ", "Save"), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueDateOverrideDialog(
    currentIssueDate: String,
    defaultIssueDate: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val monthPairs = listOf(
        "01" to tr("জানুয়ারি (01)", "Jan (01)"),
        "02" to tr("ফেব্রুয়ারি (02)", "Feb (02)"),
        "03" to tr("মার্চ (03)", "Mar (03)"),
        "04" to tr("এপ্রিল (04)", "Apr (04)"),
        "05" to tr("মে (05)", "May (05)"),
        "06" to tr("জুন (06)", "Jun (06)"),
        "07" to tr("জুলাই (07)", "Jul (07)"),
        "08" to tr("আগস্ট (08)", "Aug (08)"),
        "09" to tr("সেপ্টেম্বর (09)", "Sep (09)"),
        "10" to tr("অক্টোবর (10)", "Oct (10)"),
        "11" to tr("নভেম্বর (11)", "Nov (11)"),
        "12" to tr("ডিসেম্বর (12)", "Dec (12)")
    )
    val days = (1..31).map { it.toString().padStart(2, '0') }
    val cal = remember { java.util.Calendar.getInstance() }
    val currentYear = cal.get(java.util.Calendar.YEAR)
    val years = ((currentYear + 2) downTo 2015).map { it.toString() }

    val parsedParts = com.example.core.parseIssueDateParts(currentIssueDate)
        ?: com.example.core.parseIssueDateParts(defaultIssueDate)
    val todayDay = cal.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    val todayMonth = (cal.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')
    val todayYear = currentYear.toString()

    var selectedDay by remember(currentIssueDate) {
        mutableStateOf(parsedParts?.first?.takeIf { it in days } ?: todayDay)
    }
    var selectedMonth by remember(currentIssueDate) {
        mutableStateOf(parsedParts?.second?.takeIf { m -> monthPairs.any { it.first == m } } ?: todayMonth)
    }
    var selectedYear by remember(currentIssueDate) {
        mutableStateOf(parsedParts?.third?.takeIf { it in years } ?: todayYear)
    }
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }

    val formattedIso = "$selectedYear-$selectedMonth-$selectedDay"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("আইডি কার্ড ইস্যু তারিখ নির্ধারণ", "Set ID Card Issue Date")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "কার্ডের সামনে ও পিছনে ইস্যু/প্রদানের তারিখ (YYYY-MM-DD) মোবাইল থেকেই পরিবর্তন করুন:",
                        "Set the issue date (YYYY-MM-DD) displayed on both Front & Back of the ID card:"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = dayExpanded,
                        onExpandedChange = { dayExpanded = !dayExpanded },
                        modifier = Modifier.weight(0.9f)
                    ) {
                        OutlinedTextField(
                            value = selectedDay,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("দিন", "Day")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dayExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dayExpanded, onDismissRequest = { dayExpanded = false }) {
                            days.forEach { d ->
                                DropdownMenuItem(text = { Text(d) }, onClick = { selectedDay = d; dayExpanded = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = !monthExpanded },
                        modifier = Modifier.weight(1.1f)
                    ) {
                        OutlinedTextField(
                            value = selectedMonth,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("মাস", "Month")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                            monthPairs.forEach { (code, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { selectedMonth = code; monthExpanded = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = yearExpanded,
                        onExpandedChange = { yearExpanded = !yearExpanded },
                        modifier = Modifier.weight(1.15f)
                    ) {
                        OutlinedTextField(
                            value = selectedYear,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("সাল", "Year")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(yearExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                            years.forEach { y ->
                                DropdownMenuItem(text = { Text(y) }, onClick = { selectedYear = y; yearExpanded = false })
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            selectedDay = todayDay
                            selectedMonth = todayMonth
                            selectedYear = todayYear
                        }
                    ) {
                        Text(tr("আজকের তারিখ বসান", "Use Today"), color = MaterialTheme.colorScheme.secondary)
                    }
                    TextButton(
                        onClick = {
                            onSave("")
                            onDismiss()
                        }
                    ) {
                        Text(tr("ডিফল্ট রাখুন", "Reset Default"), color = MaterialTheme.colorScheme.error)
                    }
                }
                Text(
                    text = "${tr("নির্বাচিত ইস্যু তারিখ", "Selected Issue Date")}: $formattedIso",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(formattedIso)
                onDismiss()
            }) {
                Text(tr("সংরক্ষণ", "Save"), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun IdCardFrontPreview() {
    val sampleData = DigitalIdCardData(
        name = "তারিকুল ইসলাম",
        roleOrPosition = "সক্রিয় স্বেচ্ছাসেবক",
        cardTypeLabel = "স্বেচ্ছাসেবক কার্ড",
        bloodGroup = "O+",
        phone = "01700000000",
        email = "tariqul.sheba@gmail.com",
        dateOfBirth = "15 Aug 1999",
        address = "কান্দিরপাড়, কুমিল্লা",
        memberCode = "CUMILLA001",
        statusLabel = "সক্রিয়",
        joiningDate = "2026-12-16"
    )
    Box(modifier = Modifier.padding(12.dp)) {
        IdCardFrontView(data = sampleData, qrImageBitmap = null, onQrClick = {})
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun IdCardBackPreview() {
    val sampleData = DigitalIdCardData(
        name = "তারিকুল ইসলাম",
        roleOrPosition = "সক্রিয় স্বেচ্ছাসেবক",
        cardTypeLabel = "স্বেচ্ছাসেবক কার্ড",
        bloodGroup = "O+",
        phone = "01700000000",
        email = "tariqul.sheba@gmail.com",
        dateOfBirth = "15 Aug 1999",
        address = "কান্দিরপাড়, কুমিল্লা",
        memberCode = "CUMILLA001",
        statusLabel = "সক্রিয়",
        joiningDate = "2026-12-16"
    )
    Box(modifier = Modifier.padding(12.dp)) {
        IdCardBackView(
            data = sampleData,
            signatureBitmap = null,
            onEditSignature = {},
            onEditAddress = {}
        )
    }
}
