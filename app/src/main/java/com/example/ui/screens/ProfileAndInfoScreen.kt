package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Payment
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.ImageDataView
import com.example.ui.components.InfoTopic
import com.example.ui.components.LembaEmptyState
import com.example.ui.components.LembaErrorState
import com.example.ui.components.LembaLoadingIndicator
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentStatusColor
import com.example.ui.components.registrationStatusColor
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite

@Composable
fun ProfileScreen(
    userEmail: String,
    userProfileState: UiState<UserProfile?>,
    registrationsState: UiState<List<Registration>>,
    paymentsState: UiState<List<Payment>>,
    tournamentsState: UiState<List<Tournament>>,
    isAdmin: Boolean,
    isSubmitting: Boolean,
    onSaveProfile: (
        displayName: String,
        mobileNumber: String,
        mlbbUserId: String,
        address: String,
        defaultTeamName: String
    ) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (userProfileState as? UiState.Success)?.data
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    var isEditing by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeading(title = "Player Account")
        }

        item {
            when (userProfileState) {
                is UiState.Loading -> LembaLoadingIndicator("Loading player profile...")
                is UiState.Error -> LembaErrorState(userProfileState.message)
                is UiState.Success -> {
                    NeonCard(highlightCrimson = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = CrimsonNeon,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = profile?.displayName?.ifBlank { "MLBB Player" } ?: "MLBB Player",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = profile?.email?.ifBlank { userEmail } ?: userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolSlate
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isEditing = !isEditing },
                                modifier = Modifier.testTag("edit_profile_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Profile",
                                    tint = CrimsonPulse
                                )
                            }
                        }

                        if (!isEditing) {
                            Spacer(modifier = Modifier.height(10.dp))
                            ProfileDetailLine("MLBB User ID", profile?.mlbbUserId?.ifBlank { "Not set" } ?: "Not set")
                            ProfileDetailLine("Mobile", profile?.mobileNumber?.ifBlank { "Not set" } ?: "Not set")
                            ProfileDetailLine("Default Squad", profile?.defaultTeamName?.ifBlank { "Not set" } ?: "Not set")
                            ProfileDetailLine("Address", profile?.address?.ifBlank { "Not set" } ?: "Not set")
                        } else {
                            Spacer(modifier = Modifier.height(12.dp))
                            var name by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
                            var mobile by remember(profile) { mutableStateOf(profile?.mobileNumber.orEmpty()) }
                            var mlbbId by remember(profile) { mutableStateOf(profile?.mlbbUserId.orEmpty()) }
                            var addr by remember(profile) { mutableStateOf(profile?.address.orEmpty()) }
                            var squad by remember(profile) { mutableStateOf(profile?.defaultTeamName.orEmpty()) }

                            LembaInputField(name, { name = it }, "Player / Captain Name")
                            LembaInputField(mobile, { mobile = it }, "Mobile Number", keyboardType = KeyboardType.Phone)
                            LembaInputField(mlbbId, { mlbbId = it }, "MLBB User ID")
                            LembaInputField(squad, { squad = it }, "Default Team Name")
                            LembaInputField(addr, { addr = it }, "Address / City")

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                NeonOutlinedButton(
                                    text = "Cancel",
                                    onClick = { isEditing = false },
                                    modifier = Modifier.weight(1f)
                                )
                                NeonPrimaryButton(
                                    text = "Save",
                                    loading = isSubmitting,
                                    onClick = {
                                        onSaveProfile(name, mobile, mlbbId, addr, squad)
                                        isEditing = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "save_profile_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                NeonCard(
                    highlightCrimson = true,
                    onClick = onOpenAdminDashboard
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = CrimsonNeon,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("ADMIN CONTROL DASHBOARD", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    text = "Manage tournaments, verify payments, update leaderboards, and manage roles.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolSlate
                                )
                            }
                        }
                        StatusBadge(label = "OPEN", color = CrimsonNeon)
                    }
                }
            }
        }

        item {
            SectionHeading(title = "My Registrations & Payments")
        }

        when (registrationsState) {
            is UiState.Loading -> item { LembaLoadingIndicator("Loading your registrations...") }
            is UiState.Error -> item { LembaErrorState(registrationsState.message) }
            is UiState.Success -> {
                val regs = registrationsState.data
                if (regs.isEmpty()) {
                    item {
                        LembaEmptyState(
                            icon = Icons.Default.ReceiptLong,
                            title = "No Tournament Registrations Yet",
                            subtitle = "Register your 5v5 squad on a Registration-Open tournament to see your ID and payment status here."
                        )
                    }
                } else {
                    items(regs, key = { it.id }) { reg ->
                        val payment = payments.firstOrNull { it.registrationId == reg.id }
                        val tournament = tournaments.firstOrNull { it.id == reg.tournamentId }
                        UserRegistrationCard(
                            registration = reg,
                            payment = payment,
                            tournamentStatus = tournament?.parsedStatus
                        )
                    }

                    val completedHistory = regs.filter { reg ->
                        tournaments.any { it.id == reg.tournamentId && it.parsedStatus == TournamentStatus.COMPLETED }
                    }
                    if (completedHistory.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            SectionHeading(title = "Tournament History")
                        }
                        items(completedHistory, key = { "hist_${it.id}" }) { hist ->
                            NeonCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberPending)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(hist.tournamentName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                        Text(
                                            text = "Team: ${hist.teamName} • ID: ${hist.registrationCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolSlate
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            NeonOutlinedButton(
                text = "Sign Out",
                onClick = onSignOut,
                icon = Icons.AutoMirrored.Filled.Logout,
                accentColor = CrimsonRejected,
                modifier = Modifier.fillMaxWidth(),
                testTag = "sign_out_button"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = PureWhite, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun UserRegistrationCard(
    registration: Registration,
    payment: Payment?,
    tournamentStatus: TournamentStatus?
) {
    NeonCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(registration.tournamentName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text("Team: ${registration.teamName}", style = MaterialTheme.typography.bodyMedium, color = CrimsonPulse)
            }
            StatusBadge(label = registration.registrationCode, color = AmberPending)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBadge(
                label = "Reg: ${registration.registrationStatus}",
                color = registrationStatusColor(registration.parsedRegistrationStatus)
            )
            StatusBadge(
                label = "Pay: ${registration.paymentStatus}",
                color = paymentStatusColor(registration.parsedPaymentStatus)
            )
            if (tournamentStatus != null) {
                StatusBadge(label = tournamentStatus.label, color = CoolSlate)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Captain: ${registration.leaderName} • MLBB ID: ${registration.mlbbUserId}",
            style = MaterialTheme.typography.bodySmall,
            color = CoolSlate
        )
        Text(
            text = "Roster (${registration.members.size}): ${registration.members.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall,
            color = CoolSlate
        )
        if (payment != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Payment: ₹${payment.amount} • UTR: ${payment.transactionRef}",
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite
            )
            if (payment.reviewNote.isNotBlank()) {
                Text(
                    text = "Organizer Note: ${payment.reviewNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (payment.status == "Verified") EmeraldVerified else AmberPending
                )
            }
            if (payment.screenshotData.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                ImageDataView(
                    imageData = payment.screenshotData,
                    contentDescription = "Payment Screenshot (${registration.registrationCode})",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }
        }
    }
}

@Composable
fun InfoTopicDialog(
    topic: InfoTopic,
    onDismiss: () -> Unit
) {
    val body = when (topic) {
        InfoTopic.ABOUT -> "LEMBAOFFIAL is an official esports tournament platform dedicated exclusively to Mobile Legends: Bang Bang (5 VS 5) competitions. We connect competitive squads with verified brackets, transparent prize pools, and structured leaderboards."
        InfoTopic.CONTACT -> "Organizer Support Desk\nEmail: unknownofficia1l.com@gmail.com\nOperating Hours: 10:00 AM – 10:00 PM IST\nFor bracket disputes, payment verification follow-ups, or sponsorship inquiries, contact the tournament organizers directly with your Registration ID (LMB-XXXXXX)."
        InfoTopic.RULES -> "1. Game Mode: Mobile Legends: Bang Bang (5 VS 5) Draft Pick only.\n2. Roster Lock: Only registered squad members may compete.\n3. Anti-Cheat: Third-party scripts, map hacks, or account sharing result in immediate team disqualification.\n4. Duplicate Registration: A team cannot register more than once for the same tournament.\n5. Payment Verification: All entry fee proofs must include a genuine UTR reference and screenshot."
        InfoTopic.HELP -> "• How to register: Open any 'Registration Open' tournament, fill out your 5v5 squad roster, pay via the displayed UPI QR/ID, and upload your screenshot.\n• Registration ID: Generated immediately after submission (LMB-XXXXXX) and visible under Profile.\n• Verification timing: Admins verify payment proofs before approving slots."
        InfoTopic.PRIVACY -> "LEMBAOFFIAL collects only the information necessary to run MLBB tournaments (Google account identity, player name, mobile contact, MLBB User ID, address, and UPI payment screenshot/UTR). We NEVER request, store, or process UPI PINs, passwords, or banking credentials."
        InfoTopic.TERMS -> "By registering in a LEMBAOFFIAL tournament, captains confirm all squad details are accurate and agree to abide by organizer rulings. Disqualifications for cheating, duplicate entries, or falsified payment screenshots forfeit entry fees."
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PitchObsidian,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, CrimsonNeon),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(topic.title.uppercase(), style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                Spacer(modifier = Modifier.height(16.dp))
                NeonPrimaryButton(
                    text = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
