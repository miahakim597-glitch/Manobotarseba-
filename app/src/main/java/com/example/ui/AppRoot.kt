package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.AppNotificationHelper
import com.example.core.NotificationRetention
import com.example.core.UiState
import com.example.core.tr
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.OrgTopHeader
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HelpPostsScreen
import com.example.ui.screens.HelplinesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JoinApplicationDialog
import com.example.ui.screens.MenuDashboardScreen
import com.example.ui.screens.MessagingHubScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrgMemberHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ServicesAndBloodScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MainUserViewModel
import com.google.firebase.FirebaseApp

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SERVICES = "services"
    const val ROUTE_ACTIVITIES = "activities"
    const val ROUTE_NOTICES = "notices"
    const val ROUTE_MENU = "menu"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_HELP_POSTS = "help_posts"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_MESSAGES = "messages"
    const val ROUTE_HELPLINES = "helplines"
    const val ROUTE_ORG_PORTAL = "org_portal"
    const val ROUTE_ADMIN = "admin"
    const val ROUTE_AUTH_LOGIN = "auth_login"
    const val ROUTE_AUTH_REGISTER = "auth_register"
}

private data class BottomNavTab(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    BottomNavTab(AppRoutes.ROUTE_HOME, "হোম", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(AppRoutes.ROUTE_SERVICES, "সেবা", "Services", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
    BottomNavTab(AppRoutes.ROUTE_ACTIVITIES, "কার্যক্রম", "Activities", Icons.Filled.VolunteerActivism, Icons.Outlined.VolunteerActivism),
    BottomNavTab(AppRoutes.ROUTE_NOTICES, "নোটিশ", "Notices", Icons.Filled.Campaign, Icons.Outlined.Campaign),
    BottomNavTab(AppRoutes.ROUTE_MENU, "মেনু", "Menu", Icons.Filled.Menu, Icons.Outlined.Menu)
)

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            runCatching { FirebaseApp.initializeApp(context) }.getOrNull() != null
        } else {
            true
        }
    }
    if (!firebaseReady) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BengaliEmptyState(
                icon = Icons.Outlined.Block,
                title = tr(
                    "সার্ভার কনফিগারেশন পাওয়া যায়নি",
                    "Firebase Configuration Missing"
                ),
                subtitle = tr(
                    "এই অ্যাপ বিল্ডে google-services.json সংযুক্ত নেই। অনুগ্রহ করে সঠিকভাবে কনফিগার করা APK ইনস্টল করুন।",
                    "google-services.json is missing from this build. Please install a properly configured APK."
                )
            )
        }
        return
    }

    var splashDone by remember { mutableStateOf(false) }
    val authViewModel: AuthViewModel = viewModel()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()

    if (!splashDone) {
        SplashScreen(onSplashComplete = { splashDone = true })
        return
    }

    MainAppShell(
        currentUserId = currentUser?.uid,
        authViewModel = authViewModel,
        onSignOut = authViewModel::signOut
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppShell(
    currentUserId: String?,
    authViewModel: AuthViewModel,
    onSignOut: () -> Unit
) {
    val vmKey = currentUserId ?: "guest"
    val userVm: MainUserViewModel = viewModel(
        key = "user_$vmKey",
        factory = viewModelFactory {
            initializer { MainUserViewModel(currentUserId = currentUserId) }
        }
    )

    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val userProfileState by userVm.userProfile.collectAsStateWithLifecycle()
    val orgConfig by userVm.orgConfig.collectAsStateWithLifecycle()
    val servicesState by userVm.services.collectAsStateWithLifecycle()
    val myServiceRequestsState by userVm.myServiceRequests.collectAsStateWithLifecycle()
    val bloodDonorsState by userVm.bloodDonors.collectAsStateWithLifecycle()
    val bloodRequestsState by userVm.bloodRequests.collectAsStateWithLifecycle()
    val activitiesState by userVm.activities.collectAsStateWithLifecycle()
    val noticesState by userVm.notices.collectAsStateWithLifecycle()
    val helplinesState by userVm.helplines.collectAsStateWithLifecycle()
    val helpPostsState by userVm.helpPosts.collectAsStateWithLifecycle()
    val memberDirectoryState by userVm.memberDirectory.collectAsStateWithLifecycle()
    val myContributionsState by userVm.myContributions.collectAsStateWithLifecycle()
    val myJoinApplicationsState by userVm.myJoinApplications.collectAsStateWithLifecycle()
    val myMemberRecordsState by userVm.myMemberRecords.collectAsStateWithLifecycle()
    val myVolunteerRecords by userVm.myVolunteerRecords.collectAsStateWithLifecycle()
    val conversationsState by userVm.conversations.collectAsStateWithLifecycle()
    val activeConversationId by userVm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by userVm.activeMessages.collectAsStateWithLifecycle()
    var showHomeJoinDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsEnabled by remember { mutableStateOf(AppNotificationHelper.isEnabledInApp(context)) }
    var hasSystemPermission by remember { mutableStateOf(AppNotificationHelper.hasSystemPermission(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val updated = granted || AppNotificationHelper.hasSystemPermission(context)
        hasSystemPermission = updated
        if (updated) {
            notificationsEnabled = true
            AppNotificationHelper.setEnabledInApp(context, true)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSystemPermission = AppNotificationHelper.hasSystemPermission(context)
                AppNotificationHelper.syncDayAndClearTrayIfMidnightPassed(context)
                userVm.refreshTimeAndAutoCleanup()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        AppNotificationHelper.ensureChannel(context)
        AppNotificationHelper.syncDayAndClearTrayIfMidnightPassed(context)
        userVm.refreshTimeAndAutoCleanup()
    }

    val notifications by userVm.notifications.collectAsStateWithLifecycle()
    val retentionTick by userVm.retentionTick.collectAsStateWithLifecycle()
    val actionStatus by userVm.actionStatus.collectAsStateWithLifecycle()

    var initialSyncDone by remember(vmKey) { mutableStateOf(false) }
    LaunchedEffect(vmKey) {
        kotlinx.coroutines.delay(1500L)
        initialSyncDone = true
    }
    LaunchedEffect(notifications, notificationsEnabled, hasSystemPermission, initialSyncDone, retentionTick) {
        AppNotificationHelper.syncDayAndClearTrayIfMidnightPassed(context)
        if (!initialSyncDone) {
            if (notifications.isNotEmpty()) {
                AppNotificationHelper.markDelivered(context, notifications.map { it.id })
            }
            return@LaunchedEffect
        }
        if (notificationsEnabled && hasSystemPermission) {
            notifications
                .filter {
                    NotificationRetention.isWithin24Hours(it, retentionTick) &&
                        !it.read &&
                        !AppNotificationHelper.isAlreadyDelivered(context, it.id)
                }
                .take(3)
                .forEach { notif ->
                    AppNotificationHelper.showSystemNotification(
                        context = context,
                        notificationId = notif.id,
                        title = notif.title,
                        body = notif.body
                    )
                }
        }
    }

    fun openSystemNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun toggleNotifications(enable: Boolean) {
        if (enable) {
            notificationsEnabled = true
            AppNotificationHelper.setEnabledInApp(context, true)
            if (!AppNotificationHelper.hasSystemPermission(context)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openSystemNotificationSettings()
                }
            } else {
                hasSystemPermission = true
            }
        } else {
            notificationsEnabled = false
            AppNotificationHelper.setEnabledInApp(context, false)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionStatus) {
        val msg = actionStatus ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        userVm.clearActionStatus()
    }

    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val outline = MaterialTheme.colorScheme.outline
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val errorCol = MaterialTheme.colorScheme.error

    val isLoggedIn = currentUserId != null
    val profile = (userProfileState as? UiState.Success)?.data
    val myJoinApps = (myJoinApplicationsState as? UiState.Success)?.data.orEmpty()
    val myMemberRecord = (myMemberRecordsState as? UiState.Success)?.data?.firstOrNull()
    val myVolunteerRecord = myVolunteerRecords.firstOrNull()
    val isOrgUser = profile?.isOrganizationUser(myJoinApps, myMemberRecord != null, myVolunteerRecord != null) == true

    if (isLoggedIn && profile != null && profile.status == "inactive") {
        Column(
            modifier = Modifier.fillMaxSize().background(bg).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BengaliEmptyState(
                icon = Icons.Outlined.Block,
                title = tr("আপনার অ্যাকাউন্টটি সাময়িকভাবে নিষ্ক্রিয় করা হয়েছে", "Your account has been temporarily deactivated"),
                subtitle = tr("সংগঠন অ্যাডমিনের সাথে যোগাযোগ করুন অথবা লগআউট করে অন্য অ্যাকাউন্টে প্রবেশ করুন।", "Contact an organization admin or sign out to switch accounts.")
            )
            Spacer(modifier = Modifier.height(16.dp))
            AnimatedOutlinedButton(
                text = tr("লগআউট করুন", "Sign Out"),
                onClick = onSignOut,
                icon = Icons.AutoMirrored.Outlined.Logout,
                accentColor = errorCol
            )
        }
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.ROUTE_HOME
    var servicesInitialSubTab by remember { mutableIntStateOf(0) }

    // Automatically close Login/Register screen and return to Home/previous screen once signed in
    LaunchedEffect(currentUserId, currentRoute) {
        if (currentUserId != null &&
            (currentRoute == AppRoutes.ROUTE_AUTH_LOGIN || currentRoute == AppRoutes.ROUTE_AUTH_REGISTER)
        ) {
            navController.popBackStack()
        }
    }

    val unreadCount = notifications.count { NotificationRetention.isWithin24Hours(it, retentionTick) && !it.read }
    val showMainChrome = currentRoute in MAIN_TABS.map { it.route }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAuth(registerMode: Boolean) {
        authViewModel.clearMessages()
        val route = if (registerMode) AppRoutes.ROUTE_AUTH_REGISTER else AppRoutes.ROUTE_AUTH_LOGIN
        navController.navigate(route) { launchSingleTop = true }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(bg)) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                if (showMainChrome) {
                    OrgTopHeader(
                        isLoggedIn = isLoggedIn,
                        userPhotoUrl = profile?.photoURL.orEmpty(),
                        unreadNotifications = unreadCount,
                        onNotificationsClick = {
                            navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS)
                        },
                        onMessagesClick = {
                            if (isLoggedIn) navController.navigate(AppRoutes.ROUTE_MESSAGES)
                            else openAuth(false)
                        },
                        onProfileClick = { navController.navigate(AppRoutes.ROUTE_PROFILE) { launchSingleTop = true } },
                        onLoginClick = { openAuth(false) }
                    )
                }
            },
            bottomBar = {
                if (showMainChrome && !isWide) {
                    Surface(
                        color = surface,
                        border = BorderStroke(0.8.dp, outline),
                        shadowElevation = 6.dp
                    ) {
                        NavigationBar(
                            containerColor = surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MAIN_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val tabLabel = tr(tab.labelBn, tab.labelEn)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.route == AppRoutes.ROUTE_SERVICES) servicesInitialSubTab = 0
                                        navigateToTab(tab.route)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = { Text(tabLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = primary,
                                        selectedTextColor = primary,
                                        indicatorColor = primaryContainer,
                                        unselectedIconColor = onSurfaceVariant,
                                        unselectedTextColor = onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainChrome && isWide) {
                    NavigationRail(
                        containerColor = surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = tr(tab.labelBn, tab.labelEn)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == AppRoutes.ROUTE_SERVICES) servicesInitialSubTab = 0
                                    navigateToTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = primary,
                                    selectedTextColor = primary,
                                    indicatorColor = primaryContainer,
                                    unselectedIconColor = onSurfaceVariant,
                                    unselectedTextColor = onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.ROUTE_HOME
                        ) {
                            composable(AppRoutes.ROUTE_HOME) {
                                HomeScreen(
                                    isLoggedIn = isLoggedIn,
                                    userProfile = profile,
                                    bloodRequestsState = bloodRequestsState,
                                    activitiesState = activitiesState,
                                    noticesState = noticesState,
                                    onOpenLogin = { openAuth(false) },
                                    onOpenServices = {
                                        servicesInitialSubTab = 0
                                        navigateToTab(AppRoutes.ROUTE_SERVICES)
                                    },
                                    onOpenBloodDonation = {
                                        servicesInitialSubTab = 1
                                        navigateToTab(AppRoutes.ROUTE_SERVICES)
                                    },
                                    onOpenActivities = { navigateToTab(AppRoutes.ROUTE_ACTIVITIES) },
                                    onOpenNotices = { navigateToTab(AppRoutes.ROUTE_NOTICES) },
                                    onOpenMessages = {
                                        if (isLoggedIn) navController.navigate(AppRoutes.ROUTE_MESSAGES)
                                        else openAuth(false)
                                    },
                                    onOpenProfile = { navController.navigate(AppRoutes.ROUTE_PROFILE) { launchSingleTop = true } },
                                    onOpenHelplines = { navController.navigate(AppRoutes.ROUTE_HELPLINES) },
                                    onOpenJoinApply = {
                                        if (isLoggedIn) showHomeJoinDialog = true
                                        else openAuth(true)
                                    },
                                    onOpenAdminPanel = {
                                        if (profile?.isAdminOrAbove == true) {
                                            navController.navigate(AppRoutes.ROUTE_ADMIN)
                                        }
                                    },
                                    myJoinApplications = myJoinApps,
                                    orgConfig = orgConfig,
                                    isOrgUser = isOrgUser,
                                    myMemberRecord = myMemberRecord,
                                    myVolunteerRecord = myVolunteerRecord,
                                    onOpenOrgPortal = {
                                        if (isLoggedIn && isOrgUser) {
                                            navController.navigate(AppRoutes.ROUTE_ORG_PORTAL)
                                        } else if (isLoggedIn) {
                                            showHomeJoinDialog = true
                                        } else {
                                            openAuth(false)
                                        }
                                    },
                                    onOpenHelpPosts = {
                                        navController.navigate(AppRoutes.ROUTE_HELP_POSTS) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(AppRoutes.ROUTE_SERVICES) {
                                ServicesAndBloodScreen(
                                    initialSubTab = servicesInitialSubTab,
                                    isLoggedIn = isLoggedIn,
                                    isOrgUser = isOrgUser,
                                    userProfile = profile,
                                    orgConfig = orgConfig,
                                    servicesState = servicesState,
                                    myRequestsState = myServiceRequestsState,
                                    bloodDonorsState = bloodDonorsState,
                                    bloodRequestsState = bloodRequestsState,
                                    onRequireAuth = { reg -> openAuth(reg) },
                                    onOpenHelplines = { navController.navigate(AppRoutes.ROUTE_HELPLINES) },
                                    onSubmitServiceRequest = userVm::submitServiceRequest,
                                    onDeleteServiceRequest = userVm::deleteMyServiceRequest,
                                    onSaveBloodDonor = userVm::saveBloodDonor,
                                    onSaveBloodRequest = { id, pat, bg, hosp, loc, dt, un, cnt, urg, onSuccess ->
                                        userVm.saveBloodRequest(id, pat, bg, hosp, loc, dt, un, cnt, urg, onSuccess = onSuccess)
                                    },
                                    onUpdateBloodRequestStatus = userVm::updateBloodRequestStatus,
                                    onDeleteBloodRequest = userVm::deleteBloodRequest,
                                    onSendTargetedBloodAlert = { bg, pat, hosp, loc, un, cnt, refId, onDone ->
                                        userVm.sendTargetedBloodAlert(bg, pat, hosp, loc, un, cnt, refId, onDone)
                                    }
                                )
                            }

                            composable(AppRoutes.ROUTE_ACTIVITIES) {
                                ActivitiesScreen(
                                    activitiesState = activitiesState,
                                    canManageActivities = profile?.hasPermission("manage_activities") == true,
                                    orgConfig = orgConfig,
                                    onSaveActivity = { id, title, desc, cat, img, gal, dt, loc, part, ben, bud, st, onSuccess ->
                                        userVm.saveActivity(id, title, desc, cat, img, gal, dt, loc, part, ben, bud, st, onSuccess)
                                    }
                                )
                            }

                            composable(AppRoutes.ROUTE_NOTICES) {
                                NoticesScreen(noticesState = noticesState)
                            }

                            composable(AppRoutes.ROUTE_HELPLINES) {
                                HelplinesScreen(
                                    helplinesState = helplinesState,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.ROUTE_MENU) {
                                val openPostsCount = (helpPostsState as? UiState.Success)?.data?.count { it.status == "open" } ?: 0
                                MenuDashboardScreen(
                                    isLoggedIn = isLoggedIn,
                                    userProfile = profile,
                                    orgConfig = orgConfig,
                                    isOrgUser = isOrgUser,
                                    myJoinApplications = myJoinApps,
                                    myMemberRecord = myMemberRecord,
                                    myVolunteerRecord = myVolunteerRecord,
                                    openHelpPostsCount = openPostsCount,
                                    unreadNotificationsCount = unreadCount,
                                    notificationsEnabled = notificationsEnabled,
                                    hasSystemPermission = hasSystemPermission,
                                    hasEmailPasswordProvider = authViewModel.hasEmailPasswordProvider(),
                                    onToggleNotifications = ::toggleNotifications,
                                    onChangePassword = authViewModel::changePassword,
                                    onSendPasswordReset = authViewModel::sendPasswordReset,
                                    onOpenLogin = { openAuth(false) },
                                    onOpenRegister = { openAuth(true) },
                                    onOpenProfile = {
                                        navController.navigate(AppRoutes.ROUTE_PROFILE) { launchSingleTop = true }
                                    },
                                    onOpenHelpPosts = {
                                        navController.navigate(AppRoutes.ROUTE_HELP_POSTS) { launchSingleTop = true }
                                    },
                                    onOpenBloodDonation = {
                                        servicesInitialSubTab = 1
                                        navigateToTab(AppRoutes.ROUTE_SERVICES)
                                    },
                                    onOpenServices = {
                                        servicesInitialSubTab = 0
                                        navigateToTab(AppRoutes.ROUTE_SERVICES)
                                    },
                                    onOpenHelplines = {
                                        navController.navigate(AppRoutes.ROUTE_HELPLINES) { launchSingleTop = true }
                                    },
                                    onOpenActivities = { navigateToTab(AppRoutes.ROUTE_ACTIVITIES) },
                                    onOpenNotices = { navigateToTab(AppRoutes.ROUTE_NOTICES) },
                                    onOpenMessages = {
                                        if (isLoggedIn) navController.navigate(AppRoutes.ROUTE_MESSAGES) { launchSingleTop = true }
                                        else openAuth(false)
                                    },
                                    onOpenNotifications = {
                                        navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS) { launchSingleTop = true }
                                    },
                                    onOpenOrgPortal = {
                                        if (isLoggedIn && isOrgUser) {
                                            navController.navigate(AppRoutes.ROUTE_ORG_PORTAL) { launchSingleTop = true }
                                        } else if (isLoggedIn) {
                                            showHomeJoinDialog = true
                                        } else {
                                            openAuth(false)
                                        }
                                    },
                                    onOpenJoinApply = {
                                        if (isLoggedIn) showHomeJoinDialog = true
                                        else openAuth(true)
                                    },
                                    onOpenAdminPanel = {
                                        if (profile?.isAdminOrAbove == true) {
                                            navController.navigate(AppRoutes.ROUTE_ADMIN) { launchSingleTop = true }
                                        }
                                    },
                                    onSignOut = {
                                        onSignOut()
                                        navigateToTab(AppRoutes.ROUTE_HOME)
                                    }
                                )
                            }

                            composable(AppRoutes.ROUTE_HELP_POSTS) {
                                HelpPostsScreen(
                                    isLoggedIn = isLoggedIn,
                                    userProfile = profile,
                                    orgConfig = orgConfig,
                                    helpPostsState = helpPostsState,
                                    onRequireAuth = { reg -> openAuth(reg) },
                                    onSaveHelpPost = userVm::submitHelpPost,
                                    onUpdateHelpPostStatus = userVm::updateHelpPostStatus,
                                    onDeleteHelpPost = userVm::deleteHelpPost,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.ROUTE_PROFILE) {
                                Scaffold(
                                    containerColor = bg,
                                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                    topBar = {
                                        TopAppBar(
                                            colors = TopAppBarDefaults.topAppBarColors(containerColor = surface),
                                            title = {
                                                Text(
                                                    text = tr("আমার প্রোফাইল", "My Profile"),
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                            },
                                            navigationIcon = {
                                                IconButton(
                                                    onClick = { navController.popBackStack() },
                                                    modifier = Modifier.testTag("profile_back_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = tr("পেছনে যান", "Go back")
                                                    )
                                                }
                                            },
                                            actions = {
                                                IconButton(
                                                    onClick = { navigateToTab(AppRoutes.ROUTE_MENU) },
                                                    modifier = Modifier.testTag("profile_topbar_menu_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Menu,
                                                        contentDescription = tr("মেনু ও সেটিংস", "Menu & Settings")
                                                    )
                                                }
                                            }
                                        )
                                    }
                                ) { profilePadding ->
                                    Box(modifier = Modifier.fillMaxSize().padding(profilePadding)) {
                                        ProfileScreen(
                                            isLoggedIn = isLoggedIn,
                                            userProfileState = userProfileState,
                                            orgConfig = orgConfig,
                                            myContributionsState = myContributionsState,
                                            myJoinApplicationsState = myJoinApplicationsState,
                                            notificationsEnabled = notificationsEnabled,
                                            hasSystemPermission = hasSystemPermission,
                                            onToggleNotifications = ::toggleNotifications,
                                            onOpenLogin = { openAuth(false) },
                                            onOpenRegister = { openAuth(true) },
                                            onUpdateProfile = { name, phone, photo, bg, addr, dob, onErr, onDone ->
                                                userVm.updateOwnProfile(name, phone, photo, bg, addr, dob, onError = onErr, onSuccess = onDone)
                                            },
                                            onSubmitJoinApplication = userVm::submitJoinApplication,
                                            onDeleteJoinApplication = userVm::deleteMyJoinApplication,
                                            onOpenAdminPanel = {
                                                if (profile?.isAdminOrAbove == true) {
                                                    navController.navigate(AppRoutes.ROUTE_ADMIN)
                                                }
                                            },
                                            hasEmailPasswordProvider = authViewModel.hasEmailPasswordProvider(),
                                            onChangePassword = authViewModel::changePassword,
                                            onSendPasswordReset = authViewModel::sendPasswordReset,
                                            onRetryProfile = userVm::retryProfileSync,
                                            myMemberRecord = myMemberRecord,
                                            myVolunteerRecord = myVolunteerRecord,
                                            onOpenOrgPortal = {
                                                if (isLoggedIn && isOrgUser) {
                                                    navController.navigate(AppRoutes.ROUTE_ORG_PORTAL)
                                                }
                                            },
                                            onOpenMenu = {
                                                navigateToTab(AppRoutes.ROUTE_MENU)
                                            },
                                            onSignOut = {
                                                onSignOut()
                                                navigateToTab(AppRoutes.ROUTE_HOME)
                                            }
                                        )
                                    }
                                }
                            }

                            composable(AppRoutes.ROUTE_ORG_PORTAL) {
                                if (profile != null && isOrgUser) {
                                    OrgMemberHubScreen(
                                        profile = profile,
                                        orgConfig = orgConfig,
                                        memberDirectoryState = memberDirectoryState,
                                        myContributionsState = myContributionsState,
                                        myJoinApplications = myJoinApps,
                                        myMemberRecord = myMemberRecord,
                                        myVolunteerRecord = myVolunteerRecord,
                                        onStartChatWith = { entry ->
                                            userVm.startChatWith(entry) {
                                                navController.navigate(AppRoutes.ROUTE_MESSAGES)
                                            }
                                        },
                                        onOpenServices = {
                                            servicesInitialSubTab = 0
                                            navigateToTab(AppRoutes.ROUTE_SERVICES)
                                        },
                                        onOpenBloodDonation = {
                                            servicesInitialSubTab = 1
                                            navigateToTab(AppRoutes.ROUTE_SERVICES)
                                        },
                                        onOpenActivities = { navigateToTab(AppRoutes.ROUTE_ACTIVITIES) },
                                        onOpenNotices = { navigateToTab(AppRoutes.ROUTE_NOTICES) },
                                        onOpenAdminPanel = {
                                            if (profile.isAdminOrAbove) {
                                                navController.navigate(AppRoutes.ROUTE_ADMIN)
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }

                            composable(AppRoutes.ROUTE_AUTH_LOGIN) {
                                AuthScreen(
                                    uiState = authUiState,
                                    initialRegisterMode = false,
                                    orgConfig = orgConfig,
                                    onSignIn = authViewModel::signIn,
                                    onRegister = authViewModel::register,
                                    onPasswordReset = authViewModel::sendPasswordReset,
                                    onClearMessages = authViewModel::clearMessages,
                                    onBackToHome = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.ROUTE_AUTH_REGISTER) {
                                AuthScreen(
                                    uiState = authUiState,
                                    initialRegisterMode = true,
                                    orgConfig = orgConfig,
                                    onSignIn = authViewModel::signIn,
                                    onRegister = authViewModel::register,
                                    onPasswordReset = authViewModel::sendPasswordReset,
                                    onClearMessages = authViewModel::clearMessages,
                                    onBackToHome = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.ROUTE_NOTIFICATIONS) {
                                NotificationsScreen(
                                    notifications = notifications,
                                    notificationsEnabled = notificationsEnabled,
                                    hasSystemPermission = hasSystemPermission,
                                    retentionTickMillis = retentionTick,
                                    onToggleNotifications = ::toggleNotifications,
                                    onOpenSystemSettings = ::openSystemNotificationSettings,
                                    onMarkRead = userVm::markNotificationRead,
                                    canDelete = { true },
                                    onDeleteNotification = userVm::deleteNotification,
                                    onClearAllHistory = userVm::clearAllNotificationHistory,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.ROUTE_MESSAGES) {
                                if (currentUserId != null) {
                                    MessagingHubScreen(
                                        selfUid = currentUserId,
                                        orgConfig = orgConfig,
                                        conversationsState = conversationsState,
                                        memberDirectoryState = memberDirectoryState,
                                        activeConversationId = activeConversationId,
                                        activeMessagesState = activeMessagesState,
                                        onSelectConversation = userVm::selectConversation,
                                        onStartChatWith = { entry -> userVm.startChatWith(entry) {} },
                                        onSendMessage = userVm::sendChatMessage,
                                        onMarkSeen = userVm::markMessagesSeen,
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }

                            composable(AppRoutes.ROUTE_ADMIN) {
                                if (profile != null && profile.isAdminOrAbove) {
                                    AdminRouteHost(
                                        currentUser = profile,
                                        userVm = userVm,
                                        snackbarHostState = snackbarHostState,
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHomeJoinDialog && profile != null) {
        JoinApplicationDialog(
            defaultName = profile.name,
            defaultPhone = profile.phone,
            defaultEmail = profile.email,
            defaultBloodGroup = profile.bloodGroup,
            defaultAddress = profile.address,
            onDismiss = { showHomeJoinDialog = false },
            onSubmit = { nm, ph, em, bg, addr, type, sk, av, reason ->
                userVm.submitJoinApplication(nm, ph, em, bg, addr, type, sk, av, reason) {
                    showHomeJoinDialog = false
                }
            }
        )
    }
}

@Composable
private fun AdminRouteHost(
    currentUser: UserProfile,
    userVm: MainUserViewModel,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit
) {
    val adminVm: AdminViewModel = viewModel(
        key = "admin_${currentUser.uid}",
        factory = viewModelFactory {
            initializer { AdminViewModel(currentUserId = currentUser.uid) }
        }
    )

    val adminSnackbarHostState = remember { SnackbarHostState() }
    val feedback by adminVm.feedback.collectAsStateWithLifecycle()
    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        adminSnackbarHostState.showSnackbar(msg)
        adminVm.clearFeedback()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, adminVm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                adminVm.refreshNotificationsAutoPurge()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val orgConfig by userVm.orgConfig.collectAsStateWithLifecycle()
    val allUsers by adminVm.allUsers.collectAsStateWithLifecycle()
    val members by adminVm.members.collectAsStateWithLifecycle()
    val volunteers by adminVm.volunteers.collectAsStateWithLifecycle()
    val volunteerLogs by adminVm.volunteerLogs.collectAsStateWithLifecycle()
    val joinApplications by adminVm.joinApplications.collectAsStateWithLifecycle()
    val beneficiaries by adminVm.beneficiaries.collectAsStateWithLifecycle()
    val helplinesState by userVm.helplines.collectAsStateWithLifecycle()
    val servicesState by userVm.services.collectAsStateWithLifecycle()
    val serviceRequests by adminVm.allServiceRequests.collectAsStateWithLifecycle()
    val activitiesState by userVm.activities.collectAsStateWithLifecycle()
    val bloodRequestsState by userVm.bloodRequests.collectAsStateWithLifecycle()
    val noticesState by userVm.notices.collectAsStateWithLifecycle()
    val contributions by adminVm.allContributions.collectAsStateWithLifecycle()
    val donations by adminVm.donations.collectAsStateWithLifecycle()
    val expenses by adminVm.expenses.collectAsStateWithLifecycle()
    val allNotifications by adminVm.allNotifications.collectAsStateWithLifecycle()
    val financialSummary by adminVm.financialSummary.collectAsStateWithLifecycle()

    LaunchedEffect(allNotifications) {
        adminVm.autoPurgeIfExpired(allNotifications)
    }

    AdminDashboardScreen(
        currentUser = currentUser,
        orgConfig = orgConfig,
        allUsers = allUsers,
        members = members,
        volunteers = volunteers,
        volunteerLogs = volunteerLogs,
        joinApplications = joinApplications,
        beneficiaries = beneficiaries,
        helplinesState = helplinesState,
        servicesState = servicesState,
        serviceRequests = serviceRequests,
        activitiesState = activitiesState,
        bloodRequestsState = bloodRequestsState,
        noticesState = noticesState,
        contributions = contributions,
        donations = donations,
        expenses = expenses,
        financialSummary = financialSummary,
        onSaveMember = { id, n, p, ph, em, bg, pos, jd, ad, st ->
            adminVm.saveMember(id, n, p, ph, em, bg, pos, jd, ad, st)
        },
        onDeleteMember = adminVm::deleteMember,
        onSaveVolunteer = { id, n, p, ph, sk, av, bg, jd, ad, st ->
            adminVm.saveVolunteer(id, n, p, ph, sk, av, bg, jd, ad, st)
        },
        onDeleteVolunteer = adminVm::deleteVolunteer,
        onLogVolunteerAttendance = { v, actTitle, dt, hrs, rem ->
            adminVm.logVolunteerAttendance(v, actTitle, dt, hrs, rem)
        },
        onProcessJoinApplication = { app, approve, approvedType, assignedPosition ->
            adminVm.processJoinApplication(app, approve, approvedType, assignedPosition)
        },
        onSaveBeneficiary = { id, nm, ph, nid, ar, fam, aid, dt, nt ->
            adminVm.saveBeneficiary(id, nm, ph, nid, ar, fam, aid, dt, nt)
        },
        onRecordRepeatAid = { b, aid, dt -> adminVm.recordRepeatBeneficiaryAid(b, aid, dt) },
        onDeleteBeneficiary = adminVm::deleteBeneficiary,
        onSaveHelpline = { id, title, cat, phone, area, hrs ->
            adminVm.saveHelpline(id, title, cat, phone, area, hrs)
        },
        onDeleteHelpline = adminVm::deleteHelpline,
        onSaveServiceCategory = { id, ti, en, de, ic, ac, or ->
            adminVm.saveServiceCategory(id, ti, en, de, ic, ac, or)
        },
        onAddStandardTwelveServices = adminVm::addStandardTwelveServices,
        onDeleteServiceCategory = adminVm::deleteServiceCategory,
        onUpdateServiceRequestStatus = adminVm::updateServiceRequestStatus,
        onSaveActivity = { id, ti, de, ca, im, gal, dt, lc, pa, be, bu, st ->
            adminVm.saveActivity(id, ti, de, ca, im, gal, dt, lc, pa, be, bu, st)
        },
        onDeleteActivity = adminVm::deleteActivity,
        onSaveBloodRequest = { id, pat, bg, hosp, loc, dt, un, cnt, urg ->
            userVm.saveBloodRequest(id, pat, bg, hosp, loc, dt, un, cnt, urg, onSuccess = {})
        },
        onAddContribution = { uid, nm, ex, pd, mo, dt, mt ->
            adminVm.addContribution(uid, nm, ex, pd, mo, dt, mt)
        },
        onDeleteContribution = adminVm::deleteContribution,
        onSendContributionReminder = adminVm::sendContributionReminder,
        onAddDonation = { dn, am, pu, dt, mt ->
            adminVm.addDonation(dn, am, pu, dt, mt)
        },
        onDeleteDonation = adminVm::deleteDonation,
        onAddExpense = { ti, ca, am, dt, pt ->
            adminVm.addExpense(ti, ca, am, dt, pt)
        },
        onDeleteExpense = adminVm::deleteExpense,
        onSaveNotice = { id, ti, bd, ty, ev, lc, im, pn ->
            adminVm.saveNotice(id, ti, bd, ty, ev, lc, im, pn, currentUser.name)
        },
        onDeleteNotice = adminVm::deleteNotice,
        allNotifications = allNotifications,
        onDeleteNotification = adminVm::deleteNotification,
        onPurgeExpiredNotifications = adminVm::purgeExpiredNotifications,
        onClearAllNotifications = adminVm::clearAllNotifications,
        onSendNotification = adminVm::sendNotification,
        onAutoCheckExpiredNotifications = { adminVm.autoPurgeIfExpired(allNotifications) },
        snackbarHostState = adminSnackbarHostState,
        onUpdateUserRole = { uid, role, perms, st, pos ->
            adminVm.updateUserRoleAndPermissions(uid, role, perms, st, pos)
        },
        onCreateOrgUser = adminVm::createOrganizationUser,
        onSaveOrgConfig = { cfg -> adminVm.saveOrgConfig(cfg) },
        onBack = onBack
    )
}
