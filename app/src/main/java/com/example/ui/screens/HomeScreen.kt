package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.ui.components.LembaEmptyState
import com.example.ui.components.LembaErrorState
import com.example.ui.components.LembaLoadingIndicator
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusBadge
import com.example.ui.components.TournamentBannerImage
import com.example.ui.components.tournamentStatusColor
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite

@Composable
fun HomeScreen(
    tournamentsState: UiState<List<Tournament>>,
    announcementsState: UiState<List<Announcement>>,
    resultsState: UiState<List<TournamentResult>>,
    onOpenTournamentDetails: (Tournament) -> Unit,
    onQuickRegister: (Tournament?) -> Unit,
    onViewAllTournaments: () -> Unit,
    onViewCompletedTournaments: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            HomeArenaHeroCard(
                tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty(),
                onQuickRegister = onQuickRegister,
                onViewAllTournaments = onViewAllTournaments
            )
        }

        // Featured Upcoming & Open Tournaments
        item {
            SectionHeading(
                title = "Featured Tournaments",
                actionLabel = "View All",
                onActionClick = onViewAllTournaments
            )
        }

        item {
            when (tournamentsState) {
                is UiState.Loading -> LembaLoadingIndicator("Loading MLBB tournaments...")
                is UiState.Error -> LembaErrorState(tournamentsState.message)
                is UiState.Success -> {
                    val featured = tournamentsState.data
                        .filter { it.featured || it.parsedStatus == TournamentStatus.REGISTRATION_OPEN }
                        .ifEmpty { tournamentsState.data.take(3) }
                    if (featured.isEmpty()) {
                        LembaEmptyState(
                            icon = Icons.Default.SportsEsports,
                            title = "No Featured Tournaments Yet",
                            subtitle = "Check back soon or ask the organizer to publish the new MLBB 5v5 season."
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featured, key = { it.id }) { tournament ->
                                FeaturedTournamentCard(
                                    tournament = tournament,
                                    onClick = { onOpenTournamentDetails(tournament) },
                                    onRegister = { onQuickRegister(tournament) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Registration Open Tournaments
        item {
            SectionHeading(
                title = "Registration Open",
                actionLabel = "All Open",
                onActionClick = onViewAllTournaments
            )
        }

        val openTournaments = (tournamentsState as? UiState.Success)?.data
            ?.filter { it.parsedStatus == TournamentStatus.REGISTRATION_OPEN }
            .orEmpty()

        if (tournamentsState is UiState.Success) {
            if (openTournaments.isEmpty()) {
                item {
                    LembaEmptyState(
                        icon = Icons.Default.Groups,
                        title = "No Open Registrations Right Now",
                        subtitle = "Upcoming MLBB 5v5 cups will appear here as soon as slots open."
                    )
                }
            } else {
                items(openTournaments, key = { "open_${it.id}" }) { tournament ->
                    OpenRegistrationRowCard(
                        tournament = tournament,
                        onOpenDetails = { onOpenTournamentDetails(tournament) },
                        onQuickRegister = { onQuickRegister(tournament) }
                    )
                }
            }
        }

        // Upcoming Schedule
        item {
            SectionHeading(title = "Upcoming Schedule")
        }

        val upcomingList = (tournamentsState as? UiState.Success)?.data
            ?.filter {
                it.parsedStatus == TournamentStatus.UPCOMING ||
                    it.parsedStatus == TournamentStatus.REGISTRATION_OPEN
            }
            .orEmpty()

        if (tournamentsState is UiState.Success) {
            if (upcomingList.isEmpty()) {
                item {
                    LembaEmptyState(
                        icon = Icons.Default.CalendarMonth,
                        title = "Schedule Updating",
                        subtitle = "Upcoming match dates will be posted by the LEMBAOFFIAL organizers."
                    )
                }
            } else {
                items(upcomingList.take(4), key = { "sched_${it.id}" }) { tournament ->
                    ScheduleItemCard(
                        tournament = tournament,
                        onClick = { onOpenTournamentDetails(tournament) }
                    )
                }
            }
        }

        // Recently Completed Tournaments
        item {
            SectionHeading(
                title = "Recently Completed",
                actionLabel = "Archive",
                onActionClick = onViewCompletedTournaments
            )
        }

        item {
            when (resultsState) {
                is UiState.Loading -> LembaLoadingIndicator("Loading recent champions...")
                is UiState.Error -> LembaErrorState(resultsState.message)
                is UiState.Success -> {
                    if (resultsState.data.isEmpty()) {
                        LembaEmptyState(
                            icon = Icons.Default.EmojiEvents,
                            title = "No Completed Results Yet",
                            subtitle = "Final winners and prize distributions appear here once a tournament concludes."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            resultsState.data.take(2).forEach { result ->
                                CompletedHighlightCard(result = result, onClick = onViewCompletedTournaments)
                            }
                        }
                    }
                }
            }
        }

        // Latest Announcements
        item {
            SectionHeading(title = "Latest Announcements")
        }

        when (announcementsState) {
            is UiState.Loading -> item { LembaLoadingIndicator("Loading announcements...") }
            is UiState.Error -> item { LembaErrorState(announcementsState.message) }
            is UiState.Success -> {
                if (announcementsState.data.isEmpty()) {
                    item {
                        LembaEmptyState(
                            icon = Icons.Default.Campaign,
                            title = "No Announcements",
                            subtitle = "Official tournament notices and rule updates will show up here."
                        )
                    }
                } else {
                    items(announcementsState.data.take(5), key = { it.id }) { ann ->
                        AnnouncementCard(announcement = ann)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HomeArenaHeroCard(
    tournaments: List<Tournament>,
    onQuickRegister: (Tournament?) -> Unit,
    onViewAllTournaments: () -> Unit
) {
    val openCount = tournaments.count { it.parsedStatus == TournamentStatus.REGISTRATION_OPEN }
    val firstOpen = tournaments.firstOrNull {
        it.parsedStatus == TournamentStatus.REGISTRATION_OPEN && it.availableSlots > 0L
    }

    NeonCard(
        highlightCrimson = true,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(label = "MLBB 5 VS 5 OFFICIAL", color = CrimsonPulse)
            Text(
                text = "$openCount OPEN NOW",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldVerified
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "DOMINATE THE LAND OF DAWN",
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Official Mobile Legends: Bang Bang 5v5 tournaments by LEMBAOFFIAL. Assemble your squad and claim the championship.",
            style = MaterialTheme.typography.bodyMedium,
            color = CoolSlate
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeonPrimaryButton(
                text = "Quick Register",
                onClick = { onQuickRegister(firstOpen) },
                icon = Icons.Default.Bolt,
                modifier = Modifier.weight(1f),
                testTag = "home_quick_register_button"
            )
            NeonOutlinedButton(
                text = "Tournaments",
                onClick = onViewAllTournaments,
                modifier = Modifier.weight(1f),
                testTag = "home_view_all_tournaments_button"
            )
        }
    }
}

@Composable
private fun FeaturedTournamentCard(
    tournament: Tournament,
    onClick: () -> Unit,
    onRegister: () -> Unit
) {
    NeonCard(
        highlightCrimson = tournament.parsedStatus == TournamentStatus.REGISTRATION_OPEN,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.width(292.dp)
    ) {
        Box {
            TournamentBannerImage(
                bannerData = tournament.bannerData,
                contentDescription = tournament.name,
                height = 148.dp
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
                    .padding(10.dp)
            ) {
                Text(
                    text = tournament.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Prize Pool: ${tournament.prizePool}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberPending
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tournament.tournamentDate,
                style = MaterialTheme.typography.bodySmall,
                color = CoolSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (tournament.entryFee == 0L) "FREE" else "₹${tournament.entryFee}",
                style = MaterialTheme.typography.labelLarge,
                color = CrimsonPulse
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        val slotRatio = if (tournament.maxSlots > 0) {
            ((tournament.maxSlots - tournament.availableSlots).toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
        } else 0f
        LinearProgressIndicator(
            progress = { slotRatio },
            color = CrimsonNeon,
            trackColor = CarbonElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${tournament.availableSlots} / ${tournament.maxSlots} slots available",
            style = MaterialTheme.typography.bodySmall,
            color = CoolSlate
        )
        if (tournament.parsedStatus == TournamentStatus.REGISTRATION_OPEN && tournament.availableSlots > 0L) {
            Spacer(modifier = Modifier.height(10.dp))
            NeonPrimaryButton(
                text = "Register Now",
                onClick = onRegister,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OpenRegistrationRowCard(
    tournament: Tournament,
    onOpenDetails: () -> Unit,
    onQuickRegister: () -> Unit
) {
    NeonCard(onClick = onOpenDetails) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tournament.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${tournament.tournamentDate} • Deadline: ${tournament.registrationDeadline}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSlate
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(
                label = if (tournament.entryFee == 0L) "FREE" else "₹${tournament.entryFee}",
                color = AmberPending
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prize: ${tournament.prizePool} • ${tournament.availableSlots} slots left",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldVerified
            )
            if (tournament.availableSlots > 0L) {
                NeonPrimaryButton(
                    text = "Register",
                    onClick = onQuickRegister
                )
            } else {
                StatusBadge(label = "SLOTS FULL", color = CrimsonPulse)
            }
        }
    }
}

@Composable
private fun ScheduleItemCard(
    tournament: Tournament,
    onClick: () -> Unit
) {
    NeonCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(CrimsonNeon, CrimsonDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = PureWhite)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(tournament.name, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    Text(
                        text = "${tournament.tournamentDate} • ${tournament.matchFormat}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolSlate
                    )
                }
            }
            StatusBadge(
                label = tournament.parsedStatus.label,
                color = tournamentStatusColor(tournament.parsedStatus)
            )
        }
    }
}

@Composable
private fun CompletedHighlightCard(
    result: TournamentResult,
    onClick: () -> Unit
) {
    NeonCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(result.tournamentName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Winner: ${result.winnerTeam}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberPending
                )
                Text(
                    text = "Runner-Up: ${result.runnerUpTeam} • Prize: ${result.prizePool}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSlate
                )
            }
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "Champion",
                tint = AmberPending,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun AnnouncementCard(announcement: Announcement) {
    val isUrgent = announcement.parsedPriority == AnnouncementPriority.URGENT
    NeonCard(highlightCrimson = isUrgent || announcement.pinned) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = if (isUrgent) CrimsonNeon else AmberPending,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }
            if (isUrgent || announcement.pinned) {
                StatusBadge(
                    label = if (isUrgent) "URGENT" else "PINNED",
                    color = if (isUrgent) CrimsonNeon else AmberPending
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = announcement.message,
            style = MaterialTheme.typography.bodyMedium,
            color = CoolSlate
        )
    }
}
