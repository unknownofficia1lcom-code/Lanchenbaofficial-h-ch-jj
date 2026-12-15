package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Payment
import com.example.data.model.PaymentStatus
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.Team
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

class RegistrationPaymentRepository(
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

    fun observeUserRegistrations(userId: String): Flow<List<Registration>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("registrations")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "registrations")
                    }
                    throw error
                }
        )
    }

    fun observeUserPayments(userId: String): Flow<List<Payment>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("payments")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "payments")
                    }
                    throw error
                }
        )
    }

    fun observeUserTeams(userId: String): Flow<List<Team>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("teams")
                .whereEqualTo("ownerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Team::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "teams")
                    }
                    throw error
                }
        )
    }

    fun observeAllRegistrationsAdmin(): Flow<List<Registration>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("registrations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "registrations")
                    }
                    throw error
                }
        )
    }

    fun observeAllPaymentsAdmin(): Flow<List<Payment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "payments")
                    }
                    throw error
                }
        )
    }

    suspend fun submitTeamRegistrationAndPayment(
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
    ): Result<Registration> {
        var docPath = "registrations"
        return try {
            val uid = requireUserId()
            val cleanLeader = leaderName.trim()
            val cleanTeam = teamName.trim()
            val cleanMobile = mobileNumber.trim()
            val cleanMlbbId = mlbbUserId.trim()
            val cleanAddress = address.trim()
            val cleanMembers = members.map { it.trim() }.filter { it.isNotBlank() }.take(7)
            val cleanUtr = transactionRef.trim()

            require(tournamentId.isNotBlank()) { "Please select a tournament." }
            require(cleanLeader.length in 2..60) { "Leader name must be 2-60 characters." }
            require(cleanTeam.length in 2..50) { "Team name must be 2-50 characters." }
            require(cleanMobile.length in 6..20) { "Enter a valid mobile number." }
            require(cleanMlbbId.length in 3..40) { "Enter a valid MLBB User ID." }
            require(cleanAddress.length in 3..200) { "Address must be 3-200 characters." }
            require(cleanMembers.isNotEmpty() && cleanMembers.size <= 7) { "Add 1 to 7 team members." }
            require(cleanUtr.length in 3..80) { "Enter your transaction/UTR reference (min 3 chars)." }
            require(screenshotData.length <= 350_000) { "Payment screenshot exceeds size limit." }

            val teamSlug = buildSafeSlug(cleanTeam)
            val regId = "${tournamentId}__${teamSlug}".take(128)
            val teamId = "${uid.take(16)}__${teamSlug}".take(128)
            val paymentId = "pay_${regId}".take(128)
            docPath = "registrations/$regId"

            val regCode = "LMB-" + (100000 + Random.nextInt(900000)).toString()
            val tournamentRef = db.collection("tournaments").document(tournamentId)
            val registrationRef = db.collection("registrations").document(regId)
            val teamRef = db.collection("teams").document(teamId)
            val paymentRef = db.collection("payments").document(paymentId)

            val createdRegistration = db.runTransaction { tx ->
                val tournamentSnap = tx.get(tournamentRef)
                if (!tournamentSnap.exists()) {
                    throw IllegalStateException("Selected tournament no longer exists.")
                }
                val status = tournamentSnap.getString("status") ?: ""
                if (status != TournamentStatus.REGISTRATION_OPEN.label) {
                    throw IllegalStateException("Registration is not currently open for this tournament.")
                }
                val availableSlots = tournamentSnap.getLong("availableSlots") ?: 0L
                if (availableSlots <= 0L) {
                    throw IllegalStateException("No available team slots remaining.")
                }
                val entryFee = tournamentSnap.getLong("entryFee") ?: 0L
                val tournamentName = tournamentSnap.getString("name") ?: "MLBB Tournament"
                if (entryFee > 0L && screenshotData.isBlank()) {
                    throw IllegalArgumentException("Please attach your UPI payment screenshot.")
                }

                val existingReg = tx.get(registrationRef)
                if (existingReg.exists()) {
                    throw IllegalStateException("Team \"$cleanTeam\" is already registered for $tournamentName.")
                }

                val existingTeam = tx.get(teamRef)
                if (existingTeam.exists()) {
                    tx.update(
                        teamRef,
                        mapOf(
                            "teamName" to cleanTeam,
                            "leaderName" to cleanLeader,
                            "mobileNumber" to cleanMobile,
                            "mlbbUserId" to cleanMlbbId,
                            "address" to cleanAddress,
                            "members" to cleanMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        teamRef,
                        mapOf(
                            "ownerUid" to uid,
                            "teamName" to cleanTeam,
                            "leaderName" to cleanLeader,
                            "mobileNumber" to cleanMobile,
                            "mlbbUserId" to cleanMlbbId,
                            "address" to cleanAddress,
                            "members" to cleanMembers,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val regPayload = mapOf(
                    "userId" to uid,
                    "tournamentId" to tournamentId,
                    "tournamentName" to tournamentName,
                    "teamId" to teamId,
                    "teamName" to cleanTeam,
                    "registrationCode" to regCode,
                    "leaderName" to cleanLeader,
                    "mobileNumber" to cleanMobile,
                    "mlbbUserId" to cleanMlbbId,
                    "address" to cleanAddress,
                    "members" to cleanMembers,
                    "registrationStatus" to RegistrationStatus.PENDING.label,
                    "paymentStatus" to PaymentStatus.PENDING.label,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(registrationRef, regPayload)

                val payPayload = mapOf(
                    "userId" to uid,
                    "registrationId" to regId,
                    "tournamentId" to tournamentId,
                    "tournamentName" to tournamentName,
                    "teamName" to cleanTeam,
                    "amount" to entryFee,
                    "upiIdUsed" to upiIdUsed.trim().take(100),
                    "transactionRef" to cleanUtr,
                    "screenshotData" to screenshotData,
                    "status" to PaymentStatus.PENDING.label,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(paymentRef, payPayload)

                tx.update(
                    tournamentRef,
                    mapOf(
                        "availableSlots" to (availableSlots - 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                Registration(
                    id = regId,
                    userId = uid,
                    tournamentId = tournamentId,
                    tournamentName = tournamentName,
                    teamId = teamId,
                    teamName = cleanTeam,
                    registrationCode = regCode,
                    leaderName = cleanLeader,
                    mobileNumber = cleanMobile,
                    mlbbUserId = cleanMlbbId,
                    address = cleanAddress,
                    members = cleanMembers,
                    registrationStatus = RegistrationStatus.PENDING.label,
                    paymentStatus = PaymentStatus.PENDING.label
                )
            }.await()

            Result.success(createdRegistration)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewRegistrationAndPayment(
        registrationId: String,
        tournamentId: String,
        newRegistrationStatus: RegistrationStatus,
        newPaymentStatus: PaymentStatus,
        reviewNote: String
    ): Result<Unit> {
        val regPath = "registrations/$registrationId"
        return try {
            val adminUid = requireUserId()
            val regRef = db.collection("registrations").document(registrationId)
            val payRef = db.collection("payments").document("pay_$registrationId")
            val tournRef = db.collection("tournaments").document(tournamentId)

            db.runTransaction { tx ->
                val regSnap = tx.get(regRef)
                if (!regSnap.exists()) throw IllegalStateException("Registration not found.")
                val prevRegStatus = RegistrationStatus.fromRaw(regSnap.getString("registrationStatus"))
                val paySnap = tx.get(payRef)
                val tournSnap = tx.get(tournRef)

                tx.update(
                    regRef,
                    mapOf(
                        "registrationStatus" to newRegistrationStatus.label,
                        "paymentStatus" to newPaymentStatus.label,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (paySnap.exists()) {
                    tx.update(
                        payRef,
                        mapOf(
                            "status" to newPaymentStatus.label,
                            "reviewedBy" to adminUid,
                            "reviewNote" to reviewNote.trim().take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Restore slot if transitioning into Rejected from non-Rejected, or consume if re-approved from Rejected
                if (tournSnap.exists()) {
                    val maxSlots = tournSnap.getLong("maxSlots") ?: 16L
                    val currentAvail = tournSnap.getLong("availableSlots") ?: 0L
                    if (prevRegStatus != RegistrationStatus.REJECTED && newRegistrationStatus == RegistrationStatus.REJECTED) {
                        tx.update(
                            tournRef,
                            mapOf(
                                "availableSlots" to (currentAvail + 1L).coerceAtMost(maxSlots),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (prevRegStatus == RegistrationStatus.REJECTED && newRegistrationStatus != RegistrationStatus.REJECTED && currentAvail > 0L) {
                        tx.update(
                            tournRef,
                            mapOf(
                                "availableSlots" to (currentAvail - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, regPath)
            Result.failure(e)
        }
    }

    private fun buildSafeSlug(input: String): String {
        val normalized = input.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return normalized.ifBlank { "team_${Random.nextInt(1000, 9999)}" }
    }
}
