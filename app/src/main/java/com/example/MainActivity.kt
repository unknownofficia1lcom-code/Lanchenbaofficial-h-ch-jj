package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.repository.RegistrationPaymentRepository
import com.example.data.repository.TournamentRepository
import com.example.data.repository.UserAdminRepository
import com.example.ui.components.InfoTopic
import com.example.ui.components.LembaTopHeader
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InfoTopicDialog
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegistrationFlowDialog
import com.example.ui.screens.TournamentsScreen
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.LembaTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.LembaMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LembaTheme {
                AppNavigation()
            }
        }
    }
}

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TOURNAMENTS("tournaments", "Tournaments", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    LEADERBOARD("leaderboard", "Leaderboard", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            LembaAuthenticatedApp(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun LembaAuthenticatedApp(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val mainViewModel: LembaMainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                LembaMainViewModel(
                    tournamentRepo = TournamentRepository(db),
                    regPayRepo = RegistrationPaymentRepository(db),
                    userAdminRepo = UserAdminRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val tournamentsState by mainViewModel.tournamentsState.collectAsStateWithLifecycle()
    val announcementsState by mainViewModel.announcementsState.collectAsStateWithLifecycle()
    val leaderboardsState by mainViewModel.leaderboardsState.collectAsStateWithLifecycle()
    val resultsState by mainViewModel.resultsState.collectAsStateWithLifecycle()
    val paymentConfig by mainViewModel.paymentConfigState.collectAsStateWithLifecycle()
    val userProfileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val userRegistrationsState by mainViewModel.userRegistrationsState.collectAsStateWithLifecycle()
    val userPaymentsState by mainViewModel.userPaymentsState.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val isSubmitting by mainViewModel.isSubmitting.collectAsStateWithLifecycle()
    val confirmedRegistration by mainViewModel.confirmedRegistration.collectAsStateWithLifecycle()
    val feedbackMessage by mainViewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            snackbarHostState.showSnackbar(feedbackMessage!!)
            mainViewModel.consumeFeedback()
        }
    }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var tournamentFilter by remember { mutableStateOf("All") }
    var selectedDetailTournament by remember { mutableStateOf<Tournament?>(null) }
    var showRegistrationModal by remember { mutableStateOf(false) }
    var registrationTargetTournament by remember { mutableStateOf<Tournament?>(null) }
    var activeInfoTopic by remember { mutableStateOf<InfoTopic?>(null) }
    var showAdminDashboard by remember { mutableStateOf(false) }

    if (showAdminDashboard && isAdmin) {
        val adminViewModel: AdminViewModel = viewModel(
            key = "${currentUserId}_admin",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    AdminViewModel(
                        tournamentRepo = TournamentRepository(db),
                        regPayRepo = RegistrationPaymentRepository(db),
                        userAdminRepo = UserAdminRepository(db)
                    )
                }
            }
        )
        val allRegs by adminViewModel.allRegistrations.collectAsStateWithLifecycle()
        val allPays by adminViewModel.allPayments.collectAsStateWithLifecycle()
        val allUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
        val allAdmins by adminViewModel.allAdmins.collectAsStateWithLifecycle()
        val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
        val adminFeedback by adminViewModel.adminFeedback.collectAsStateWithLifecycle()

        AdminDashboardScreen(
            adminViewModel = adminViewModel,
            currentUserId = currentUserId,
            tournamentsState = tournamentsState,
            announcementsState = announcementsState,
            leaderboardsState = leaderboardsState,
            resultsState = resultsState,
            paymentConfig = paymentConfig,
            allRegistrationsState = allRegs,
            allPaymentsState = allPays,
            allUsersState = allUsers,
            allAdminsState = allAdmins,
            isBusy = isBusy,
            adminFeedback = adminFeedback,
            onConsumeFeedback = { adminViewModel.consumeAdminFeedback() },
            onBack = { showAdminDashboard = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = PitchObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                LembaTopHeader(
                    isAdmin = isAdmin,
                    onOpenAdmin = { showAdminDashboard = true },
                    onOpenCompletedArchive = {
                        tournamentFilter = TournamentStatus.COMPLETED.label
                        activeTab = MainTab.TOURNAMENTS
                    },
                    onSelectInfoTopic = { activeInfoTopic = it },
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        contentColor = PureWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonNeon,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = CrimsonNeon.copy(alpha = 0.18f),
                                    unselectedIconColor = CoolSlate,
                                    unselectedTextColor = CoolSlate
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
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
                if (useRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        contentColor = PureWhite
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonNeon,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = CrimsonNeon.copy(alpha = 0.18f),
                                    unselectedIconColor = CoolSlate,
                                    unselectedTextColor = CoolSlate
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        MainTab.HOME -> {
                            HomeScreen(
                                tournamentsState = tournamentsState,
                                announcementsState = announcementsState,
                                resultsState = resultsState,
                                onOpenTournamentDetails = { t ->
                                    selectedDetailTournament = t
                                    activeTab = MainTab.TOURNAMENTS
                                },
                                onQuickRegister = { t ->
                                    registrationTargetTournament = t
                                    mainViewModel.clearConfirmedRegistration()
                                    showRegistrationModal = true
                                },
                                onViewAllTournaments = {
                                    tournamentFilter = "All"
                                    activeTab = MainTab.TOURNAMENTS
                                },
                                onViewCompletedTournaments = {
                                    tournamentFilter = TournamentStatus.COMPLETED.label
                                    activeTab = MainTab.TOURNAMENTS
                                }
                            )
                        }

                        MainTab.TOURNAMENTS -> {
                            TournamentsScreen(
                                tournamentsState = tournamentsState,
                                resultsState = resultsState,
                                initialFilter = tournamentFilter,
                                selectedDetailTournament = selectedDetailTournament,
                                onSelectDetailTournament = { selectedDetailTournament = it },
                                onRegisterClick = { t ->
                                    registrationTargetTournament = t
                                    mainViewModel.clearConfirmedRegistration()
                                    showRegistrationModal = true
                                }
                            )
                        }

                        MainTab.LEADERBOARD -> {
                            LeaderboardScreen(
                                leaderboardsState = leaderboardsState,
                                tournamentsState = tournamentsState
                            )
                        }

                        MainTab.PROFILE -> {
                            ProfileScreen(
                                userEmail = userEmail,
                                userProfileState = userProfileState,
                                registrationsState = userRegistrationsState,
                                paymentsState = userPaymentsState,
                                tournamentsState = tournamentsState,
                                isAdmin = isAdmin,
                                isSubmitting = isSubmitting,
                                onSaveProfile = { name, mobile, mlbbId, addr, squad ->
                                    mainViewModel.updateProfile(name, mobile, mlbbId, addr, squad)
                                },
                                onOpenAdminDashboard = { showAdminDashboard = true },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRegistrationModal) {
        val openList = (tournamentsState as? UiState.Success)?.data
            ?.filter { it.parsedStatus == TournamentStatus.REGISTRATION_OPEN && it.availableSlots > 0L }
            .orEmpty()
        val profile = (userProfileState as? UiState.Success)?.data

        RegistrationFlowDialog(
            openTournaments = openList,
            initialTournament = registrationTargetTournament,
            userProfile = profile,
            paymentConfig = paymentConfig,
            isSubmitting = isSubmitting,
            confirmedRegistration = confirmedRegistration,
            onSubmit = { tId, leader, team, mobile, mlbbId, addr, members, upi, utr, shot ->
                mainViewModel.submitTeamRegistration(
                    tournamentId = tId,
                    leaderName = leader,
                    teamName = team,
                    mobileNumber = mobile,
                    mlbbUserId = mlbbId,
                    address = addr,
                    members = members,
                    upiIdUsed = upi,
                    transactionRef = utr,
                    screenshotData = shot
                )
            },
            onDismiss = {
                showRegistrationModal = false
                mainViewModel.clearConfirmedRegistration()
            }
        )
    }

    if (activeInfoTopic != null) {
        InfoTopicDialog(
            topic = activeInfoTopic!!,
            onDismiss = { activeInfoTopic = null }
        )
    }
}
