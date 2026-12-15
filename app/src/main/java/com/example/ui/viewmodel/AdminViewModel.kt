package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Administrator
import com.example.data.model.AnnouncementPriority
import com.example.data.model.Payment
import com.example.data.model.PaymentStatus
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.extractFriendlyFirestoreError
import com.example.data.repository.RegistrationPaymentRepository
import com.example.data.repository.TournamentRepository
import com.example.data.repository.UserAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val tournamentRepo: TournamentRepository,
    private val regPayRepo: RegistrationPaymentRepository,
    private val userAdminRepo: UserAdminRepository
) : ViewModel() {

    private fun <T> Flow<T>.toAdminState(tag: String, fallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("AdminVM:$tag", "Admin stream error", root)
                emit(UiState.Error(root.message ?: fallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val allRegistrations: StateFlow<UiState<List<Registration>>> =
        regPayRepo.observeAllRegistrationsAdmin().toAdminState("regs", "Unable to load registrations.")

    val allPayments: StateFlow<UiState<List<Payment>>> =
        regPayRepo.observeAllPaymentsAdmin().toAdminState("pays", "Unable to load payments.")

    val allUsers: StateFlow<UiState<List<UserProfile>>> =
        userAdminRepo.observeAllUsersAdmin().toAdminState("users", "Unable to load users.")

    val allAdmins: StateFlow<UiState<List<Administrator>>> =
        userAdminRepo.observeAllAdministrators().toAdminState("admins", "Unable to load administrators.")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _adminFeedback = MutableStateFlow<String?>(null)
    val adminFeedback: StateFlow<String?> = _adminFeedback.asStateFlow()

    fun consumeAdminFeedback() {
        _adminFeedback.value = null
    }

    fun upsertTournament(
        tournamentId: String?,
        name: String,
        bannerData: String,
        tournamentDate: String,
        registrationDeadline: String,
        maxSlots: Long,
        availableSlots: Long,
        entryFee: Long,
        prizePool: String,
        rules: String,
        status: TournamentStatus,
        featured: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.upsertTournament(
                tournamentId, name, bannerData, tournamentDate, registrationDeadline,
                maxSlots, availableSlots, entryFee, prizePool, rules, status, featured
            )
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { if (tournamentId == null) "Tournament created." else "Tournament updated." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to save tournament.") }
            )
        }
    }

    fun deleteTournament(tournamentId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.deleteTournament(tournamentId)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Tournament deleted." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to delete tournament.") }
            )
        }
    }

    fun reviewRegistrationAndPayment(
        registrationId: String,
        tournamentId: String,
        newRegistrationStatus: RegistrationStatus,
        newPaymentStatus: PaymentStatus,
        reviewNote: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = regPayRepo.reviewRegistrationAndPayment(
                registrationId, tournamentId, newRegistrationStatus, newPaymentStatus, reviewNote
            )
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Registration updated to ${newRegistrationStatus.label}." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to update registration.") }
            )
        }
    }

    fun savePaymentConfig(
        upiId: String,
        payeeName: String,
        qrImageData: String,
        instructions: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.savePaymentConfig(upiId, payeeName, qrImageData, instructions)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "UPI payment configuration saved." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to save payment config.") }
            )
        }
    }

    fun upsertLeaderboardEntry(
        entryId: String?,
        tournamentId: String,
        tournamentName: String,
        teamName: String,
        teamLogoKey: String,
        position: Long,
        points: Long,
        wins: Long,
        losses: Long,
        totalMatches: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.upsertLeaderboardEntry(
                entryId, tournamentId, tournamentName, teamName, teamLogoKey,
                position, points, wins, losses, totalMatches
            )
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Leaderboard standing saved." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to save leaderboard entry.") }
            )
        }
    }

    fun deleteLeaderboardEntry(entryId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.deleteLeaderboardEntry(entryId)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Leaderboard entry deleted." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to delete entry.") }
            )
        }
    }

    fun saveTournamentResult(
        tournamentId: String,
        tournamentName: String,
        bannerData: String,
        winnerTeam: String,
        runnerUpTeam: String,
        finalResultSummary: String,
        prizePool: String,
        tournamentDate: String,
        markCompleted: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.saveTournamentResult(
                tournamentId, tournamentName, bannerData, winnerTeam, runnerUpTeam,
                finalResultSummary, prizePool, tournamentDate, markCompleted
            )
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Final tournament result published." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to publish result.") }
            )
        }
    }

    fun upsertAnnouncement(
        announcementId: String?,
        title: String,
        message: String,
        priority: AnnouncementPriority,
        pinned: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.upsertAnnouncement(announcementId, title, message, priority, pinned)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Announcement published." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to publish announcement.") }
            )
        }
    }

    fun deleteAnnouncement(announcementId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.deleteAnnouncement(announcementId)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Announcement deleted." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to delete announcement.") }
            )
        }
    }

    fun grantAdminRole(user: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = userAdminRepo.grantAdminRole(user)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Admin role granted to ${user.displayName}." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to grant admin role.") }
            )
        }
    }

    fun revokeAdminRole(uid: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = userAdminRepo.revokeAdminRole(uid)
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Admin role revoked." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to revoke admin role.") }
            )
        }
    }

    fun seedStarterSeason() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = tournamentRepo.seedStarterSeasonData()
            _isBusy.value = false
            _adminFeedback.value = res.fold(
                onSuccess = { "Starter MLBB 5v5 season initialized!" },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to initialize starter season.") }
            )
        }
    }
}
