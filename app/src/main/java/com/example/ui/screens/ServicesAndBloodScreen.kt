package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppConstants
import com.example.core.QrAndPdfGenerator
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceRequest
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.ImagePickerUploadField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarm

@Composable
fun ServicesAndBloodScreen(
    initialSubTab: Int = 0,
    isLoggedIn: Boolean,
    userProfile: UserProfile?,
    orgConfig: OrganizationConfig,
    servicesState: UiState<List<ServiceCategory>>,
    myRequestsState: UiState<List<ServiceRequest>>,
    bloodDonorsState: UiState<List<BloodDonor>>,
    bloodRequestsState: UiState<List<BloodRequest>>,
    onRequireAuth: (openRegister: Boolean) -> Unit,
    onOpenHelplines: () -> Unit,
    onSubmitServiceRequest: (ServiceCategory?, String, String, String, String, () -> Unit) -> Unit,
    onSaveBloodDonor: (String?, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onSaveBloodRequest: (String?, String, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onUpdateBloodRequestStatus: (String, String) -> Unit
) {
    var selectedSubTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var requestCategory by remember { mutableStateOf<ServiceCategory?>(null) }
    var showServiceRequestDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedOutlinedButton(
                text = tr("সেবা বিভাগ", "Services"),
                onClick = { selectedSubTab = 0 },
                filledTint = selectedSubTab == 0,
                accentColor = if (selectedSubTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                testTag = "subtab_services"
            )
            AnimatedOutlinedButton(
                text = tr("রক্তদান", "Blood"),
                onClick = { selectedSubTab = 1 },
                filledTint = selectedSubTab == 1,
                accentColor = if (selectedSubTab == 1) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                testTag = "subtab_blood"
            )
            AnimatedOutlinedButton(
                text = tr("অনুরোধ", "Requests"),
                onClick = { selectedSubTab = 2 },
                filledTint = selectedSubTab == 2,
                accentColor = if (selectedSubTab == 2) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                testTag = "subtab_my_requests"
            )
        }

        when (selectedSubTab) {
            0 -> ServicesCatalogPane(
                servicesState = servicesState,
                onRequestService = { cat ->
                    if (!isLoggedIn) {
                        onRequireAuth(false)
                    } else {
                        requestCategory = cat
                        showServiceRequestDialog = true
                    }
                }
            )
            1 -> {
                if (!isLoggedIn) {
                    Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Bloodtype,
                            title = tr("রক্তদান ও রক্তের অনুরোধ দেখুন", "View Blood Donors & Requests"),
                            subtitle = tr("রক্তদাতার তালিকা, জরুরি রক্তের অনুরোধ দেখতে বা নতুন অনুরোধ করতে লগইন অথবা নতুন আইডি খুলুন।", "Log in or register to view donors and urgent blood requests."),
                            actionLabel = tr("লগইন / নিবন্ধন করুন", "Login / Register"),
                            onAction = { onRequireAuth(false) }
                        )
                    }
                } else {
                    BloodDonationPane(
                        userProfile = userProfile,
                        orgConfig = orgConfig,
                        bloodDonorsState = bloodDonorsState,
                        bloodRequestsState = bloodRequestsState,
                        onOpenHelplines = onOpenHelplines,
                        onSaveBloodDonor = onSaveBloodDonor,
                        onSaveBloodRequest = onSaveBloodRequest,
                        onUpdateBloodRequestStatus = onUpdateBloodRequestStatus
                    )
                }
            }
            else -> {
                if (!isLoggedIn) {
                    Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.VolunteerActivism,
                            title = tr("সেবার অনুরোধ পাঠাতে লগইন করুন", "Log In to Request Service"),
                            subtitle = tr("আপনার মানবিক সহায়তার অনুরোধ জমা দিতে এবং অবস্থা জানতে লগইন অথবা নতুন আইডি খুলুন।", "Sign in or create an account to submit and track requests."),
                            actionLabel = tr("লগইন / নিবন্ধন করুন", "Login / Register"),
                            onAction = { onRequireAuth(false) }
                        )
                    }
                } else {
                    MyServiceRequestsPane(
                        myRequestsState = myRequestsState,
                        onNewRequest = {
                            requestCategory = null
                            showServiceRequestDialog = true
                        }
                    )
                }
            }
        }
    }

    if (showServiceRequestDialog) {
        ServiceRequestDialog(
            category = requestCategory,
            defaultPhone = userProfile?.phone.orEmpty(),
            onDismiss = { showServiceRequestDialog = false },
            onSubmit = { customTitle, details, location, phone ->
                onSubmitServiceRequest(requestCategory, customTitle, details, location, phone) {
                    showServiceRequestDialog = false
                    selectedSubTab = 2
                }
            }
        )
    }
}

@Composable
private fun ServicesCatalogPane(
    servicesState: UiState<List<ServiceCategory>>,
    onRequestService: (ServiceCategory) -> Unit
) {
    when (servicesState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
            Text(servicesState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val activeServices = servicesState.data.filter { it.active }
            if (activeServices.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                    BengaliEmptyState(
                        icon = Icons.Outlined.MedicalServices,
                        title = tr("কোনো সেবা বিভাগ এখনো যুক্ত হয়নি", "No service categories added yet"),
                        subtitle = tr("অ্যাডমিন প্যানেল থেকে মানবিক সেবার বিভাগ যুক্ত করলে এখানে প্রদর্শিত হবে।", "Service categories added from the admin panel will appear here.")
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeServices, key = { it.id }) { service ->
                        EmbossedCard(onClick = { onRequestService(service) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    modifier = Modifier.size(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = serviceIconForKey(service.iconKey),
                                            contentDescription = service.title,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = service.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (service.description.isNotBlank()) {
                                        Text(
                                            text = service.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            AnimatedOutlinedButton(
                                text = tr("সেবার অনুরোধ করুন", "Request Service"),
                                onClick = { onRequestService(service) },
                                icon = Icons.Outlined.Add,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyServiceRequestsPane(
    myRequestsState: UiState<List<ServiceRequest>>,
    onNewRequest: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AnimatedOutlinedButton(
                text = tr("নতুন সেবার অনুরোধ পাঠান", "Send New Service Request"),
                onClick = onNewRequest,
                icon = Icons.Outlined.Add,
                filledTint = true,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        when (myRequestsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                Text(myRequestsState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (myRequestsState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.VolunteerActivism,
                            title = tr("আপনার কোনো সেবার অনুরোধ নেই", "No service requests yet"),
                            subtitle = tr("কোনো মানবিক সহায়তার প্রয়োজন হলে উপরের বোতাম থেকে অনুরোধ করুন।", "Tap the button above if you need humanitarian support.")
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(myRequestsState.data, key = { it.id }) { req ->
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(req.serviceTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    StatusPill(
                                        label = serviceStatusLabel(req.status),
                                        color = when (req.status) {
                                            "completed", "approved" -> MaterialTheme.colorScheme.primary
                                            "rejected" -> MaterialTheme.colorScheme.error
                                            else -> AmberWarm
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(req.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${tr("স্থান", "Location")}: ${req.location} • ${tr("ফোন", "Phone")}: ${req.contactPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BloodDonationPane(
    userProfile: UserProfile?,
    orgConfig: OrganizationConfig,
    bloodDonorsState: UiState<List<BloodDonor>>,
    bloodRequestsState: UiState<List<BloodRequest>>,
    onOpenHelplines: () -> Unit,
    onSaveBloodDonor: (String?, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onSaveBloodRequest: (String?, String, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onUpdateBloodRequestStatus: (String, String) -> Unit
) {
    val context = LocalContext.current
    var showDonors by remember { mutableStateOf(false) }
    var filterGroup by remember { mutableStateOf("সব") }
    var showDonorDialog by remember { mutableStateOf(false) }
    var showRequestDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedOutlinedButton(
                text = tr("রক্তের অনুরোধ", "Blood Requests"),
                onClick = { showDonors = false },
                filledTint = !showDonors,
                accentColor = if (!showDonors) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AnimatedOutlinedButton(
                text = tr("রক্তদাতা তালিকা", "Blood Donors"),
                onClick = { showDonors = true },
                filledTint = showDonors,
                accentColor = if (showDonors) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filterGroup == "সব",
                    onClick = { filterGroup = "সব" },
                    label = { Text(tr("সব গ্রুপ", "All Groups")) }
                )
            }
            items(AppConstants.BLOOD_GROUPS) { bg ->
                FilterChip(
                    selected = filterGroup == bg,
                    onClick = { filterGroup = bg },
                    label = { Text(bg) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedOutlinedButton(
                text = if (showDonors) tr("রক্তদাতা হিসেবে যুক্ত হোন", "Join as Donor") else tr("নতুন রক্তের অনুরোধ করুন", "Request Blood"),
                onClick = { if (showDonors) showDonorDialog = true else showRequestDialog = true },
                icon = Icons.Outlined.Add,
                filledTint = true,
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
                testTag = "blood_primary_action_btn"
            )
            AnimatedOutlinedButton(
                text = tr("হেল্পলাইন", "Helpline"),
                onClick = onOpenHelplines,
                icon = Icons.Outlined.SupportAgent,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (!showDonors) {
            when (bloodRequestsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                    Text(bloodRequestsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val list = bloodRequestsState.data.filter {
                        filterGroup == "সব" || it.bloodGroup == filterGroup
                    }
                    if (list.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                            BengaliEmptyState(
                                icon = Icons.Outlined.Bloodtype,
                                title = tr("কোনো রক্তের অনুরোধ নেই", "No blood requests"),
                                subtitle = tr("জরুরি রক্তের প্রয়োজনে উপরের বোতাম থেকে অনুরোধ যুক্ত করুন।", "Add an urgent blood request using the button above.")
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(list, key = { it.id }) { req ->
                                EmbossedCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                modifier = Modifier.size(44.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = req.bloodGroup,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.tertiary
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(req.patientName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                                Text("${req.hospital}, ${req.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        StatusPill(
                                            label = when (req.urgency) {
                                                "critical" -> tr("অতি জরুরি", "Critical")
                                                "urgent" -> tr("জরুরি", "Urgent")
                                                else -> tr("সাধারণ", "Normal")
                                            },
                                            color = if (req.urgency == "critical") MaterialTheme.colorScheme.tertiary else AmberWarm
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${tr("তারিখ", "Date")}: ${req.requiredDate} • ${tr("পরিমাণ", "Units")}: ${req.units} • ${bloodStatusLabel(req.status)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedOutlinedButton(
                                            text = "${tr("কল করুন", "Call")} (${req.contact})",
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${req.contact}"))
                                                context.startActivity(intent)
                                            },
                                            icon = Icons.Outlined.Call,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        AnimatedOutlinedButton(
                                            text = tr("শেয়ার", "Share"),
                                            onClick = { QrAndPdfGenerator.shareBloodRequestText(context, req) },
                                            icon = Icons.Outlined.Share,
                                            accentColor = MaterialTheme.colorScheme.secondary
                                        )
                                        val canClose = (req.requesterUid == userProfile?.uid || userProfile?.hasPermission("manage_blood") == true) && req.status == "open"
                                        if (canClose) {
                                            AnimatedOutlinedButton(
                                                text = tr("সম্পন্ন", "Fulfilled"),
                                                onClick = { onUpdateBloodRequestStatus(req.id, "fulfilled") },
                                                icon = Icons.Outlined.CheckCircle,
                                                accentColor = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (bloodDonorsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) {
                    Text(bloodDonorsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val donors = bloodDonorsState.data.filter {
                        filterGroup == "সব" || it.bloodGroup == filterGroup
                    }
                    if (donors.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopCenter) {
                            BengaliEmptyState(
                                icon = Icons.Outlined.Bloodtype,
                                title = tr("কোনো রক্তদাতা যুক্ত নেই", "No blood donors registered"),
                                subtitle = tr("স্বেচ্ছায় রক্তদানে আগ্রহীরা রক্তদাতা তালিকায় নাম যুক্ত করতে পারেন।", "Volunteers willing to donate blood can register here.")
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(donors, key = { it.id }) { donor ->
                                EmbossedCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (donor.photoURL.isNotBlank()) {
                                            AsyncImage(
                                                model = donor.photoURL,
                                                contentDescription = donor.donorName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(48.dp).clip(CircleShape)
                                            )
                                        } else {
                                            Surface(
                                                modifier = Modifier.size(48.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(donor.bloodGroup, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.titleSmall)
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(donor.donorName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = "${tr("রক্তের গ্রুপ", "Blood")}: ${donor.bloodGroup} • ${tr("মোট দান", "Donations")}: ${donor.donationCount}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (donor.lastDonation.isNotBlank()) {
                                                Text(
                                                    text = "${tr("শেষ রক্তদান", "Last donation")}: ${donor.lastDonation}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        StatusPill(
                                            label = if (donor.availability == "available") tr("প্রস্তুত", "Available") else tr("ব্যস্ত", "Busy"),
                                            color = if (donor.availability == "available") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AnimatedOutlinedButton(
                                        text = tr("যোগাযোগ করুন", "Call Donor"),
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${donor.phone}"))
                                            context.startActivity(intent)
                                        },
                                        icon = Icons.Outlined.Call,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDonorDialog) {
        BloodDonorFormDialog(
            initialName = userProfile?.name.orEmpty(),
            initialPhone = userProfile?.phone.orEmpty(),
            initialBloodGroup = userProfile?.bloodGroup.orEmpty().ifBlank { "O+" },
            initialPhoto = userProfile?.photoURL.orEmpty(),
            orgConfig = orgConfig,
            onDismiss = { showDonorDialog = false },
            onSubmit = { name, photo, group, phone, count, lastDate, availability ->
                onSaveBloodDonor(null, name, photo, group, phone, count, lastDate, availability) {
                    showDonorDialog = false
                }
            }
        )
    }

    if (showRequestDialog) {
        BloodRequestFormDialog(
            defaultContact = userProfile?.phone.orEmpty(),
            onDismiss = { showRequestDialog = false },
            onSubmit = { patient, group, hospital, loc, reqDate, units, contact, urgency ->
                onSaveBloodRequest(null, patient, group, hospital, loc, reqDate, units, contact, urgency) {
                    showRequestDialog = false
                }
            }
        )
    }
}

@Composable
private fun ServiceRequestDialog(
    category: ServiceCategory?,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(category?.title.orEmpty()) }
    var details by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(category?.title ?: tr("সেবার অনুরোধ", "Service Request")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (category == null) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("সেবার ধরন *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("বিস্তারিত বিবরণ *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("ঠিকানা / এলাকা *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("যোগাযোগের ফোন নম্বর *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && details.isNotBlank() && location.isNotBlank() && phone.isNotBlank()) {
                        onSubmit(title, details, location, phone)
                    }
                }
            ) { Text(tr("জমা দিন", "Submit"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodDonorFormDialog(
    initialName: String,
    initialPhone: String,
    initialBloodGroup: String,
    initialPhoto: String,
    orgConfig: OrganizationConfig,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, Long, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var photo by remember { mutableStateOf(initialPhoto) }
    var group by remember { mutableStateOf(initialBloodGroup.ifBlank { "O+" }) }
    var groupExpanded by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf(initialPhone) }
    var countStr by remember { mutableStateOf("0") }
    var lastDate by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf("available") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("রক্তদাতার তথ্য", "Blood Donor Info")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = groupExpanded, onExpandedChange = { groupExpanded = !groupExpanded }) {
                    OutlinedTextField(
                        value = group,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = groupExpanded, onDismissRequest = { groupExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { group = bg; groupExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ফোন নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = countStr, onValueChange = { countStr = it }, label = { Text("মোট রক্তদানের সংখ্যা") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lastDate, onValueChange = { lastDate = it }, label = { Text("শেষ রক্তদানের তারিখ (যেমন: ২০২৬-১০-১২)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = availability == "available", onClick = { availability = "available" }, label = { Text("রক্তদানে প্রস্তুত") })
                    FilterChip(selected = availability == "unavailable", onClick = { availability = "unavailable" }, label = { Text("আপাতত ব্যস্ত") })
                }
                ImagePickerUploadField(
                    label = "রক্তদাতার ছবি (ঐচ্ছিক)",
                    imageUrl = photo,
                    onImageUrlChange = { photo = it },
                    orgConfig = orgConfig
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && phone.isNotBlank()) {
                    onSubmit(name, photo, group, phone, countStr.toLongOrNull() ?: 0L, lastDate, availability)
                }
            }) { Text(tr("সংরক্ষণ করুন", "Save"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodRequestFormDialog(
    defaultContact: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, Long, String, String) -> Unit
) {
    var patientName by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var groupExpanded by remember { mutableStateOf(false) }
    var hospital by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("কুমিল্লা") }
    var requiredDate by remember { mutableStateOf("") }
    var unitsStr by remember { mutableStateOf("1") }
    var contact by remember { mutableStateOf(defaultContact) }
    var urgency by remember { mutableStateOf("urgent") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("নতুন রক্তের অনুরোধ", "New Blood Request")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("রোগীর নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = groupExpanded, onExpandedChange = { groupExpanded = !groupExpanded }) {
                    OutlinedTextField(
                        value = bloodGroup,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("প্রয়োজনীয় রক্তের গ্রুপ *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = groupExpanded, onDismissRequest = { groupExpanded = false }) {
                        AppConstants.BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; groupExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = hospital, onValueChange = { hospital = it }, label = { Text("হাসপাতালের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("অবস্থান / এলাকা *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = requiredDate, onValueChange = { requiredDate = it }, label = { Text("কবে প্রয়োজন (তারিখ/সময়) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unitsStr, onValueChange = { unitsStr = it }, label = { Text("কত ব্যাগ প্রয়োজন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("যোগাযোগের ফোন নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = urgency == "normal", onClick = { urgency = "normal" }, label = { Text("সাধারণ") })
                    FilterChip(selected = urgency == "urgent", onClick = { urgency = "urgent" }, label = { Text("জরুরি") })
                    FilterChip(selected = urgency == "critical", onClick = { urgency = "critical" }, label = { Text("অতি জরুরি") })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (patientName.isNotBlank() && hospital.isNotBlank() && location.isNotBlank() && contact.isNotBlank()) {
                    onSubmit(
                        patientName,
                        bloodGroup,
                        hospital,
                        location,
                        requiredDate.ifBlank { "আজই" },
                        (unitsStr.toLongOrNull() ?: 1L).coerceIn(1L, 20L),
                        contact,
                        urgency
                    )
                }
            }) { Text(tr("প্রকাশ করুন", "Post"), color = MaterialTheme.colorScheme.tertiary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

fun serviceIconForKey(key: String): ImageVector = when (key) {
    "blood" -> Icons.Outlined.Bloodtype
    "medical" -> Icons.Outlined.LocalHospital
    "food" -> Icons.Outlined.Restaurant
    "education" -> Icons.Outlined.School
    "winter" -> Icons.Outlined.AcUnit
    "relief" -> Icons.Outlined.VolunteerActivism
    "emergency" -> Icons.Outlined.Emergency
    "family" -> Icons.Outlined.FavoriteBorder
    "construction" -> Icons.Outlined.Construction
    "environment" -> Icons.Outlined.Eco
    "volunteer" -> Icons.Outlined.VolunteerActivism
    else -> Icons.Outlined.MedicalServices
}

private fun serviceStatusLabel(status: String): String = when (status) {
    "in_review" -> "পর্যালোচনাধীন"
    "approved" -> "অনুমোদিত"
    "completed" -> "সম্পন্ন"
    "rejected" -> "বাতিল"
    else -> "অপেক্ষমাণ"
}

private fun bloodStatusLabel(status: String): String = when (status) {
    "fulfilled" -> "সম্পন্ন হয়েছে"
    "cancelled" -> "বাতিল"
    else -> "খোলা আছে"
}
