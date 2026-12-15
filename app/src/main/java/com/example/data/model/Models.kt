package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TournamentStatus(val label: String) {
    UPCOMING("Upcoming"),
    REGISTRATION_OPEN("Registration Open"),
    REGISTRATION_CLOSED("Registration Closed"),
    ONGOING("Ongoing"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): TournamentStatus =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: UPCOMING
    }
}

enum class RegistrationStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): RegistrationStatus =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: PENDING
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    VERIFIED("Verified"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: PENDING
    }
}

enum class AnnouncementPriority(val label: String) {
    NORMAL("Normal"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String?): AnnouncementPriority =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: NORMAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val mobileNumber: String = "",
    val mlbbUserId: String = "",
    val address: String = "",
    val defaultTeamName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Administrator(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val name: String = "",
    val gameName: String = MLBB_GAME_NAME,
    val bannerData: String = BANNER_PRESET_HERO_1,
    val tournamentDate: String = "",
    val registrationDeadline: String = "",
    val matchFormat: String = MATCH_FORMAT_5V5,
    val maxSlots: Long = 16L,
    val availableSlots: Long = 16L,
    val entryFee: Long = 0L,
    val prizePool: String = "",
    val rules: String = "",
    val status: String = TournamentStatus.UPCOMING.label,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: TournamentStatus get() = TournamentStatus.fromRaw(status)

    companion object {
        const val MLBB_GAME_NAME = "Mobile Legends: Bang Bang"
        const val MATCH_FORMAT_5V5 = "5 VS 5"
        const val BANNER_PRESET_HERO_1 = "preset_hero_1"
        const val BANNER_PRESET_HERO_2 = "preset_hero_2"
        const val BANNER_PRESET_CHAMPION = "preset_champion"
    }
}

@Keep
@IgnoreExtraProperties
data class Team(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val teamName: String = "",
    val leaderName: String = "",
    val mobileNumber: String = "",
    val mlbbUserId: String = "",
    val address: String = "",
    val members: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val registrationCode: String = "",
    val leaderName: String = "",
    val mobileNumber: String = "",
    val mlbbUserId: String = "",
    val address: String = "",
    val members: List<String> = emptyList(),
    val registrationStatus: String = RegistrationStatus.PENDING.label,
    val paymentStatus: String = PaymentStatus.PENDING.label,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRegistrationStatus: RegistrationStatus get() = RegistrationStatus.fromRaw(registrationStatus)
    val parsedPaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val registrationId: String = "",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val teamName: String = "",
    val amount: Long = 0L,
    val upiIdUsed: String = "",
    val transactionRef: String = "",
    val screenshotData: String = "",
    val status: String = PaymentStatus.PENDING.label,
    val reviewedBy: String = "",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: PaymentStatus get() = PaymentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "",
    val upiId: String = "",
    val payeeName: String = "",
    val qrImageData: String = "",
    val instructions: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val teamName: String = "",
    val teamLogoKey: String = "shield",
    val position: Long = 1L,
    val points: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val totalMatches: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentResult(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val bannerData: String = Tournament.BANNER_PRESET_CHAMPION,
    val winnerTeam: String = "",
    val runnerUpTeam: String = "",
    val finalResultSummary: String = "",
    val prizePool: String = "",
    val tournamentDate: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = AnnouncementPriority.NORMAL.label,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: AnnouncementPriority get() = AnnouncementPriority.fromRaw(priority)
}
