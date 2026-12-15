package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Payment
import com.example.data.model.PaymentConfig
import com.example.data.model.PaymentStatus
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.UserAdminRepository
import com.example.ui.components.ImageDataView
import com.example.ui.components.LembaEmptyState
import com.example.ui.components.LembaLoadingIndicator
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentStatusColor
import com.example.ui.components.registrationStatusColor
import com.example.ui.components.tournamentStatusColor
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AdminViewModel
import com.example.util.ImageCompressorUtil
import kotlinx.coroutines.launch

enum class AdminSection(val label: String) {
    OVERVIEW("Overview"),
    TOURNAMENTS("Tournaments"),
    VERIFY_QUEUE("Verify Queue"),
    PAY_NEWS("Pay & News"),
    RANKS_USERS("Ranks & Users")
}

@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    currentUserId: String,
    tournamentsState: UiState<List<Tournament>>,
    announcementsState: UiState<List<Announcement>>,
    leaderboardsState: UiState<List<LeaderboardEntry>>,
    resultsState: UiState<List<TournamentResult>>,
    paymentConfig: PaymentConfig?,
    allRegistrationsState: UiState<List<Registration>>,
    allPaymentsState: UiState<List<Payment>>,
    allUsersState: UiState<List<UserProfile>>,
    allAdminsState: UiState<List<com.example.data.model.Administrator>>,
    isBusy: Boolean,
    adminFeedback: String?,
    onConsumeFeedback: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(adminFeedback) {
        if (adminFeedback != null) {
            snackbarHostState.showSnackbar(adminFeedback)
            onConsumeFeedback()
        }
    }

    var activeSection by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var showCreateTournament by remember { mutableStateOf(false) }
    var publishingResultFor by remember { mutableStateOf<Tournament?>(null) }
    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var showCreateAnnouncement by remember { mutableStateOf(false) }
    var editingLeaderboard by remember { mutableStateOf<LeaderboardEntry?>(null) }
    var showCreateLeaderboard by remember { mutableStateOf(false) }

    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val leaderboards = (leaderboardsState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val registrations = (allRegistrationsState as? UiState.Success)?.data.orEmpty()
    val payments = (allPaymentsState as? UiState.Success)?.data.orEmpty()
    val users = (allUsersState as? UiState.Success)?.data.orEmpty()
    val admins = (allAdminsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = PitchObsidian,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarbonSurface)
                    .safeDrawingPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("ADMIN DASHBOARD", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text("RBAC Protected • LEMBAOFFIAL Organizer Console", style = MaterialTheme.typography.labelSmall, color = CrimsonPulse)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminSection.entries) { section ->
                    val selected = activeSection == section
                    FilterChip(
                        selected = selected,
                        onClick = { activeSection = section },
                        label = { Text(section.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CarbonSurface,
                            labelColor = CoolSlate,
                            selectedContainerColor = CrimsonNeon,
                            selectedLabelColor = PureWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CarbonStroke,
                            selectedBorderColor = CrimsonPulse
                        ),
                        modifier = Modifier.heightIn(min = 40.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSection) {
                    AdminSection.OVERVIEW -> {
                        item { SectionHeading("Arena Metrics") }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiTile("TOTAL USERS", users.size.toString(), PureWhite, Modifier.weight(1f))
                                AdminKpiTile("TOURNAMENTS", tournaments.size.toString(), CrimsonPulse, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiTile("REGISTRATIONS", registrations.size.toString(), EmeraldVerified, Modifier.weight(1f))
                                AdminKpiTile("PAYMENTS", payments.size.toString(), AmberPending, Modifier.weight(1f))
                            }
                        }
                        item {
                            val pendingCount = payments.count { it.status == PaymentStatus.PENDING.label }
                            NeonCard(highlightCrimson = pendingCount > 0) {
                                Text("PENDING VERIFICATIONS: $pendingCount", style = MaterialTheme.typography.titleMedium, color = AmberPending)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Review submitted UPI payment screenshots and approve team registrations in Verify Queue.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolSlate
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                NeonPrimaryButton(
                                    text = "Open Verify Queue",
                                    onClick = { activeSection = AdminSection.VERIFY_QUEUE },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        item {
                            NeonCard {
                                Text("SEASON BOOTSTRAP", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Populate starter MLBB 5v5 tournaments, default UPI config, leaderboard entries, and announcement directly in Firestore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolSlate
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                NeonOutlinedButton(
                                    text = "Initialize Starter MLBB Season",
                                    onClick = { adminViewModel.seedStarterSeason() },
                                    enabled = !isBusy,
                                    icon = Icons.Default.RocketLaunch,
                                    accentColor = AmberPending,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "seed_starter_season_button"
                                )
                            }
                        }
                    }

                    AdminSection.TOURNAMENTS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeading("Manage MLBB Tournaments", modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                NeonPrimaryButton(
                                    text = "Create",
                                    onClick = { showCreateTournament = true },
                                    icon = Icons.Default.Add,
                                    testTag = "admin_create_tournament_button"
                                )
                            }
                        }
                        items(tournaments, key = { it.id }) { t ->
                            NeonCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(
                                            text = "${t.availableSlots}/${t.maxSlots} slots • ₹${t.entryFee} • ${t.prizePool}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolSlate
                                        )
                                    }
                                    StatusBadge(t.parsedStatus.label, tournamentStatusColor(t.parsedStatus))
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonOutlinedButton(
                                        text = "Edit",
                                        onClick = { editingTournament = t },
                                        icon = Icons.Default.Edit,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NeonOutlinedButton(
                                        text = "Results",
                                        onClick = { publishingResultFor = t },
                                        icon = Icons.Default.EmojiEvents,
                                        accentColor = AmberPending,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { adminViewModel.deleteTournament(t.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonRejected)
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.VERIFY_QUEUE -> {
                        item { SectionHeading("Registrations & Payment Proofs") }
                        if (allRegistrationsState is UiState.Loading) {
                            item { LembaLoadingIndicator("Loading queue...") }
                        } else if (registrations.isEmpty()) {
                            item {
                                LembaEmptyState(
                                    icon = Icons.Default.AdminPanelSettings,
                                    title = "No Registrations Yet",
                                    subtitle = "Team submissions and UPI payment screenshots will appear here."
                                )
                            }
                        } else {
                            items(registrations, key = { it.id }) { reg ->
                                val pay = payments.firstOrNull { it.registrationId == reg.id }
                                AdminVerificationCard(
                                    registration = reg,
                                    payment = pay,
                                    isBusy = isBusy,
                                    onApprove = { note ->
                                        adminViewModel.reviewRegistrationAndPayment(
                                            registrationId = reg.id,
                                            tournamentId = reg.tournamentId,
                                            newRegistrationStatus = RegistrationStatus.APPROVED,
                                            newPaymentStatus = PaymentStatus.VERIFIED,
                                            reviewNote = note.ifBlank { "Payment verified and slot approved." }
                                        )
                                    },
                                    onReject = { note ->
                                        adminViewModel.reviewRegistrationAndPayment(
                                            registrationId = reg.id,
                                            tournamentId = reg.tournamentId,
                                            newRegistrationStatus = RegistrationStatus.REJECTED,
                                            newPaymentStatus = PaymentStatus.REJECTED,
                                            reviewNote = note.ifBlank { "Payment proof rejected." }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    AdminSection.PAY_NEWS -> {
                        item { SectionHeading("UPI Payment Settings") }
                        item {
                            AdminPaymentConfigCard(
                                current = paymentConfig,
                                isBusy = isBusy,
                                onSave = { upi, payee, qr, instr ->
                                    adminViewModel.savePaymentConfig(upi, payee, qr, instr)
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeading("Announcements", modifier = Modifier.weight(1f))
                                NeonPrimaryButton(
                                    text = "Publish",
                                    onClick = { showCreateAnnouncement = true },
                                    icon = Icons.Default.Campaign
                                )
                            }
                        }
                        items(announcements, key = { it.id }) { ann ->
                            NeonCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ann.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(ann.message, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                                    }
                                    Row {
                                        IconButton(onClick = { editingAnnouncement = ann }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PureWhite)
                                        }
                                        IconButton(onClick = { adminViewModel.deleteAnnouncement(ann.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonRejected)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.RANKS_USERS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeading("Leaderboard Manager", modifier = Modifier.weight(1f))
                                NeonPrimaryButton(
                                    text = "Add Team",
                                    onClick = { showCreateLeaderboard = true },
                                    icon = Icons.Default.Add
                                )
                            }
                        }
                        items(leaderboards, key = { it.id }) { entry ->
                            NeonCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${entry.position} ${entry.teamName}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(
                                            text = "${entry.tournamentName} • ${entry.points} pts • ${entry.wins}W/${entry.losses}L",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolSlate
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingLeaderboard = entry }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PureWhite)
                                        }
                                        IconButton(onClick = { adminViewModel.deleteLeaderboardEntry(entry.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonRejected)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            SectionHeading("Users & Admin Roles (${users.size})")
                        }
                        items(users, key = { it.userId }) { user ->
                            val isUserAdmin = admins.any { it.uid == user.userId } ||
                                user.email.equals(UserAdminRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                            NeonCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                                        if (user.mlbbUserId.isNotBlank()) {
                                            Text("MLBB ID: ${user.mlbbUserId}", style = MaterialTheme.typography.labelSmall, color = AmberPending)
                                        }
                                    }
                                    if (isUserAdmin) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            StatusBadge("ADMIN", CrimsonNeon)
                                            if (user.userId != currentUserId &&
                                                !user.email.equals(UserAdminRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                                            ) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                NeonOutlinedButton(
                                                    text = "Revoke",
                                                    onClick = { adminViewModel.revokeAdminRole(user.userId) },
                                                    accentColor = CrimsonRejected
                                                )
                                            }
                                        }
                                    } else {
                                        NeonOutlinedButton(
                                            text = "Make Admin",
                                            onClick = { adminViewModel.grantAdminRole(user) },
                                            accentColor = EmeraldVerified
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateTournament || editingTournament != null) {
        TournamentEditorDialog(
            existing = editingTournament,
            isBusy = isBusy,
            onSave = { name, banner, date, deadline, maxSlots, availSlots, fee, prize, rules, status, featured ->
                adminViewModel.upsertTournament(
                    editingTournament?.id, name, banner, date, deadline,
                    maxSlots, availSlots, fee, prize, rules, status, featured
                )
                showCreateTournament = false
                editingTournament = null
            },
            onDismiss = {
                showCreateTournament = false
                editingTournament = null
            }
        )
    }

    if (publishingResultFor != null) {
        val t = publishingResultFor!!
        val existingRes = results.firstOrNull { it.tournamentId == t.id }
        ResultEditorDialog(
            tournament = t,
            existing = existingRes,
            isBusy = isBusy,
            onSave = { winner, runnerUp, summary, markCompleted ->
                adminViewModel.saveTournamentResult(
                    t.id, t.name, t.bannerData, winner, runnerUp, summary, t.prizePool, t.tournamentDate, markCompleted
                )
                publishingResultFor = null
            },
            onDismiss = { publishingResultFor = null }
        )
    }

    if (showCreateAnnouncement || editingAnnouncement != null) {
        AnnouncementEditorDialog(
            existing = editingAnnouncement,
            isBusy = isBusy,
            onSave = { title, message, priority, pinned ->
                adminViewModel.upsertAnnouncement(editingAnnouncement?.id, title, message, priority, pinned)
                showCreateAnnouncement = false
                editingAnnouncement = null
            },
            onDismiss = {
                showCreateAnnouncement = false
                editingAnnouncement = null
            }
        )
    }

    if (showCreateLeaderboard || editingLeaderboard != null) {
        LeaderboardEditorDialog(
            tournaments = tournaments,
            existing = editingLeaderboard,
            isBusy = isBusy,
            onSave = { tId, tName, teamName, logoKey, pos, pts, wins, losses, total ->
                adminViewModel.upsertLeaderboardEntry(
                    editingLeaderboard?.id, tId, tName, teamName, logoKey, pos, pts, wins, losses, total
                )
                showCreateLeaderboard = false
                editingLeaderboard = null
            },
            onDismiss = {
                showCreateLeaderboard = false
                editingLeaderboard = null
            }
        )
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    NeonCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = CoolSlate)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.displayLarge, color = accent, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AdminVerificationCard(
    registration: Registration,
    payment: Payment?,
    isBusy: Boolean,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    var reviewNote by remember { mutableStateOf(payment?.reviewNote.orEmpty()) }

    NeonCard(highlightCrimson = registration.parsedRegistrationStatus == RegistrationStatus.PENDING) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(registration.teamName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text("${registration.tournamentName} • ${registration.registrationCode}", style = MaterialTheme.typography.bodySmall, color = CoolSlate)
            }
            StatusBadge(
                label = registration.registrationStatus,
                color = registrationStatusColor(registration.parsedRegistrationStatus)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Leader: ${registration.leaderName} (${registration.mobileNumber})", style = MaterialTheme.typography.bodySmall, color = PureWhite)
        Text("MLBB ID: ${registration.mlbbUserId} • ${registration.address}", style = MaterialTheme.typography.bodySmall, color = CoolSlate)
        Text("Roster: ${registration.members.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = CoolSlate)

        if (payment != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge("Pay: ${payment.status}", paymentStatusColor(payment.parsedStatus))
                Text("₹${payment.amount} • UTR: ${payment.transactionRef}", style = MaterialTheme.typography.bodySmall, color = AmberPending)
            }
            if (payment.screenshotData.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                ImageDataView(
                    imageData = payment.screenshotData,
                    contentDescription = "Screenshot (${registration.teamName})",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LembaInputField(reviewNote, { reviewNote = it }, "Organizer Review Note (Optional)")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonOutlinedButton(
                text = "Reject",
                onClick = { onReject(reviewNote) },
                enabled = !isBusy,
                icon = Icons.Default.Close,
                accentColor = CrimsonRejected,
                modifier = Modifier.weight(1f)
            )
            NeonPrimaryButton(
                text = "Verify & Approve",
                onClick = { onApprove(reviewNote) },
                loading = isBusy,
                icon = Icons.Default.Check,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AdminPaymentConfigCard(
    current: PaymentConfig?,
    isBusy: Boolean,
    onSave: (upiId: String, payeeName: String, qrImageData: String, instructions: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var upiId by remember(current) { mutableStateOf(current?.upiId ?: "lembaoffial@upi") }
    var payeeName by remember(current) { mutableStateOf(current?.payeeName ?: "LEMBAOFFIAL Esports") }
    var instructions by remember(current) {
        mutableStateOf(
            current?.instructions ?: "Pay the exact entry fee via UPI, enter UTR reference, and attach screenshot."
        )
    }
    var qrData by remember(current) { mutableStateOf(current?.qrImageData.orEmpty()) }
    var compressing by remember { mutableStateOf(false) }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                ImageCompressorUtil.compressUriToBase64DataUri(context, uri, maxDimension = 520)
                    .onSuccess { qrData = it }
                compressing = false
            }
        }
    }

    NeonCard(highlightCrimson = true) {
        LembaInputField(upiId, { upiId = it }, "Organizer UPI ID")
        LembaInputField(payeeName, { payeeName = it }, "Payee Name")
        LembaInputField(instructions, { instructions = it }, "Payment Instructions", singleLine = false, minLines = 2)

        NeonOutlinedButton(
            text = if (compressing) "Uploading QR..." else if (qrData.isBlank()) "Upload UPI QR Code" else "Change UPI QR Code",
            onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            icon = Icons.Default.QrCode2,
            modifier = Modifier.fillMaxWidth()
        )
        if (qrData.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            ImageDataView(
                imageData = qrData,
                contentDescription = "Configured UPI QR",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        NeonPrimaryButton(
            text = "Save Payment Settings",
            loading = isBusy || compressing,
            onClick = { onSave(upiId, payeeName, qrData, instructions) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
