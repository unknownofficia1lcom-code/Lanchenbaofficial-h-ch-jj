package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.ui.components.LembaEmptyState
import com.example.ui.components.LembaErrorState
import com.example.ui.components.LembaLoadingIndicator
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusBadge
import com.example.ui.components.TournamentBannerImage
import com.example.ui.components.tournamentStatusColor
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GoldRank
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverRank

@Composable
fun TournamentsScreen(
    tournamentsState: UiState<List<Tournament>>,
    resultsState: UiState<List<TournamentResult>>,
    initialFilter: String,
    selectedDetailTournament: Tournament?,
    onSelectDetailTournament: (Tournament?) -> Unit,
    onRegisterClick: (Tournament) -> Unit
) {
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val filterOptions = listOf(
        "All",
        TournamentStatus.REGISTRATION_OPEN.label,
        TournamentStatus.UPCOMING.label,
        TournamentStatus.ONGOING.label,
        TournamentStatus.REGISTRATION_CLOSED.label,
        TournamentStatus.COMPLETED.label
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterOptions) { option ->
                val isSelected = selectedFilter == option
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = option },
                    label = {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CarbonSurface,
                        labelColor = CoolSlate,
                        selectedContainerColor = CrimsonNeon,
                        selectedLabelColor = PureWhite
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = CarbonStroke,
                        selectedBorderColor = CrimsonPulse
                    ),
                    modifier = Modifier.heightIn(min = 40.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedFilter == TournamentStatus.COMPLETED.label) {
                item {
                    SectionHeading(title = "Completed Tournaments Archive")
                }
                when (resultsState) {
                    is UiState.Loading -> item { LembaLoadingIndicator("Loading completed tournaments...") }
                    is UiState.Error -> item { LembaErrorState(resultsState.message) }
                    is UiState.Success -> {
                        val completedTournaments = (tournamentsState as? UiState.Success)?.data
                            ?.filter { it.parsedStatus == TournamentStatus.COMPLETED }
                            .orEmpty()
                        if (resultsState.data.isEmpty() && completedTournaments.isEmpty()) {
                            item {
                                LembaEmptyState(
                                    icon = Icons.Default.EmojiEvents,
                                    title = "No Completed Tournaments",
                                    subtitle = "Finished MLBB 5v5 tournaments and winners will appear here."
                                )
                            }
                        } else {
                            items(resultsState.data, key = { "res_${it.id}" }) { result ->
                                CompletedTournamentFullCard(result = result)
                            }
                            items(
                                completedTournaments.filter { t -> resultsState.data.none { r -> r.tournamentId == t.id } },
                                key = { "comp_t_${it.id}" }
                            ) { tournament ->
                                TournamentDirectoryCard(
                                    tournament = tournament,
                                    onDetailsClick = { onSelectDetailTournament(tournament) },
                                    onRegisterClick = { onRegisterClick(tournament) }
                                )
                            }
                        }
                    }
                }
            } else {
                when (tournamentsState) {
                    is UiState.Loading -> item { LembaLoadingIndicator("Loading MLBB tournaments...") }
                    is UiState.Error -> item { LembaErrorState(tournamentsState.message) }
                    is UiState.Success -> {
                        val filtered = if (selectedFilter == "All") {
                            tournamentsState.data
                        } else {
                            tournamentsState.data.filter { it.parsedStatus.label == selectedFilter }
                        }
                        if (filtered.isEmpty()) {
                            item {
                                LembaEmptyState(
                                    icon = Icons.Default.SportsEsports,
                                    title = "No $selectedFilter Tournaments",
                                    subtitle = "Switch filters or wait for organizers to publish new MLBB 5v5 cups."
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { tournament ->
                                TournamentDirectoryCard(
                                    tournament = tournament,
                                    onDetailsClick = { onSelectDetailTournament(tournament) },
                                    onRegisterClick = { onRegisterClick(tournament) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (selectedDetailTournament != null) {
        val matchingResult = (resultsState as? UiState.Success)?.data
            ?.firstOrNull { it.tournamentId == selectedDetailTournament.id }
        TournamentDetailsDialog(
            tournament = selectedDetailTournament,
            result = matchingResult,
            onDismiss = { onSelectDetailTournament(null) },
            onRegister = {
                val t = selectedDetailTournament
                onSelectDetailTournament(null)
                onRegisterClick(t)
            }
        )
    }
}

@Composable
private fun TournamentDirectoryCard(
    tournament: Tournament,
    onDetailsClick: () -> Unit,
    onRegisterClick: () -> Unit
) {
    val isOpen = tournament.parsedStatus == TournamentStatus.REGISTRATION_OPEN && tournament.availableSlots > 0L
    NeonCard(
        highlightCrimson = isOpen,
        onClick = onDetailsClick
    ) {
        Box {
            TournamentBannerImage(
                bannerData = tournament.bannerData,
                contentDescription = tournament.name,
                height = 160.dp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusBadge(
                    label = tournament.parsedStatus.label,
                    color = tournamentStatusColor(tournament.parsedStatus)
                )
                StatusBadge(label = tournament.matchFormat, color = PureWhite)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = tournament.gameName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonPulse
                )
                Text(
                    text = tournament.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InfoMetricChip(
                icon = Icons.Default.EmojiEvents,
                label = "PRIZE POOL",
                value = tournament.prizePool,
                valueColor = AmberPending
            )
            InfoMetricChip(
                icon = Icons.Default.Payments,
                label = "ENTRY FEE",
                value = if (tournament.entryFee == 0L) "FREE" else "₹${tournament.entryFee}",
                valueColor = PureWhite
            )
            InfoMetricChip(
                icon = Icons.Default.Groups,
                label = "SLOTS LEFT",
                value = "${tournament.availableSlots}/${tournament.maxSlots}",
                valueColor = if (tournament.availableSlots > 0L) EmeraldVerified else CrimsonPulse
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = CarbonStroke)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Date: ${tournament.tournamentDate}", style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                Text("Deadline: ${tournament.registrationDeadline}", style = MaterialTheme.typography.bodySmall, color = CoolSlate)
            }
            if (isOpen) {
                NeonPrimaryButton(
                    text = "Register",
                    onClick = onRegisterClick,
                    testTag = "register_btn_${tournament.id}"
                )
            }
        }
    }
}

@Composable
private fun CompletedTournamentFullCard(result: TournamentResult) {
    NeonCard(highlightCrimson = true) {
        Box {
            TournamentBannerImage(
                bannerData = result.bannerData,
                contentDescription = result.tournamentName,
                height = 155.dp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusBadge(label = "COMPLETED", color = GoldRank)
                StatusBadge(label = "PRIZE ${result.prizePool}", color = AmberPending)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(result.tournamentName, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text(result.tournamentDate, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = CarbonElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GoldRank.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("CHAMPION", style = MaterialTheme.typography.labelSmall, color = GoldRank)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(result.winnerTeam, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
            }
            Surface(
                color = CarbonElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SilverRank.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("RUNNER-UP", style = MaterialTheme.typography.labelSmall, color = SilverRank)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(result.runnerUpTeam, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Final Results: ${result.finalResultSummary}",
            style = MaterialTheme.typography.bodyMedium,
            color = CoolSlate
        )
    }
}

@Composable
private fun InfoMetricChip(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = CoolSlate, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = CoolSlate)
        }
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TournamentDetailsDialog(
    tournament: Tournament,
    result: TournamentResult?,
    onDismiss: () -> Unit,
    onRegister: () -> Unit
) {
    val canRegister = tournament.parsedStatus == TournamentStatus.REGISTRATION_OPEN && tournament.availableSlots > 0L

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PitchObsidian,
            shape = RoundedCornerShape(18.dp),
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
                    StatusBadge(
                        label = tournament.parsedStatus.label,
                        color = tournamentStatusColor(tournament.parsedStatus)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close details", tint = PureWhite)
                    }
                }

                TournamentBannerImage(
                    bannerData = tournament.bannerData,
                    contentDescription = tournament.name,
                    height = 155.dp
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(tournament.gameName.uppercase(), style = MaterialTheme.typography.labelSmall, color = CrimsonPulse)
                Text(tournament.name, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(12.dp))

                DetailLine(Icons.Default.CalendarMonth, "Tournament Date", tournament.tournamentDate)
                DetailLine(Icons.Default.CalendarMonth, "Registration Deadline", tournament.registrationDeadline)
                DetailLine(Icons.Default.SportsEsports, "Match Format", tournament.matchFormat)
                DetailLine(Icons.Default.Groups, "Team Slots", "${tournament.availableSlots} available / ${tournament.maxSlots} total")
                DetailLine(Icons.Default.Payments, "Entry Fee", if (tournament.entryFee == 0L) "Free Entry" else "₹${tournament.entryFee} (UPI)")
                DetailLine(Icons.Default.EmojiEvents, "Prize Pool", tournament.prizePool)

                if (result != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonCard(highlightCrimson = true) {
                        Text("OFFICIAL RESULTS", style = MaterialTheme.typography.labelSmall, color = GoldRank)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Winner: ${result.winnerTeam}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("Runner-Up: ${result.runnerUpTeam}", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                        Text(result.finalResultSummary, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Rule, contentDescription = null, tint = CrimsonNeon, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TOURNAMENT RULES", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CarbonStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tournament.rules,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSlate,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                if (canRegister) {
                    NeonPrimaryButton(
                        text = "Register Team Now",
                        onClick = onRegister,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "detail_register_button"
                    )
                } else {
                    Text(
                        text = "Registration status: ${tournament.parsedStatus.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = CrimsonPulse, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("$label: ", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = PureWhite, fontWeight = FontWeight.SemiBold)
    }
}
