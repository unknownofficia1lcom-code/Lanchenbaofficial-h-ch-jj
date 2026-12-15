package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
import com.example.data.model.TournamentStatus
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.TournamentBannerImage
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite
import com.example.util.ImageCompressorUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentEditorDialog(
    existing: Tournament?,
    isBusy: Boolean,
    onSave: (
        name: String,
        bannerData: String,
        date: String,
        deadline: String,
        maxSlots: Long,
        availSlots: Long,
        entryFee: Long,
        prizePool: String,
        rules: String,
        status: TournamentStatus,
        featured: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var bannerData by remember(existing) { mutableStateOf(existing?.bannerData ?: Tournament.BANNER_PRESET_HERO_1) }
    var date by remember(existing) { mutableStateOf(existing?.tournamentDate ?: "Jan 25, 2027 • 18:00 IST") }
    var deadline by remember(existing) { mutableStateOf(existing?.registrationDeadline ?: "Jan 23, 2027 • 23:59 IST") }
    var maxSlots by remember(existing) { mutableStateOf((existing?.maxSlots ?: 16L).toString()) }
    var availSlots by remember(existing) { mutableStateOf((existing?.availableSlots ?: 16L).toString()) }
    var entryFee by remember(existing) { mutableStateOf((existing?.entryFee ?: 200L).toString()) }
    var prizePool by remember(existing) { mutableStateOf(existing?.prizePool ?: "₹15,000") }
    var rules by remember(existing) {
        mutableStateOf(
            existing?.rules ?: "1. 5 VS 5 MLBB Draft Pick.\n2. Registered squad only.\n3. Check in 20 minutes early."
        )
    }
    var status by remember(existing) { mutableStateOf(existing?.parsedStatus ?: TournamentStatus.REGISTRATION_OPEN) }
    var featured by remember(existing) { mutableStateOf(existing?.featured ?: true) }
    var statusDropdown by remember { mutableStateOf(false) }
    var compressing by remember { mutableStateOf(false) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                ImageCompressorUtil.compressUriToBase64DataUri(context, uri, maxDimension = 800)
                    .onSuccess { bannerData = it }
                compressing = false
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
                        text = if (existing == null) "CREATE MLBB 5V5 TOURNAMENT" else "EDIT TOURNAMENT",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }

                TournamentBannerImage(
                    bannerData = bannerData,
                    contentDescription = "Tournament Banner Preview",
                    height = 130.dp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeonOutlinedButton(
                        text = "Arena 1",
                        onClick = { bannerData = Tournament.BANNER_PRESET_HERO_1 },
                        modifier = Modifier.weight(1f)
                    )
                    NeonOutlinedButton(
                        text = "Arena 2",
                        onClick = { bannerData = Tournament.BANNER_PRESET_HERO_2 },
                        modifier = Modifier.weight(1f)
                    )
                    NeonOutlinedButton(
                        text = if (compressing) "..." else "Upload",
                        onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        icon = Icons.Default.Image,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Game: Mobile Legends: Bang Bang • Format: 5 VS 5", style = MaterialTheme.typography.labelMedium, color = CrimsonPulse)
                Spacer(modifier = Modifier.height(8.dp))

                LembaInputField(name, { name = it }, "Tournament Name")
                LembaInputField(date, { date = it }, "Tournament Date & Time")
                LembaInputField(deadline, { deadline = it }, "Registration Deadline")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LembaInputField(maxSlots, { maxSlots = it }, "Max Slots", Modifier.weight(1f), KeyboardType.Number)
                    LembaInputField(availSlots, { availSlots = it }, "Available Slots", Modifier.weight(1f), KeyboardType.Number)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LembaInputField(entryFee, { entryFee = it }, "Entry Fee (₹)", Modifier.weight(1f), KeyboardType.Number)
                    LembaInputField(prizePool, { prizePool = it }, "Prize Pool", Modifier.weight(1f))
                }

                ExposedDropdownMenuBox(
                    expanded = statusDropdown,
                    onExpandedChange = { statusDropdown = !statusDropdown }
                ) {
                    OutlinedTextField(
                        value = status.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tournament Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusDropdown) },
                        colors = lembaTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = statusDropdown,
                        onDismissRequest = { statusDropdown = false },
                        containerColor = CarbonElevated
                    ) {
                        TournamentStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label, color = PureWhite) },
                                onClick = {
                                    status = st
                                    statusDropdown = false
                                }
                            )
                        }
                    }
                }

                LembaInputField(rules, { rules = it }, "Tournament Rules", singleLine = false, minLines = 3)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = featured,
                        onCheckedChange = { featured = it },
                        colors = CheckboxDefaults.colors(checkedColor = CrimsonNeon, checkmarkColor = PureWhite)
                    )
                    Text("Feature on Home Banner Carousel", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                }

                Spacer(modifier = Modifier.height(10.dp))
                NeonPrimaryButton(
                    text = "Save Tournament",
                    loading = isBusy || compressing,
                    onClick = {
                        val max = maxSlots.toLongOrNull() ?: 16L
                        val avail = (availSlots.toLongOrNull() ?: max).coerceIn(0L, max)
                        val fee = entryFee.toLongOrNull() ?: 0L
                        onSave(name, bannerData, date, deadline, max, avail, fee, prizePool, rules, status, featured)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ResultEditorDialog(
    tournament: Tournament,
    existing: TournamentResult?,
    isBusy: Boolean,
    onSave: (winner: String, runnerUp: String, summary: String, markCompleted: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var winner by remember(existing) { mutableStateOf(existing?.winnerTeam.orEmpty()) }
    var runnerUp by remember(existing) { mutableStateOf(existing?.runnerUpTeam.orEmpty()) }
    var summary by remember(existing) { mutableStateOf(existing?.finalResultSummary ?: "Grand Finals BO5: 3-1") }
    var markCompleted by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PitchObsidian,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, CrimsonNeon),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PUBLISH FINAL RESULTS", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }
                Text(tournament.name, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                Spacer(modifier = Modifier.height(10.dp))
                LembaInputField(winner, { winner = it }, "Winner Team")
                LembaInputField(runnerUp, { runnerUp = it }, "Runner-Up Team")
                LembaInputField(summary, { summary = it }, "Final Results Summary", singleLine = false, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = markCompleted,
                        onCheckedChange = { markCompleted = it },
                        colors = CheckboxDefaults.colors(checkedColor = CrimsonNeon, checkmarkColor = PureWhite)
                    )
                    Text("Mark tournament as Completed", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(10.dp))
                NeonPrimaryButton(
                    text = "Publish Results",
                    loading = isBusy,
                    onClick = { onSave(winner, runnerUp, summary, markCompleted) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AnnouncementEditorDialog(
    existing: Announcement?,
    isBusy: Boolean,
    onSave: (title: String, message: String, priority: AnnouncementPriority, pinned: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var message by remember(existing) { mutableStateOf(existing?.message.orEmpty()) }
    var isUrgent by remember(existing) { mutableStateOf(existing?.parsedPriority == AnnouncementPriority.URGENT) }
    var pinned by remember(existing) { mutableStateOf(existing?.pinned ?: true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PitchObsidian,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, CrimsonNeon),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ANNOUNCEMENT", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }
                LembaInputField(title, { title = it }, "Headline")
                LembaInputField(message, { message = it }, "Announcement Message", singleLine = false, minLines = 3)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isUrgent,
                        onCheckedChange = { isUrgent = it },
                        colors = CheckboxDefaults.colors(checkedColor = CrimsonNeon, checkmarkColor = PureWhite)
                    )
                    Text("Urgent Priority", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    Spacer(modifier = Modifier.width(12.dp))
                    Checkbox(
                        checked = pinned,
                        onCheckedChange = { pinned = it },
                        colors = CheckboxDefaults.colors(checkedColor = CrimsonNeon, checkmarkColor = PureWhite)
                    )
                    Text("Pin to Top", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(10.dp))
                NeonPrimaryButton(
                    text = "Publish Announcement",
                    loading = isBusy,
                    onClick = {
                        onSave(
                            title,
                            message,
                            if (isUrgent) AnnouncementPriority.URGENT else AnnouncementPriority.NORMAL,
                            pinned
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardEditorDialog(
    tournaments: List<Tournament>,
    existing: LeaderboardEntry?,
    isBusy: Boolean,
    onSave: (
        tournamentId: String,
        tournamentName: String,
        teamName: String,
        logoKey: String,
        position: Long,
        points: Long,
        wins: Long,
        losses: Long,
        totalMatches: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTournament by remember(existing, tournaments) {
        mutableStateOf(tournaments.firstOrNull { it.id == existing?.tournamentId } ?: tournaments.firstOrNull())
    }
    var dropdownOpen by remember { mutableStateOf(false) }
    var teamName by remember(existing) { mutableStateOf(existing?.teamName.orEmpty()) }
    var logoKey by remember(existing) { mutableStateOf(existing?.teamLogoKey ?: "phoenix") }
    var position by remember(existing) { mutableStateOf((existing?.position ?: 1L).toString()) }
    var points by remember(existing) { mutableStateOf((existing?.points ?: 0L).toString()) }
    var wins by remember(existing) { mutableStateOf((existing?.wins ?: 0L).toString()) }
    var losses by remember(existing) { mutableStateOf((existing?.losses ?: 0L).toString()) }
    var totalMatches by remember(existing) { mutableStateOf((existing?.totalMatches ?: 0L).toString()) }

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
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LEADERBOARD STANDING", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = dropdownOpen,
                    onExpandedChange = { dropdownOpen = !dropdownOpen }
                ) {
                    OutlinedTextField(
                        value = selectedTournament?.name ?: "Select Tournament",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tournament") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownOpen) },
                        colors = lembaTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownOpen,
                        onDismissRequest = { dropdownOpen = false },
                        containerColor = CarbonElevated
                    ) {
                        tournaments.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.name, color = PureWhite) },
                                onClick = {
                                    selectedTournament = t
                                    dropdownOpen = false
                                }
                            )
                        }
                    }
                }

                LembaInputField(teamName, { teamName = it }, "Team Name")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    listOf("phoenix", "crown", "shield").forEach { key ->
                        NeonOutlinedButton(
                            text = key,
                            onClick = { logoKey = key },
                            accentColor = if (logoKey == key) CrimsonNeon else PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LembaInputField(position, { position = it }, "Position", Modifier.weight(1f), KeyboardType.Number)
                    LembaInputField(points, { points = it }, "Points", Modifier.weight(1f), KeyboardType.Number)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LembaInputField(wins, { wins = it }, "Wins", Modifier.weight(1f), KeyboardType.Number)
                    LembaInputField(losses, { losses = it }, "Losses", Modifier.weight(1f), KeyboardType.Number)
                    LembaInputField(totalMatches, { totalMatches = it }, "Total", Modifier.weight(1f), KeyboardType.Number)
                }

                Spacer(modifier = Modifier.height(8.dp))
                NeonPrimaryButton(
                    text = "Save Standing",
                    loading = isBusy,
                    onClick = {
                        val t = selectedTournament ?: return@NeonPrimaryButton
                        onSave(
                            t.id,
                            t.name,
                            teamName,
                            logoKey,
                            position.toLongOrNull() ?: 1L,
                            points.toLongOrNull() ?: 0L,
                            wins.toLongOrNull() ?: 0L,
                            losses.toLongOrNull() ?: 0L,
                            totalMatches.toLongOrNull() ?: 0L
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
