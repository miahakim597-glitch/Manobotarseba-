package com.example.ui.screens.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.Beneficiary
import com.example.data.model.BloodRequest
import com.example.data.model.DonationRecord
import com.example.data.model.EmergencyHelpline
import com.example.data.model.ExpenseRecord
import com.example.data.model.FinancialSummary
import com.example.data.model.HumanitarianActivity
import com.example.data.model.JoinApplication
import com.example.data.model.MemberContribution
import com.example.data.model.NoticeItem
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceRequest
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.data.model.VolunteerLog
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.BloodRequestFormDialog
import com.example.ui.screens.helplineCategoryLabel

import androidx.compose.material.icons.outlined.PersonAdd

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    currentUser: UserProfile,
    orgConfig: OrganizationConfig,
    allUsers: List<UserProfile>,
    members: List<OrgMember>,
    volunteers: List<Volunteer>,
    volunteerLogs: List<VolunteerLog>,
    joinApplications: List<JoinApplication>,
    beneficiaries: List<Beneficiary>,
    helplinesState: UiState<List<EmergencyHelpline>>,
    servicesState: UiState<List<ServiceCategory>>,
    serviceRequests: List<ServiceRequest>,
    activitiesState: UiState<List<HumanitarianActivity>>,
    bloodRequestsState: UiState<List<BloodRequest>>,
    noticesState: UiState<List<NoticeItem>>,
    contributions: List<MemberContribution>,
    donations: List<DonationRecord>,
    expenses: List<ExpenseRecord>,
    financialSummary: FinancialSummary,
    onSaveMember: (String?, String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onSaveVolunteer: (String?, String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteVolunteer: (String) -> Unit,
    onLogVolunteerAttendance: (Volunteer, String, String, Long, String) -> Unit,
    onProcessJoinApplication: (JoinApplication, Boolean, String, String) -> Unit,
    onSaveBeneficiary: (String?, String, String, String, String, Long, String, String, String) -> Unit,
    onRecordRepeatAid: (Beneficiary, String, String) -> Unit,
    onDeleteBeneficiary: (String) -> Unit,
    onSaveHelpline: (String?, String, String, String, String, String) -> Unit,
    onDeleteHelpline: (String) -> Unit,
    onSaveServiceCategory: (String?, String, String, String, String, Boolean, Long) -> Unit,
    onAddStandardTwelveServices: () -> Unit,
    onDeleteServiceCategory: (String) -> Unit,
    onUpdateServiceRequestStatus: (String, String) -> Unit,
    onSaveActivity: (String?, String, String, String, String, List<String>, String, String, Long, Long, Double, String) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onSaveBloodRequest: (String?, String, String, String, String, String, Long, String, String) -> Unit,
    onAddContribution: (String, String, Double, Double, String, String, String) -> Unit,
    onDeleteContribution: (String) -> Unit,
    onSendContributionReminder: (MemberContribution) -> Unit,
    onAddDonation: (String, Double, String, String, String) -> Unit,
    onDeleteDonation: (String) -> Unit,
    onAddExpense: (String, String, Double, String, String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onSaveNotice: (String?, String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit,
    allNotifications: List<com.example.data.model.AppNotification> = emptyList(),
    onDeleteNotification: (String) -> Unit = {},
    onPurgeExpiredNotifications: () -> Unit = {},
    onClearAllNotifications: () -> Unit = {},
    onSendNotification: (String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, done -> done() },
    onAutoCheckExpiredNotifications: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onUpdateUserRole: (String, String, List<String>, String, String) -> Unit,
    onCreateOrgUser: (String, String, String, String, String, String, String, String, String, String, String, String, String, List<String>, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, cb -> cb(false, "") },
    onSaveOrgConfig: (OrganizationConfig) -> Unit,
    onBack: () -> Unit
) {
    val services = (servicesState as? UiState.Success)?.data.orEmpty()
    val helplines = (helplinesState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val bloodRequests = (bloodRequestsState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()

    var activeSection by remember { mutableStateOf("overview") }
    var requestedPeopleTab by remember { mutableIntStateOf(0) }
    val pendingAppsCount = joinApplications.count { it.status == "pending" }

    // Quick-action dialog triggers
    var showQuickCreateOrgUser by remember { mutableStateOf(false) }
    var showQuickMember by remember { mutableStateOf(false) }
    var showQuickVolunteer by remember { mutableStateOf(false) }
    var showQuickActivity by remember { mutableStateOf(false) }
    var showQuickBloodRequest by remember { mutableStateOf(false) }
    var showQuickContribution by remember { mutableStateOf(false) }
    var showQuickDonation by remember { mutableStateOf(false) }
    var showQuickExpense by remember { mutableStateOf(false) }
    var showQuickNotice by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val bg = MaterialTheme.colorScheme.background

    val sections = buildList {
        add("overview" to tr("ড্যাশবোর্ড", "Dashboard"))
        if (currentUser.hasPermission("manage_members")) {
            val peopleTitle = if (pendingAppsCount > 0) {
                tr("সদস্য ও আবেদন ($pendingAppsCount)", "Members & Apps ($pendingAppsCount)")
            } else {
                tr("সদস্য ও আবেদন", "Members & Apps")
            }
            add("people" to peopleTitle)
        }
        if (currentUser.hasPermission("manage_services") || currentUser.hasPermission("manage_activities") || currentUser.hasPermission("manage_members")) {
            add("beneficiaries" to tr("উপকারভোগী (${beneficiaries.size})", "Beneficiaries (${beneficiaries.size})"))
        }
        if (currentUser.hasPermission("manage_services")) {
            add("services" to tr("সেবা ব্যবস্থাপনা", "Services"))
            add("helplines" to tr("হেল্পলাইন", "Helplines"))
        }
        if (currentUser.hasPermission("manage_activities") || currentUser.hasPermission("manage_notices")) {
            add("activities_notices" to tr("কার্যক্রম ও নোটিশ", "Activities & Notices"))
        }
        if (currentUser.isAdminOrAbove) {
            add("notifications" to tr("বিজ্ঞপ্তি (${allNotifications.size})", "Notifications (${allNotifications.size})"))
        }
        if (currentUser.hasPermission("manage_finance")) add("finance" to tr("আর্থিক হিসাব", "Finance"))
        if (currentUser.isSuperAdmin || currentUser.hasPermission("manage_settings")) {
            add("rbac_settings" to tr("অ্যাডমিন ও সেটিংস", "Admin & Settings"))
        }
    }

    Scaffold(
        containerColor = bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tr("অ্যাডমিন প্যানেল", "Admin Panel"), style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (currentUser.isSuperAdmin) tr("সুপার অ্যাডমিন — পূর্ণ নিয়ন্ত্রণ", "Super Admin — Full Control")
                            else tr("অ্যাডমিন নিয়ন্ত্রণ", "Admin Controls"),
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                },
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
            val validSection = if (sections.any { it.first == activeSection }) activeSection else "overview"

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sections) { (key, label) ->
                    FilterChip(
                        selected = validSection == key,
                        onClick = {
                            if (key != "people") requestedPeopleTab = 0
                            activeSection = key
                        },
                        label = { Text(label) }
                    )
                }
            }

            when (validSection) {
                "overview" -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pendingAppsCount > 0 && currentUser.hasPermission("manage_members")) {
                        item {
                            EmbossedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("নতুন স্বেচ্ছাসেবক / সদস্য আবেদন!", "Pending Volunteer / Member Applications!"),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tertiary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = tr(
                                                "মোট ${pendingAppsCount}টি আবেদন যাচাই ও অনুমোদনের অপেক্ষায় রয়েছে।",
                                                "$pendingAppsCount application(s) waiting for admin verification & position assignment."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(label = "$pendingAppsCount", color = tertiary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedOutlinedButton(
                                    text = tr("আবেদনসমূহ যাচাই করুন", "Review Applications"),
                                    onClick = {
                                        requestedPeopleTab = 2
                                        activeSection = "people"
                                    },
                                    icon = Icons.Outlined.VolunteerActivism,
                                    filledTint = true,
                                    accentColor = tertiary,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_review_pending_apps_btn")
                                )
                            }
                        }
                    }
                    item {
                        Text(tr("সংগঠনের সারসংক্ষেপ", "Organization Overview"), style = MaterialTheme.typography.titleMedium, color = onSurface)
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard(tr("মোট সদস্য", "Total Members"), "${members.size}", primary, Modifier.weight(1f))
                                MetricCard(tr("স্বেচ্ছাসেবক", "Volunteers"), "${volunteers.size}", secondary, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard(tr("সক্রিয় সেবা", "Active Services"), "${services.count { it.active }}", primary, Modifier.weight(1f))
                                MetricCard(tr("সম্পন্ন কার্যক্রম", "Completed"), "${activities.count { it.status == "completed" }}", secondary, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard(tr("রক্তের অনুরোধ", "Blood Requests"), "${bloodRequests.count { it.status == "open" }}", tertiary, Modifier.weight(1f))
                                MetricCard(tr("উপকারভোগী", "Beneficiaries"), "${beneficiaries.size}", secondary, Modifier.weight(1f))
                            }
                            MetricCard(tr("বর্তমান তহবিল", "Current Balance"), "৳${financialSummary.currentBalance.toInt()}", primary, Modifier.fillMaxWidth())
                            if (currentUser.hasPermission("manage_finance")) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MetricCard(tr("মোট চাঁদা", "Contributions"), "৳${financialSummary.totalContributions.toInt()}", primary, Modifier.weight(1f))
                                    MetricCard(tr("মোট অনুদান", "Donations"), "৳${financialSummary.totalDonations.toInt()}", secondary, Modifier.weight(1f))
                                    MetricCard(tr("মোট ব্যয়", "Expenses"), "৳${financialSummary.totalExpenses.toInt()}", tertiary, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(tr("দ্রুত কার্যক্রম", "Quick Actions"), style = MaterialTheme.typography.titleMedium, color = onSurface)
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (currentUser.hasPermission("manage_members")) {
                                AnimatedOutlinedButton(
                                    text = tr("ইমেইল-পাসওয়ার্ডে সংগঠন ইউজার তৈরি", "Create Org User (Email & Password)"),
                                    onClick = { showQuickCreateOrgUser = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    icon = Icons.Outlined.PersonAdd,
                                    filledTint = true,
                                    accentColor = primary,
                                    testTag = "admin_quick_create_org_user_btn"
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnimatedOutlinedButton(tr("সদস্য যোগ", "Add Member"), { showQuickMember = true }, Modifier.weight(1f), Icons.Outlined.Group)
                                    AnimatedOutlinedButton(tr("স্বেচ্ছাসেবক যোগ", "Add Volunteer"), { showQuickVolunteer = true }, Modifier.weight(1f), Icons.Outlined.VolunteerActivism, accentColor = secondary)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (currentUser.hasPermission("manage_activities")) {
                                    AnimatedOutlinedButton(tr("কার্যক্রম যোগ", "Add Activity"), { showQuickActivity = true }, Modifier.weight(1f), Icons.Outlined.Add)
                                }
                                if (currentUser.hasPermission("manage_blood")) {
                                    AnimatedOutlinedButton(tr("রক্তের অনুরোধ", "Blood Request"), { showQuickBloodRequest = true }, Modifier.weight(1f), Icons.Outlined.Bloodtype, accentColor = tertiary)
                                }
                            }
                            if (currentUser.hasPermission("manage_finance")) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnimatedOutlinedButton(tr("চাঁদা যোগ", "Add Fee"), { showQuickContribution = true }, Modifier.weight(1f), Icons.Outlined.AccountBalanceWallet)
                                    AnimatedOutlinedButton(tr("অনুদান যোগ", "Add Donation"), { showQuickDonation = true }, Modifier.weight(1f), Icons.Outlined.Add, accentColor = secondary)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnimatedOutlinedButton(tr("ব্যয় যোগ", "Add Expense"), { showQuickExpense = true }, Modifier.weight(1f), Icons.Outlined.Add, accentColor = tertiary)
                                    if (currentUser.hasPermission("manage_notices")) {
                                        AnimatedOutlinedButton(tr("নোটিশ তৈরি", "Add Notice"), { showQuickNotice = true }, Modifier.weight(1f), Icons.Outlined.Campaign, accentColor = secondary)
                                    }
                                }
                            } else if (currentUser.hasPermission("manage_notices")) {
                                AnimatedOutlinedButton(tr("নোটিশ তৈরি করুন", "Create Notice"), { showQuickNotice = true }, Modifier.fillMaxWidth(), Icons.Outlined.Campaign, accentColor = secondary)
                            }
                        }
                    }
                }

                "people" -> AdminPeoplePane(
                    initialSubTab = requestedPeopleTab,
                    isSuperAdmin = currentUser.isSuperAdmin,
                    allUsers = allUsers,
                    members = members,
                    volunteers = volunteers,
                    volunteerLogs = volunteerLogs,
                    joinApplications = joinApplications,
                    orgConfig = orgConfig,
                    onSaveMember = onSaveMember,
                    onDeleteMember = onDeleteMember,
                    onSaveVolunteer = onSaveVolunteer,
                    onDeleteVolunteer = onDeleteVolunteer,
                    onLogVolunteerAttendance = onLogVolunteerAttendance,
                    onProcessJoinApplication = onProcessJoinApplication,
                    onCreateOrgUser = onCreateOrgUser,
                    onUpdateUserRole = onUpdateUserRole
                )

                "beneficiaries" -> AdminBeneficiariesPane(
                    beneficiaries = beneficiaries,
                    onSaveBeneficiary = onSaveBeneficiary,
                    onRecordRepeatAid = onRecordRepeatAid,
                    onDeleteBeneficiary = onDeleteBeneficiary
                )

                "services" -> AdminServicesPane(
                    services = services,
                    requests = serviceRequests,
                    onSaveCategory = onSaveServiceCategory,
                    onAddStandardTwelve = onAddStandardTwelveServices,
                    onDeleteCategory = onDeleteServiceCategory,
                    onUpdateRequestStatus = onUpdateServiceRequestStatus
                )

                "helplines" -> AdminHelplinesPane(
                    helplines = helplines,
                    onSaveHelpline = onSaveHelpline,
                    onDeleteHelpline = onDeleteHelpline
                )

                "activities_notices" -> AdminActivitiesAndNoticesPane(
                    activities = activities,
                    notices = notices,
                    orgConfig = orgConfig,
                    canManageActivities = currentUser.hasPermission("manage_activities"),
                    canManageNotices = currentUser.hasPermission("manage_notices"),
                    onSaveActivity = onSaveActivity,
                    onDeleteActivity = onDeleteActivity,
                    onSaveNotice = onSaveNotice,
                    onDeleteNotice = onDeleteNotice
                )

                "notifications" -> AdminNotificationsPane(
                    notifications = allNotifications,
                    allUsers = allUsers,
                    onDeleteNotification = onDeleteNotification,
                    onPurgeExpiredNotifications = onPurgeExpiredNotifications,
                    onClearAllNotifications = onClearAllNotifications,
                    onSendNotification = onSendNotification,
                    onAutoCheckExpired = onAutoCheckExpiredNotifications
                )

                "finance" -> AdminFinancePane(
                    summary = financialSummary,
                    contributions = contributions,
                    donations = donations,
                    expenses = expenses,
                    registeredUsers = allUsers,
                    onAddContribution = onAddContribution,
                    onDeleteContribution = onDeleteContribution,
                    onSendContributionReminder = onSendContributionReminder,
                    onAddDonation = onAddDonation,
                    onDeleteDonation = onDeleteDonation,
                    onAddExpense = onAddExpense,
                    onDeleteExpense = onDeleteExpense
                )

                "rbac_settings" -> AdminRbacAndSettingsPane(
                    currentUser = currentUser,
                    allUsers = allUsers,
                    orgConfig = orgConfig,
                    onUpdateUserRole = onUpdateUserRole,
                    onCreateOrgUser = onCreateOrgUser,
                    onSaveOrgConfig = onSaveOrgConfig
                )
            }
        }
    }

    if (showQuickCreateOrgUser) {
        CreateOrgUserDialog(
            orgConfig = orgConfig,
            isSuperAdmin = currentUser.isSuperAdmin,
            onDismiss = { showQuickCreateOrgUser = false },
            onSubmit = onCreateOrgUser
        )
    }
    if (showQuickMember) {
        MemberFormDialog(null, orgConfig.positions.ifEmpty { com.example.core.AppConstants.DEFAULT_POSITIONS }, orgConfig, { showQuickMember = false }) { id, n, p, ph, em, bg, pos, jd, ad, st ->
            onSaveMember(id, n, p, ph, em, bg, pos, jd, ad, st)
            showQuickMember = false
        }
    }
    if (showQuickVolunteer) {
        VolunteerFormDialog(null, orgConfig, { showQuickVolunteer = false }) { id, n, p, ph, sk, av, bg, jd, ad, st ->
            onSaveVolunteer(id, n, p, ph, sk, av, bg, jd, ad, st)
            showQuickVolunteer = false
        }
    }
    if (showQuickActivity) {
        ActivityFormDialog(null, orgConfig, { showQuickActivity = false }) { id, t, d, c, im, gal, dt, loc, pa, be, bu, st ->
            onSaveActivity(id, t, d, c, im, gal, dt, loc, pa, be, bu, st)
            showQuickActivity = false
        }
    }
    if (showQuickBloodRequest) {
        BloodRequestFormDialog(currentUser.phone, { showQuickBloodRequest = false }) { pat, bg, hosp, loc, dt, un, cnt, urg ->
            onSaveBloodRequest(null, pat, bg, hosp, loc, dt, un, cnt, urg)
            showQuickBloodRequest = false
        }
    }
    if (showQuickContribution) {
        ContributionFormDialog(allUsers, { showQuickContribution = false }) { uid, nm, ex, pd, mo, dt, mt ->
            onAddContribution(uid, nm, ex, pd, mo, dt, mt)
            showQuickContribution = false
        }
    }
    if (showQuickDonation) {
        DonationFormDialog({ showQuickDonation = false }) { dn, am, pu, dt, mt ->
            onAddDonation(dn, am, pu, dt, mt)
            showQuickDonation = false
        }
    }
    if (showQuickExpense) {
        ExpenseFormDialog({ showQuickExpense = false }) { ti, ca, am, dt, pt ->
            onAddExpense(ti, ca, am, dt, pt)
            showQuickExpense = false
        }
    }
    if (showQuickNotice) {
        NoticeFormDialog(null, orgConfig, { showQuickNotice = false }) { id, ti, bd, ty, ev, lc, im, pn ->
            onSaveNotice(id, ti, bd, ty, ev, lc, im, pn)
            showQuickNotice = false
        }
    }
}

@Composable
private fun AdminHelplinesPane(
    helplines: List<EmergencyHelpline>,
    onSaveHelpline: (String?, String, String, String, String, String) -> Unit,
    onDeleteHelpline: (String) -> Unit
) {
    var editing by remember { mutableStateOf<EmergencyHelpline?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedOutlinedButton(
            text = tr("নতুন জরুরি হেল্পলাইন যুক্ত করুন", "Add Emergency Helpline"),
            onClick = { editing = null; showForm = true },
            icon = Icons.Outlined.Add,
            filledTint = true,
            accentColor = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        )
        if (helplines.isEmpty()) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.SupportAgent,
                        title = tr("কোনো জরুরি হেল্পলাইন নেই", "No Emergency Helplines"),
                        subtitle = tr("রক্ত ব্যাংক, অ্যাম্বুলেন্স, হাসপাতাল বা সংগঠনের জরুরি নম্বর যুক্ত করুন।", "Add blood banks, ambulances, hospitals, or organization numbers.")
                    )
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(helplines, key = { it.id }) { h ->
                    EmbossedCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${h.phone} • ${h.area.ifBlank { "কুমিল্লা" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text(tr("সময়: ${h.availableHours}", "Hours: ${h.availableHours}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(label = helplineCategoryLabel(h.category), color = MaterialTheme.colorScheme.tertiary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { editing = h; showForm = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = tr("সম্পাদনা", "Edit"), tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDeleteHelpline(h.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = tr("মুছুন", "Delete"), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        HelplineFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { id, title, cat, phone, area, hrs ->
                onSaveHelpline(id, title, cat, phone, area, hrs)
                showForm = false
            }
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    EmbossedCard(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}
