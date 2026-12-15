package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PaymentConfig
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
import com.example.data.model.TournamentStatus
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> observeCollection(
        collectionName: String,
        clazz: Class<T>,
        sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(collectionName)
                .snapshots()
                .map { snap ->
                    sorter(snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeTournaments(): Flow<List<Tournament>> =
        observeCollection("tournaments", Tournament::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        observeCollection("announcements", Announcement::class.java) { list ->
            list.sortedWith(
                compareByDescending<Announcement> { it.pinned }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }

    fun observeLeaderboards(): Flow<List<LeaderboardEntry>> =
        observeCollection("leaderboards", LeaderboardEntry::class.java) { list ->
            list.sortedWith(
                compareBy<LeaderboardEntry> { it.position }
                    .thenByDescending { it.points }
            )
        }

    fun observeTournamentResults(): Flow<List<TournamentResult>> =
        observeCollection("tournament_results", TournamentResult::class.java) { list ->
            list.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observePaymentConfig(): Flow<PaymentConfig?> = flow {
        val uid = requireUserId()
        val path = "payment_config/default"
        emitAll(
            db.collection("payment_config").document("default")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertTournament(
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
    ): Result<String> {
        var docPath = "tournaments/${tournamentId ?: "new"}"
        return try {
            requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 3..100) { "Tournament name must be 3-100 characters." }
            require(tournamentDate.trim().length in 3..60) { "Tournament date is required (3-60 chars)." }
            require(registrationDeadline.trim().length in 3..60) { "Registration deadline is required (3-60 chars)." }
            require(maxSlots in 2L..256L) { "Maximum slots must be between 2 and 256." }
            require(availableSlots in 0L..maxSlots) { "Available slots must be between 0 and $maxSlots." }
            require(entryFee in 0L..100_000L) { "Entry fee must be between 0 and 100,000." }
            require(prizePool.trim().length in 1..60) { "Prize pool is required." }
            require(rules.trim().length in 5..4000) { "Tournament rules must be at least 5 characters." }
            val safeBanner = bannerData.ifBlank { Tournament.BANNER_PRESET_HERO_1 }
            require(safeBanner.length <= 350_000) { "Banner image exceeds size limit." }

            val docRef = if (tournamentId.isNullOrBlank()) {
                db.collection("tournaments").document()
            } else {
                db.collection("tournaments").document(tournamentId)
            }
            docPath = docRef.path

            val baseFields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "gameName" to Tournament.MLBB_GAME_NAME,
                "bannerData" to safeBanner,
                "tournamentDate" to tournamentDate.trim(),
                "registrationDeadline" to registrationDeadline.trim(),
                "matchFormat" to Tournament.MATCH_FORMAT_5V5,
                "maxSlots" to maxSlots,
                "availableSlots" to availableSlots,
                "entryFee" to entryFee,
                "prizePool" to prizePool.trim(),
                "rules" to rules.trim(),
                "status" to status.label,
                "featured" to featured,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (tournamentId.isNullOrBlank()) {
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            } else {
                docRef.update(baseFields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val docPath = "tournaments/$tournamentId"
        return try {
            requireUserId()
            require(tournamentId.isNotBlank()) { "Tournament ID cannot be blank." }
            db.collection("tournaments").document(tournamentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePaymentConfig(
        upiId: String,
        payeeName: String,
        qrImageData: String,
        instructions: String
    ): Result<Unit> {
        val docPath = "payment_config/default"
        return try {
            requireUserId()
            require(upiId.trim().length in 3..100) { "Valid UPI ID is required (3-100 chars)." }
            require(payeeName.trim().length in 2..80) { "Payee name is required (2-80 chars)." }
            require(qrImageData.length <= 350_000) { "QR image exceeds size limit." }
            require(instructions.trim().length <= 1000) { "Instructions must be under 1000 characters." }

            val payload = mapOf(
                "upiId" to upiId.trim(),
                "payeeName" to payeeName.trim(),
                "qrImageData" to qrImageData,
                "instructions" to instructions.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("payment_config").document("default").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertLeaderboardEntry(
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
    ): Result<Unit> {
        var docPath = "leaderboards/${entryId ?: "new"}"
        return try {
            requireUserId()
            require(tournamentId.isNotBlank()) { "Select a tournament." }
            require(tournamentName.trim().length in 3..100) { "Tournament name invalid." }
            require(teamName.trim().length in 2..50) { "Team name must be 2-50 characters." }
            require(position in 1L..256L) { "Position must be 1-256." }
            require(points in 0L..100_000L) { "Points must be 0-100,000." }
            require(wins >= 0L && losses >= 0L && totalMatches >= 0L) { "Match counts cannot be negative." }

            val docRef = if (entryId.isNullOrBlank()) {
                db.collection("leaderboards").document()
            } else {
                db.collection("leaderboards").document(entryId)
            }
            docPath = docRef.path
            val payload = mapOf(
                "tournamentId" to tournamentId,
                "tournamentName" to tournamentName.trim(),
                "teamName" to teamName.trim(),
                "teamLogoKey" to teamLogoKey.ifBlank { "shield" },
                "position" to position,
                "points" to points,
                "wins" to wins,
                "losses" to losses,
                "totalMatches" to totalMatches,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLeaderboardEntry(entryId: String): Result<Unit> {
        val docPath = "leaderboards/$entryId"
        return try {
            requireUserId()
            db.collection("leaderboards").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTournamentResult(
        tournamentId: String,
        tournamentName: String,
        bannerData: String,
        winnerTeam: String,
        runnerUpTeam: String,
        finalResultSummary: String,
        prizePool: String,
        tournamentDate: String,
        markTournamentCompleted: Boolean = true
    ): Result<Unit> {
        val docPath = "tournament_results/$tournamentId"
        return try {
            requireUserId()
            require(tournamentId.isNotBlank()) { "Tournament is required." }
            require(winnerTeam.trim().length in 2..60) { "Winner team name is required." }
            require(runnerUpTeam.trim().length in 2..60) { "Runner-up team name is required." }
            require(finalResultSummary.trim().length in 2..500) { "Final result summary is required." }

            val batch = db.batch()
            val resultRef = db.collection("tournament_results").document(tournamentId)
            batch.set(
                resultRef,
                mapOf(
                    "tournamentId" to tournamentId,
                    "tournamentName" to tournamentName.trim(),
                    "bannerData" to bannerData.ifBlank { Tournament.BANNER_PRESET_CHAMPION },
                    "winnerTeam" to winnerTeam.trim(),
                    "runnerUpTeam" to runnerUpTeam.trim(),
                    "finalResultSummary" to finalResultSummary.trim(),
                    "prizePool" to prizePool.trim(),
                    "tournamentDate" to tournamentDate.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (markTournamentCompleted) {
                batch.update(
                    db.collection("tournaments").document(tournamentId),
                    mapOf(
                        "status" to TournamentStatus.COMPLETED.label,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertAnnouncement(
        announcementId: String?,
        title: String,
        message: String,
        priority: AnnouncementPriority,
        pinned: Boolean
    ): Result<Unit> {
        var docPath = "announcements/${announcementId ?: "new"}"
        return try {
            requireUserId()
            require(title.trim().length in 3..120) { "Title must be 3-120 characters." }
            require(message.trim().length in 3..2000) { "Message must be 3-2000 characters." }

            val docRef = if (announcementId.isNullOrBlank()) {
                db.collection("announcements").document()
            } else {
                db.collection("announcements").document(announcementId)
            }
            docPath = docRef.path

            val fields = mutableMapOf<String, Any>(
                "title" to title.trim(),
                "message" to message.trim(),
                "priority" to priority.label,
                "pinned" to pinned,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (announcementId.isNullOrBlank()) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val docPath = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterSeasonData(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val t1Ref = db.collection("tournaments").document("lemba_mlbb_masters_s1")
            val t2Ref = db.collection("tournaments").document("lemba_challenger_open")
            val t3Ref = db.collection("tournaments").document("lemba_founders_cup")

            batch.set(
                t1Ref,
                mapOf(
                    "name" to "LEMBAOFFIAL MLBB Masters S1",
                    "gameName" to Tournament.MLBB_GAME_NAME,
                    "bannerData" to Tournament.BANNER_PRESET_HERO_1,
                    "tournamentDate" to "Jan 18, 2027 • 18:00 IST",
                    "registrationDeadline" to "Jan 16, 2027 • 23:59 IST",
                    "matchFormat" to Tournament.MATCH_FORMAT_5V5,
                    "maxSlots" to 16L,
                    "availableSlots" to 14L,
                    "entryFee" to 300L,
                    "prizePool" to "₹25,000",
                    "rules" to "1. Strictly 5v5 MLBB Draft Pick.\n2. Only registered roster members may play.\n3. Check-in 20 minutes before match time.\n4. Any exploits or toxicity lead to immediate disqualification.",
                    "status" to TournamentStatus.REGISTRATION_OPEN.label,
                    "featured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                t2Ref,
                mapOf(
                    "name" to "LEMBAOFFIAL Rising Squads Cup",
                    "gameName" to Tournament.MLBB_GAME_NAME,
                    "bannerData" to Tournament.BANNER_PRESET_HERO_2,
                    "tournamentDate" to "Feb 02, 2027 • 19:00 IST",
                    "registrationDeadline" to "Jan 30, 2027 • 22:00 IST",
                    "matchFormat" to Tournament.MATCH_FORMAT_5V5,
                    "maxSlots" to 32L,
                    "availableSlots" to 32L,
                    "entryFee" to 150L,
                    "prizePool" to "₹12,000",
                    "rules" to "1. 5v5 Standard MLBB Tournament Mode.\n2. Single Elimination until Semifinals (BO3 Finals).\n3. Screenshots of post-match results must be kept by team captains.",
                    "status" to TournamentStatus.UPCOMING.label,
                    "featured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                t3Ref,
                mapOf(
                    "name" to "LEMBAOFFIAL Crimson Invitational",
                    "gameName" to Tournament.MLBB_GAME_NAME,
                    "bannerData" to Tournament.BANNER_PRESET_CHAMPION,
                    "tournamentDate" to "Nov 28, 2026",
                    "registrationDeadline" to "Nov 25, 2026",
                    "matchFormat" to Tournament.MATCH_FORMAT_5V5,
                    "maxSlots" to 16L,
                    "availableSlots" to 0L,
                    "entryFee" to 250L,
                    "prizePool" to "₹20,000",
                    "rules" to "Completed 5v5 MLBB Invitational tournament.",
                    "status" to TournamentStatus.COMPLETED.label,
                    "featured" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("tournament_results").document("lemba_founders_cup"),
                mapOf(
                    "tournamentId" to "lemba_founders_cup",
                    "tournamentName" to "LEMBAOFFIAL Crimson Invitational",
                    "bannerData" to Tournament.BANNER_PRESET_CHAMPION,
                    "winnerTeam" to "Crimson Vanguard",
                    "runnerUpTeam" to "Shadow Phantoms",
                    "finalResultSummary" to "Grand Finals BO5: Crimson Vanguard defeated Shadow Phantoms 3-1",
                    "prizePool" to "₹20,000",
                    "tournamentDate" to "Nov 28, 2026",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("leaderboards").document("lb_vanguard"),
                mapOf(
                    "tournamentId" to "lemba_founders_cup",
                    "tournamentName" to "LEMBAOFFIAL Crimson Invitational",
                    "teamName" to "Crimson Vanguard",
                    "teamLogoKey" to "phoenix",
                    "position" to 1L,
                    "points" to 30L,
                    "wins" to 10L,
                    "losses" to 1L,
                    "totalMatches" to 11L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("leaderboards").document("lb_phantoms"),
                mapOf(
                    "tournamentId" to "lemba_founders_cup",
                    "tournamentName" to "LEMBAOFFIAL Crimson Invitational",
                    "teamName" to "Shadow Phantoms",
                    "teamLogoKey" to "blade",
                    "position" to 2L,
                    "points" to 24L,
                    "wins" to 8L,
                    "losses" to 3L,
                    "totalMatches" to 11L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("payment_config").document("default"),
                mapOf(
                    "upiId" to "lembaoffial@upi",
                    "payeeName" to "LEMBAOFFIAL Esports",
                    "qrImageData" to "",
                    "instructions" to "Pay the exact entry fee via any UPI app, enter the 12-digit UTR/Transaction Reference, and attach your payment screenshot.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("announcements").document("ann_welcome_s1"),
                mapOf(
                    "title" to "MLBB Masters Season 1 Registrations Open!",
                    "message" to "Gather your 5-player squad and lock in your slot before Jan 16. Verify UPI payment screenshots inside your registration flow.",
                    "priority" to AnnouncementPriority.URGENT.label,
                    "pinned" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "starter_season_seed")
            Result.failure(e)
        }
    }
}
