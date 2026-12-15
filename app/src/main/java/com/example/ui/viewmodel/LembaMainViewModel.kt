package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Announcement
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Payment
import com.example.data.model.PaymentConfig
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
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

class LembaMainViewModel(
    private val tournamentRepo: TournamentRepository,
    private val regPayRepo: RegistrationPaymentRepository,
    private val userAdminRepo: UserAdminRepository,
    val currentUserId: String
) : ViewModel() {

    init {
        viewModelScope.launch {
            userAdminRepo.ensureUserProfile()
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("LembaMainVM:$tag", "Stream error", rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        tournamentRepo.observeTournaments().toUiStateFlow("tournaments", "Unable to load tournaments.")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        tournamentRepo.observeAnnouncements().toUiStateFlow("announcements", "Unable to load announcements.")

    val leaderboardsState: StateFlow<UiState<List<LeaderboardEntry>>> =
        tournamentRepo.observeLeaderboards().toUiStateFlow("leaderboards", "Unable to load leaderboards.")

    val resultsState: StateFlow<UiState<List<TournamentResult>>> =
        tournamentRepo.observeTournamentResults().toUiStateFlow("results", "Unable to load tournament results.")

    val paymentConfigState: StateFlow<PaymentConfig?> =
        tournamentRepo.observePaymentConfig()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        userAdminRepo.observeUserProfile(currentUserId).toUiStateFlow("profile", "Unable to load profile.")

    val userRegistrationsState: StateFlow<UiState<List<Registration>>> =
        regPayRepo.observeUserRegistrations(currentUserId).toUiStateFlow("userRegs", "Unable to load registrations.")

    val userPaymentsState: StateFlow<UiState<List<Payment>>> =
        regPayRepo.observeUserPayments(currentUserId).toUiStateFlow("userPays", "Unable to load payment records.")

    val isAdmin: StateFlow<Boolean> =
        userAdminRepo.observeIsAdmin(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = false
            )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _confirmedRegistration = MutableStateFlow<Registration?>(null)
    val confirmedRegistration: StateFlow<Registration?> = _confirmedRegistration.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun consumeFeedback() {
        _feedbackMessage.value = null
    }

    fun clearConfirmedRegistration() {
        _confirmedRegistration.value = null
    }

    fun updateProfile(
        displayName: String,
        mobileNumber: String,
        mlbbUserId: String,
        address: String,
        defaultTeamName: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = userAdminRepo.updateUserProfile(
                userId = currentUserId,
                displayName = displayName,
                mobileNumber = mobileNumber,
                mlbbUserId = mlbbUserId,
                address = address,
                defaultTeamName = defaultTeamName
            )
            _isSubmitting.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Profile updated successfully." },
                onFailure = { extractFriendlyFirestoreError(it, "Failed to update profile.") }
            )
        }
    }

    fun submitTeamRegistration(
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
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = regPayRepo.submitTeamRegistrationAndPayment(
                tournamentId = tournamentId,
                leaderName = leaderName,
                teamName = teamName,
                mobileNumber = mobileNumber,
                mlbbUserId = mlbbUserId,
                address = address,
                members = members,
                upiIdUsed = upiIdUsed,
                transactionRef = transactionRef,
                screenshotData = screenshotData
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = { reg ->
                    _confirmedRegistration.value = reg
                    _feedbackMessage.value = "Registration submitted! ID: ${reg.registrationCode}"
                },
                onFailure = { error ->
                    _feedbackMessage.value = extractFriendlyFirestoreError(error, "Registration failed.")
                }
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
