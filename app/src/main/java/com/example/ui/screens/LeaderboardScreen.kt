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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Tournament
import com.example.data.model.UiState
import com.example.ui.components.LembaEmptyState
import com.example.ui.components.LembaErrorState
import com.example.ui.components.LembaLoadingIndicator
import com.example.ui.components.NeonCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.TeamEmblemBadge
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GoldRank
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverRank

@Composable
fun LeaderboardScreen(
    leaderboardsState: UiState<List<LeaderboardEntry>>,
    tournamentsState: UiState<List<Tournament>>
) {
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    var selectedTournamentId by remember { mutableStateOf("ALL") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedTournamentId == "ALL",
                    onClick = { selectedTournamentId = "ALL" },
                    label = { Text("All Tournaments", style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CarbonSurface,
                        labelColor = CoolSlate,
                        selectedContainerColor = CrimsonNeon,
                        selectedLabelColor = PureWhite
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedTournamentId == "ALL",
                        borderColor = CarbonStroke,
                        selectedBorderColor = CrimsonPulse
                    ),
                    modifier = Modifier.heightIn(min = 40.dp)
                )
            }
            items(tournaments, key = { it.id }) { t ->
                val isSelected = selectedTournamentId == t.id
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTournamentId = t.id },
                    label = { Text(t.name, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeading(title = "MLBB Standings & Points")
            }

            when (leaderboardsState) {
                is UiState.Loading -> item { LembaLoadingIndicator("Loading tournament leaderboard...") }
                is UiState.Error -> item { LembaErrorState(leaderboardsState.message) }
                is UiState.Success -> {
                    val entries = if (selectedTournamentId == "ALL") {
                        leaderboardsState.data
                    } else {
                        leaderboardsState.data.filter { it.tournamentId == selectedTournamentId }
                    }.sortedWith(compareBy<LeaderboardEntry> { it.position }.thenByDescending { it.points })

                    if (entries.isEmpty()) {
                        item {
                            LembaEmptyState(
                                icon = Icons.Default.Leaderboard,
                                title = "No Standings Recorded",
                                subtitle = "Admins update official team points, wins, and losses after matches finish."
                            )
                        }
                    } else {
                        items(entries, key = { it.id }) { entry ->
                            LeaderboardRowCard(entry = entry)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LeaderboardRowCard(entry: LeaderboardEntry) {
    val rankColor = when (entry.position) {
        1L -> GoldRank
        2L -> SilverRank
        3L -> BronzeRank
        else -> CoolSlate
    }

    NeonCard(
        highlightCrimson = entry.position <= 3L,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = rankColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, rankColor),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.width(42.dp)
            ) {
                Text(
                    text = "#${entry.position}",
                    style = MaterialTheme.typography.titleMedium,
                    color = rankColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            TeamEmblemBadge(logoKey = entry.teamLogoKey, size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.teamName,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.tournamentName,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.points} PTS",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrimsonPulse,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${entry.wins}W - ${entry.losses}L (${entry.totalMatches}M)",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldVerified
                )
            }
        }
    }
}
