package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.NotificationHelper
import com.example.core.configureAppCheck
import com.example.core.performSignOut
import com.example.data.LifeSaverRepository
import com.example.data.UiState
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactUsScreen
import com.example.ui.screens.DonationHistoryScreen
import com.example.ui.screens.DonorDashboardScreen
import com.example.ui.screens.DonorProfileScreen
import com.example.ui.screens.EmergencyRequestScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NearbyMapScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.SearchDonorsScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.WelcomeSplashScreen
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.LifeSaverTheme
import com.example.viewmodel.AiViewModel
import com.example.viewmodel.LifeSaverViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose/ViewModels/Firebase.
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)
        enableEdgeToEdge()

        setContent {
            LifeSaverTheme {
                LifeSaverRoot()
            }
        }
    }
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    NavTab(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab(AppRoutes.SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    NavTab(AppRoutes.MAP, "Map", Icons.Filled.Map, Icons.Outlined.Map),
    NavTab(AppRoutes.NOTIFICATIONS, "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    NavTab(AppRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
private fun LifeSaverRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showWelcome by remember { mutableStateOf(currentUser == null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        currentUser == null && showWelcome -> {
            WelcomeSplashScreen(onContinue = { showWelcome = false })
        }
        currentUser == null -> {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                AuthenticatedAppShell(currentUserId = uid)
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainVm: LifeSaverViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            initializer { LifeSaverViewModel(LifeSaverRepository(context)) }
        }
    )
    val aiVm: AiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { AiViewModel() }
        }
    )

    val profileState by mainVm.userProfileState.collectAsStateWithLifecycle()
    val donorsState by mainVm.donorsState.collectAsStateWithLifecycle()
    val requestsState by mainVm.requestsState.collectAsStateWithLifecycle()
    val hospitalsState by mainVm.hospitalsState.collectAsStateWithLifecycle()
    val notificationsState by mainVm.notificationsState.collectAsStateWithLifecycle()
    val responsesState by mainVm.responsesState.collectAsStateWithLifecycle()
    val adminUsersState by mainVm.adminUsersState.collectAsStateWithLifecycle()
    val userLocation by mainVm.userLocation.collectAsStateWithLifecycle()
    val isSaving by mainVm.isSaving.collectAsStateWithLifecycle()

    val chatMessages by aiVm.messages.collectAsStateWithLifecycle()
    val chatState by aiVm.chatState.collectAsStateWithLifecycle()
    val assessmentState by aiVm.assessmentState.collectAsStateWithLifecycle()
    val searchInsightState by aiVm.searchInsightState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        mainVm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val userProfile = (profileState as? UiState.Success)?.data
    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    // Prompt first-time registration onboarding if no completed profile exists yet
    if (profileState is UiState.Success && (userProfile == null || !userProfile.profileCompleted)) {
        RegistrationScreen(
            existingProfile = userProfile,
            defaultName = mainVm.currentUserDisplayName,
            defaultEmail = mainVm.currentUserEmail,
            isSaving = isSaving,
            isEditMode = false,
            onBack = null,
            onSubmit = { name, mobile, blood, city, area, role, ageOk, avail, active, consent ->
                mainVm.saveProfile(name, mobile, blood, city, area, role, ageOk, avail, active, consent)
            }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME
    val showChrome = currentRoute in AppRoutes.bottomBarRoutes

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = Color.White,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.route == AppRoutes.NOTIFICATIONS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.coerceAtMost(99).toString()) } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonPrimary,
                                    selectedTextColor = CrimsonPrimary,
                                    indicatorColor = CrimsonContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showChrome && useRail) {
                    NavigationRail(containerColor = Color.White) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.HOME) {
                        HomeDashboardScreen(
                            userProfile = userProfile,
                            donorsState = donorsState,
                            requestsState = requestsState,
                            hospitalsState = hospitalsState,
                            onEmergencyRequest = { navController.navigate(AppRoutes.EMERGENCY_REQUEST) },
                            onSearchDonors = { navigateTab(AppRoutes.SEARCH) },
                            onOpenMap = { navigateTab(AppRoutes.MAP) },
                            onOpenDonorDashboard = { navController.navigate(AppRoutes.DONOR_DASHBOARD) },
                            onOpenAiAssistant = { navController.navigate(AppRoutes.AI_ASSISTANT) },
                            onOpenAdminDashboard = { navController.navigate(AppRoutes.ADMIN_DASHBOARD) },
                            onOpenHistory = { navController.navigate(AppRoutes.DONATION_HISTORY) },
                            onOpenAbout = { navController.navigate(AppRoutes.ABOUT_US) },
                            onRespondToRequest = { req, status -> mainVm.respondToRequest(req, status) }
                        )
                    }

                    composable(AppRoutes.SEARCH) {
                        SearchDonorsScreen(
                            donorsState = donorsState,
                            userLocation = userLocation,
                            aiInsightState = searchInsightState,
                            onAskAiSuggestions = { bg, q, count, areas ->
                                aiVm.fetchSearchInsight(bg, q, count, areas)
                            },
                            onSelectDonor = { donor ->
                                navController.navigate(AppRoutes.donorProfile(donor.id))
                            }
                        )
                    }

                    composable(AppRoutes.MAP) {
                        NearbyMapScreen(
                            donors = (donorsState as? UiState.Success)?.data.orEmpty(),
                            hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty(),
                            userLocation = userLocation,
                            onLocationUpdated = { lat, lng -> mainVm.updateUserLocation(lat, lng) },
                            onSelectDonor = { donor ->
                                navController.navigate(AppRoutes.donorProfile(donor.id))
                            }
                        )
                    }

                    composable(AppRoutes.NOTIFICATIONS) {
                        NotificationsScreen(
                            userProfile = userProfile,
                            notificationsState = notificationsState,
                            onMarkRead = { mainVm.markNotificationRead(it) },
                            onSavePrefs = { e, r, s, rem -> mainVm.saveNotificationPrefs(e, r, s, rem) }
                        )
                    }

                    composable(AppRoutes.PROFILE) {
                        UserProfileScreen(
                            userProfile = userProfile,
                            userEmail = mainVm.currentUserEmail,
                            isServerAdmin = mainVm.isServerAdmin,
                            onEditProfile = { navController.navigate(AppRoutes.REGISTRATION) },
                            onSwitchRole = { mainVm.switchRole(it) },
                            onToggleActive = { mainVm.setDonorActive(it) },
                            onToggleConsent = { mainVm.setContactConsent(it, userProfile?.mobile.orEmpty()) },
                            onOpenDonorDashboard = { navController.navigate(AppRoutes.DONOR_DASHBOARD) },
                            onOpenHistory = { navController.navigate(AppRoutes.DONATION_HISTORY) },
                            onOpenAdminDashboard = { navController.navigate(AppRoutes.ADMIN_DASHBOARD) },
                            onOpenAiAssistant = { navController.navigate(AppRoutes.AI_ASSISTANT) },
                            onOpenAbout = { navController.navigate(AppRoutes.ABOUT_US) },
                            onOpenContact = { navController.navigate(AppRoutes.CONTACT_US) },
                            onSeedSampleData = { mainVm.reseedSampleData() },
                            onSignOut = { performSignOut(credentialManager, scope) }
                        )
                    }

                    composable(AppRoutes.REGISTRATION) {
                        RegistrationScreen(
                            existingProfile = userProfile,
                            defaultName = mainVm.currentUserDisplayName,
                            defaultEmail = mainVm.currentUserEmail,
                            isSaving = isSaving,
                            isEditMode = true,
                            onBack = { navController.popBackStack() },
                            onSubmit = { name, mobile, blood, city, area, role, ageOk, avail, active, consent ->
                                mainVm.saveProfile(
                                    name, mobile, blood, city, area, role, ageOk, avail, active, consent,
                                    onComplete = { navController.popBackStack() }
                                )
                            }
                        )
                    }

                    composable(AppRoutes.DONOR_DASHBOARD) {
                        DonorDashboardScreen(
                            userProfile = userProfile,
                            requestsState = requestsState,
                            onBack = { navController.popBackStack() },
                            onToggleAvailability = { mainVm.setAvailability(it) },
                            onToggleContactConsent = { mainVm.setContactConsent(it, userProfile?.mobile.orEmpty()) },
                            onEditProfile = { navController.navigate(AppRoutes.REGISTRATION) },
                            onOpenHistory = { navController.navigate(AppRoutes.DONATION_HISTORY) },
                            onRespondToRequest = { req, status -> mainVm.respondToRequest(req, status) }
                        )
                    }

                    composable(AppRoutes.EMERGENCY_REQUEST) {
                        EmergencyRequestScreen(
                            defaultContact = userProfile?.mobile.orEmpty(),
                            hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty(),
                            existingRequests = (requestsState as? UiState.Success)?.data.orEmpty(),
                            assessmentState = assessmentState,
                            isSaving = isSaving,
                            onBack = { navController.popBackStack() },
                            onRunAiScreen = { label, bg, units, hosp, area, prio, notes, summary ->
                                aiVm.analyzeRequest(label, bg, units, hosp, area, prio, notes, summary)
                            },
                            onResetAiScreen = { aiVm.resetAssessment() },
                            onSubmitRequest = { label, bg, units, hosp, area, city, lat, lng, contact, prio, notes, assessment ->
                                mainVm.submitBloodRequest(
                                    label, bg, units, hosp, area, city, lat, lng, contact, prio, notes, assessment,
                                    onSubmitted = { navController.popBackStack() }
                                )
                            }
                        )
                    }

                    composable(
                        route = AppRoutes.DONOR_PROFILE,
                        arguments = listOf(navArgument("donorId") { type = NavType.StringType })
                    ) { entry ->
                        val donorId = entry.arguments?.getString("donorId").orEmpty()
                        val donor = (donorsState as? UiState.Success)?.data?.firstOrNull { it.id == donorId }
                        DonorProfileScreen(
                            donor = donor,
                            userLocation = userLocation,
                            onBack = { navController.popBackStack() },
                            onSendDirectRequest = { target, hosp ->
                                mainVm.sendDirectDonorRequest(target, target.bloodGroup, hosp)
                            }
                        )
                    }

                    composable(AppRoutes.DONATION_HISTORY) {
                        DonationHistoryScreen(
                            responsesState = responsesState,
                            onBack = { navController.popBackStack() },
                            onMarkCompleted = { mainVm.markCompleted(it) }
                        )
                    }

                    composable(AppRoutes.ADMIN_DASHBOARD) {
                        AdminDashboardScreen(
                            isServerAdmin = mainVm.isServerAdmin,
                            donors = (donorsState as? UiState.Success)?.data.orEmpty(),
                            requests = (requestsState as? UiState.Success)?.data.orEmpty(),
                            users = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                            onBack = { navController.popBackStack() },
                            onVerifyDonor = { id, v -> mainVm.adminVerifyDonor(id, v) },
                            onUpdateRequestStatus = { id, s -> mainVm.adminSetRequestStatus(id, s) },
                            onDeleteRequest = { id -> mainVm.deleteRequest(id) }
                        )
                    }

                    composable(AppRoutes.ABOUT_US) {
                        AboutUsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(AppRoutes.CONTACT_US) {
                        ContactUsScreen(
                            isSaving = isSaving,
                            onBack = { navController.popBackStack() },
                            onSubmitInquiry = { subj, msg, ok -> mainVm.sendSupportMessage(subj, msg, ok) }
                        )
                    }

                    composable(AppRoutes.AI_ASSISTANT) {
                        AiAssistantScreen(
                            messages = chatMessages,
                            chatState = chatState,
                            onBack = { navController.popBackStack() },
                            onSendMessage = { aiVm.sendChatMessage(it) }
                        )
                    }
                }
            }
        }
    }
}
