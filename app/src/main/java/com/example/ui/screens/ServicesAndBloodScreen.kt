package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarm

import androidx.compose.material.icons.outlined.Verified
import androidx.compose.ui.text.font.FontWeight

@Composable
fun ServicesAndBloodScreen(
    initialSubTab: Int = 0,
    isLoggedIn: Boolean,
    isOrgUser: Boolean = false,
    userProfile: UserProfile?,
    orgConfig: OrganizationConfig,
    servicesState: UiState<List<ServiceCategory>>,
    myRequestsState: UiState<List<ServiceRequest>>,
    bloodDonorsState: UiState<List<BloodDonor>>,
    bloodRequestsState: UiState<List<BloodRequest>>,
    onRequireAuth: (openRegister: Boolean) -> Unit,
    onOpenHelplines: () -> Unit,
    onSubmitServiceRequest: (ServiceCategory?, String, String, String, String, () -> Unit) -> Unit,
    onDeleteServiceRequest: (String) -> Unit = {},
    onSaveBloodDonor: (String?, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onSaveBloodRequest: (String?, String, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onUpdateBloodRequestStatus: (String, String) -> Unit,
    onDeleteBloodRequest: (String) -> Unit = {},
    onSendTargetedBloodAlert: (String, String, String, String, Long, String, String, () -> Unit) -> Unit
) {
    var selectedSubTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var requestCategory by remember { mutableStateOf<ServiceCategory?>(null) }
    var showServiceRequestDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isLoggedIn) {
            val stripColor = if (isOrgUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = stripColor.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isOrgUser) Icons.Outlined.Verified else Icons.Outlined.VolunteerActivism,
                        contentDescription = null,
                        tint = stripColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isOrgUser) tr(
                            "সংগঠন সদস্য: আপনি রক্তদাতা, সেবা ও সদস্য সুবিধাসমূহ অগ্রাধিকারভিত্তিতে ব্যবহার করতে পারবেন।",
                            "Organization Member: Priority access to donor network, services & member tools."
                        ) else tr(
                            "সাধারণ ব্যবহারকারী: মানবিক সেবা ও রক্তের অনুরোধ করতে পারবেন।",
                            "General User: Request humanitarian aid or blood support."
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = stripColor
                    )
                }
            }
        }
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
                        onUpdateBloodRequestStatus = onUpdateBloodRequestStatus,
                        onDeleteBloodRequest = onDeleteBloodRequest,
                        onSendTargetedBloodAlert = onSendTargetedBloodAlert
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
                        },
                        onDeleteRequest = onDeleteServiceRequest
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
    onNewRequest: () -> Unit,
    onDeleteRequest: (String) -> Unit
) {
    var requestToDelete by remember { mutableStateOf<ServiceRequest?>(null) }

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
                                    Text(req.serviceTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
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
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = tr("অনুরোধ মুছুন", "Delete Request"),
                                    onClick = { requestToDelete = req },
                                    icon = Icons.Outlined.Delete,
                                    accentColor = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.fillMaxWidth().testTag("delete_service_request_${req.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    requestToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { requestToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("অনুরোধ মুছে ফেলবেন?", "Delete Request?")) },
            text = {
                Text(
                    text = tr(
                        "'${target.serviceTitle}' সেবার অনুরোধটি স্থায়ীভাবে মুছে যাবে।",
                        "This request for '${target.serviceTitle}' will be permanently deleted."
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = target.id
                        requestToDelete = null
                        onDeleteRequest(id)
                    },
                    modifier = Modifier.testTag("confirm_delete_service_request_btn")
                ) {
                    Text(tr("মুছুন", "Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { requestToDelete = null }) {
                    Text(tr("বাতিল", "Cancel"))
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
