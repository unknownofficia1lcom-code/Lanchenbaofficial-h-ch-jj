package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PaymentConfig
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.ImageDataView
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite
import com.example.util.ImageCompressorUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationFlowDialog(
    openTournaments: List<Tournament>,
    initialTournament: Tournament?,
    userProfile: UserProfile?,
    paymentConfig: PaymentConfig?,
    isSubmitting: Boolean,
    confirmedRegistration: Registration?,
    onSubmit: (
        tournamentId: String,
        leaderName: String,
        teamName: String,
        mobileNumber: String,
        mlbbUserId: String,
        address: String,
        members: List<String>,
        upiIdUsed: String,
        transactionRef: String,
        screenshotData: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTournament by remember(initialTournament, openTournaments) {
        mutableStateOf(
            initialTournament?.takeIf { it.parsedStatus == TournamentStatus.REGISTRATION_OPEN }
                ?: openTournaments.firstOrNull()
        )
    }
    var tournamentDropdownExpanded by remember { mutableStateOf(false) }

    var leaderName by remember(userProfile) { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var teamName by remember(userProfile) { mutableStateOf(userProfile?.defaultTeamName.orEmpty()) }
    var mobileNumber by remember(userProfile) { mutableStateOf(userProfile?.mobileNumber.orEmpty()) }
    var mlbbUserId by remember(userProfile) { mutableStateOf(userProfile?.mlbbUserId.orEmpty()) }
    var address by remember(userProfile) { mutableStateOf(userProfile?.address.orEmpty()) }
    var member1 by remember(userProfile) { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var member2 by remember { mutableStateOf("") }
    var member3 by remember { mutableStateOf("") }
    var member4 by remember { mutableStateOf("") }
    var member5 by remember { mutableStateOf("") }
    var subMember by remember { mutableStateOf("") }

    var transactionRef by remember { mutableStateOf("") }
    var screenshotData by remember { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCompressing = true
                localError = null
                val res = ImageCompressorUtil.compressUriToBase64DataUri(context, uri)
                isCompressing = false
                res.fold(
                    onSuccess = { dataUri -> screenshotData = dataUri },
                    onFailure = { err -> localError = err.localizedMessage ?: "Failed to process image." }
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = PitchObsidian,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, CrimsonNeon),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (confirmedRegistration != null) "REGISTRATION CONFIRMED" else "SQUAD REGISTRATION",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }

                if (confirmedRegistration != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonCard(highlightCrimson = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Confirmed",
                                tint = EmeraldVerified,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "REGISTRATION SUBMITTED",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StatusBadge(
                                label = "ID: ${confirmedRegistration.registrationCode}",
                                color = AmberPending
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Tournament: ${confirmedRegistration.tournamentName}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            Text("Team: ${confirmedRegistration.teamName}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusBadge(label = "Reg: ${confirmedRegistration.registrationStatus}", color = AmberPending)
                                StatusBadge(label = "Pay: ${confirmedRegistration.paymentStatus}", color = AmberPending)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "An admin will verify your UPI payment proof and approve your squad slot. You can track live status inside Profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolSlate
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    NeonPrimaryButton(
                        text = "Done",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "registration_done_button"
                    )
                    return@Column
                }

                if (openTournaments.isEmpty()) {
                    Text(
                        text = "No MLBB 5v5 tournaments currently have open registration.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSlate
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    NeonOutlinedButton(text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                    return@Column
                }

                Spacer(modifier = Modifier.height(8.dp))
                ExposedDropdownMenuBox(
                    expanded = tournamentDropdownExpanded,
                    onExpandedChange = { tournamentDropdownExpanded = !tournamentDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedTournament?.name ?: "Select Tournament",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tournament (MLBB 5v5)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tournamentDropdownExpanded) },
                        colors = lembaTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = tournamentDropdownExpanded,
                        onDismissRequest = { tournamentDropdownExpanded = false },
                        containerColor = CarbonElevated
                    ) {
                        openTournaments.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Text("${t.name} (${t.availableSlots} slots • ₹${t.entryFee})", color = PureWhite)
                                },
                                onClick = {
                                    selectedTournament = t
                                    tournamentDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                LembaInputField(leaderName, { leaderName = it }, "Player / Team Leader Name", tag = "reg_leader_input")
                LembaInputField(teamName, { teamName = it }, "Team Name (Duplicate-Checked)", tag = "reg_team_input")
                LembaInputField(
                    mobileNumber,
                    { mobileNumber = it },
                    "Mobile Number",
                    keyboardType = KeyboardType.Phone,
                    tag = "reg_mobile_input"
                )
                LembaInputField(mlbbUserId, { mlbbUserId = it }, "Mobile Legends User ID (e.g. 12345678 (2021))", tag = "reg_mlbb_input")
                LembaInputField(address, { address = it }, "City / Address", tag = "reg_address_input")

                Spacer(modifier = Modifier.height(8.dp))
                Text("5V5 SQUAD ROSTER", style = MaterialTheme.typography.labelLarge, color = CrimsonPulse)
                Spacer(modifier = Modifier.height(6.dp))
                LembaInputField(member1, { member1 = it }, "Player 1 (Captain IGN / ID)")
                LembaInputField(member2, { member2 = it }, "Player 2 IGN / ID")
                LembaInputField(member3, { member3 = it }, "Player 3 IGN / ID")
                LembaInputField(member4, { member4 = it }, "Player 4 IGN / ID")
                LembaInputField(member5, { member5 = it }, "Player 5 IGN / ID")
                LembaInputField(subMember, { subMember = it }, "Substitute Player (Optional)")

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CarbonStroke)
                Spacer(modifier = Modifier.height(10.dp))

                // UPI Payment Proof Section
                val entryFee = selectedTournament?.entryFee ?: 0L
                val upiId = paymentConfig?.upiId?.ifBlank { "lembaoffial@upi" } ?: "lembaoffial@upi"
                val payeeName = paymentConfig?.payeeName?.ifBlank { "LEMBAOFFIAL Esports" } ?: "LEMBAOFFIAL Esports"

                Text("ENTRY FEE & UPI PAYMENT PROOF", style = MaterialTheme.typography.labelLarge, color = CrimsonPulse)
                Spacer(modifier = Modifier.height(8.dp))

                NeonCard(highlightCrimson = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Tournament Entry Fee", style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                            Text(
                                text = if (entryFee == 0L) "FREE ENTRY" else "₹$entryFee",
                                style = MaterialTheme.typography.headlineMedium,
                                color = AmberPending
                            )
                        }
                        StatusBadge(label = "UPI VERIFIED FLOW", color = EmeraldVerified)
                    }
                    if (entryFee > 0L) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Payee: $payeeName", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "UPI ID: $upiId",
                                style = MaterialTheme.typography.titleSmall,
                                color = CrimsonPulse,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("LEMBAOFFIAL UPI ID", upiId))
                                Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI ID", tint = PureWhite)
                            }
                        }
                        if (!paymentConfig?.qrImageData.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ImageDataView(
                                imageData = paymentConfig!!.qrImageData,
                                contentDescription = "Organizer UPI QR Code",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = paymentConfig?.instructions?.ifBlank {
                                "Pay the entry fee via any UPI app, enter UTR/Transaction Ref, and upload your screenshot. Never enter UPI PINs here."
                            } ?: "Pay the entry fee via any UPI app, enter UTR/Transaction Ref, and upload your screenshot. Never enter UPI PINs here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                LembaInputField(
                    value = transactionRef,
                    onValueChange = { transactionRef = it },
                    label = if (entryFee == 0L) "Reference Note (e.g. FREE-ENTRY)" else "UPI Transaction / UTR Reference *",
                    tag = "reg_utr_input"
                )

                if (entryFee > 0L) {
                    NeonOutlinedButton(
                        text = if (isCompressing) "Processing Screenshot..." else if (screenshotData.isBlank()) "Upload Payment Screenshot *" else "Change Payment Screenshot",
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        icon = Icons.Default.UploadFile,
                        accentColor = if (screenshotData.isNotBlank()) EmeraldVerified else PureWhite,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "upload_payment_screenshot_button"
                    )
                    if (screenshotData.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ImageDataView(
                            imageData = screenshotData,
                            contentDescription = "Selected Payment Screenshot",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    }
                }

                if (localError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(localError!!, style = MaterialTheme.typography.bodySmall, color = CrimsonPulse)
                }

                Spacer(modifier = Modifier.height(16.dp))
                NeonPrimaryButton(
                    text = "Submit Registration",
                    loading = isSubmitting || isCompressing,
                    onClick = {
                        val t = selectedTournament
                        if (t == null) {
                            localError = "Please select a tournament."
                            return@NeonPrimaryButton
                        }
                        val roster = listOf(member1, member2, member3, member4, member5, subMember)
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                        if (leaderName.trim().length < 2 || teamName.trim().length < 2 ||
                            mobileNumber.trim().length < 6 || mlbbUserId.trim().length < 3 ||
                            address.trim().length < 3 || roster.isEmpty()
                        ) {
                            localError = "Please complete all squad leader, MLBB ID, address, and roster fields."
                            return@NeonPrimaryButton
                        }
                        val effectiveUtr = if (t.entryFee == 0L && transactionRef.isBlank()) "FREE-ENTRY" else transactionRef.trim()
                        if (effectiveUtr.length < 3) {
                            localError = "Please enter a valid UPI Transaction / UTR Reference."
                            return@NeonPrimaryButton
                        }
                        if (t.entryFee > 0L && screenshotData.isBlank()) {
                            localError = "Please upload your payment screenshot."
                            return@NeonPrimaryButton
                        }
                        localError = null
                        onSubmit(
                            t.id,
                            leaderName,
                            teamName,
                            mobileNumber,
                            mlbbUserId,
                            address,
                            roster,
                            upiId,
                            effectiveUtr,
                            screenshotData
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "submit_registration_button"
                )
            }
        }
    }
}

@Composable
fun LembaInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    tag: String? = null
) {
    val fieldMod = modifier
        .fillMaxWidth()
        .padding(bottom = 8.dp)
        .let { if (tag != null) it.testTag(tag) else it }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = lembaTextFieldColors(),
        modifier = fieldMod
    )
}

@Composable
fun lembaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    focusedContainerColor = CarbonSurface,
    unfocusedContainerColor = CarbonSurface,
    focusedBorderColor = CrimsonNeon,
    unfocusedBorderColor = CarbonStroke,
    focusedLabelColor = CrimsonPulse,
    unfocusedLabelColor = CoolSlate,
    cursorColor = CrimsonNeon
)
