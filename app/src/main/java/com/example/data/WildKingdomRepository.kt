package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FamilyMember
import com.example.model.LeaderboardEntry
import com.example.model.LifeStage
import com.example.model.MultiplayerRoom
import com.example.model.RoomMode
import com.example.model.UserProfile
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
import java.util.UUID

class WildKingdomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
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

    private fun unwrapFirestoreFailure(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val root = unwrapFirestoreFailure(error)
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = displayName.trim().ifBlank { "WildExplorer" }.take(50)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "activeSpeciesId" to "african_lion",
                    "activeEcosystemId" to "african_savanna",
                    "lifeStage" to LifeStage.BABY.name,
                    "generation" to 1L,
                    "xp" to 0L,
                    "dominanceRating" to 1000L,
                    "strengthBonus" to 0L,
                    "speedBonus" to 0L,
                    "enduranceBonus" to 0L,
                    "huntingBonus" to 0L,
                    "arenaWins" to 0L,
                    "battleRoyaleWins" to 0L,
                    "clanName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            val lbRef = db.collection("leaderboard_entries").document(uid)
            val existingLb = lbRef.get().await()
            if (!existingLb.exists()) {
                lbRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "speciesId" to "african_lion",
                        "clanName" to "",
                        "dominanceRating" to 1000L,
                        "arenaWins" to 0L,
                        "battleRoyaleWins" to 0L,
                        "generation" to 1L,
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProgression(profile: UserProfile): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Cannot update another user's profile" }
            val safeName = profile.displayName.trim().ifBlank { "WildExplorer" }.take(50)
            val safeClan = profile.clanName.trim().take(32)
            val safeStage = LifeStage.fromRaw(profile.lifeStage).name

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "activeSpeciesId" to profile.activeSpeciesId.take(40),
                    "activeEcosystemId" to profile.activeEcosystemId.take(40),
                    "lifeStage" to safeStage,
                    "generation" to profile.generation.coerceIn(1L, 10000L),
                    "xp" to profile.xp.coerceIn(0L, 10000000L),
                    "dominanceRating" to profile.dominanceRating.coerceIn(0L, 10000000L),
                    "strengthBonus" to profile.strengthBonus.coerceIn(0L, 500L),
                    "speedBonus" to profile.speedBonus.coerceIn(0L, 500L),
                    "enduranceBonus" to profile.enduranceBonus.coerceIn(0L, 500L),
                    "huntingBonus" to profile.huntingBonus.coerceIn(0L, 500L),
                    "arenaWins" to profile.arenaWins.coerceIn(0L, 100000L),
                    "battleRoyaleWins" to profile.battleRoyaleWins.coerceIn(0L, 100000L),
                    "clanName" to safeClan,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("leaderboard_entries").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "speciesId" to profile.activeSpeciesId.take(40),
                    "clanName" to safeClan,
                    "dominanceRating" to profile.dominanceRating.coerceIn(0L, 10000000L),
                    "arenaWins" to profile.arenaWins.coerceIn(0L, 100000L),
                    "battleRoyaleWins" to profile.battleRoyaleWins.coerceIn(0L, 100000L),
                    "generation" to profile.generation.coerceIn(1L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFamilyMembers(userId: String): Flow<List<FamilyMember>> = flow {
        val path = "users/$userId/family_members"
        emitAll(
            db.collection("users").document(userId).collection("family_members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val root = unwrapFirestoreFailure(error)
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addFamilyMember(
        name: String,
        speciesId: String,
        role: String,
        lifeStage: LifeStage,
        geneticTrait: String,
        generation: Long,
    ): Result<Unit> {
        val memberId = "fam_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview/family_members/$memberId"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().ifBlank { "WildCub" }.take(40)
            val safeRole = if (role == "PARTNER") "PARTNER" else "OFFSPRING"
            db.collection("users").document(uid)
                .collection("family_members").document(memberId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "speciesId" to speciesId.take(40),
                        "role" to safeRole,
                        "lifeStage" to lifeStage.name,
                        "geneticTrait" to geneticTrait.take(50),
                        "generation" to generation.coerceIn(1L, 10000L),
                        "skillLevel" to 15L,
                        "healthPercent" to 100L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFamilyMember(
        memberId: String,
        name: String,
        lifeStage: LifeStage,
        skillLevel: Long,
        healthPercent: Long,
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview/family_members/$memberId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank())
            db.collection("users").document(uid)
                .collection("family_members").document(memberId)
                .update(
                    mapOf(
                        "name" to name.trim().ifBlank { "Kin" }.take(40),
                        "lifeStage" to lifeStage.name,
                        "skillLevel" to skillLevel.coerceIn(1L, 100L),
                        "healthPercent" to healthPercent.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyMember(memberId: String): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview/family_members/$memberId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .collection("family_members").document(memberId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard_entries"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dominanceRating }
                }
                .catch { error ->
                    val root = unwrapFirestoreFailure(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicRooms(): Flow<List<MultiplayerRoom>> = flow {
        val uid = requireUserId()
        val path = "multiplayer_rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicRoom", true)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "FINISHED" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val root = unwrapFirestoreFailure(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<MultiplayerRoom>> = flow {
        val path = "multiplayer_rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "FINISHED" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val root = unwrapFirestoreFailure(error)
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostName: String,
        roomName: String,
        mode: RoomMode,
        ecosystemId: String,
        publicRoom: Boolean,
        inviteCode: String,
    ): Result<Unit> {
        val roomId = "room_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "multiplayer_rooms/$roomId"
        return try {
            val uid = requireUserId()
            val safeRoomName = roomName.trim().ifBlank { "${mode.label} Lobby" }.let {
                if (it.length < 2) "$it Lobby" else it
            }.take(40)
            db.collection("multiplayer_rooms").document(roomId).set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to hostName.trim().ifBlank { "Alpha" }.take(50),
                    "roomName" to safeRoomName,
                    "mode" to mode.name,
                    "ecosystemId" to ecosystemId.take(40),
                    "inviteCode" to inviteCode.trim().take(12),
                    "publicRoom" to publicRoom,
                    "status" to "WAITING",
                    "playerCount" to 1L,
                    "maxPlayers" to mode.maxCap.toLong(),
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(room: MultiplayerRoom): Result<Unit> {
        val path = "multiplayer_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank())
            if (uid in room.memberUids) return Result.success(Unit)
            val updatedMembers = (room.memberUids + uid).distinct().take(20)
            db.collection("multiplayer_rooms").document(room.id).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "playerCount" to (room.playerCount + 1L).coerceAtMost(room.maxPlayers),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveOrCloseRoom(room: MultiplayerRoom): Result<Unit> {
        val path = "multiplayer_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank())
            if (room.hostId == uid) {
                db.collection("multiplayer_rooms").document(room.id).update(
                    mapOf(
                        "status" to "FINISHED",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val updatedMembers = room.memberUids.filterNot { it == uid }
                if (updatedMembers.isNotEmpty()) {
                    db.collection("multiplayer_rooms").document(room.id).update(
                        mapOf(
                            "memberUids" to updatedMembers,
                            "playerCount" to (room.playerCount - 1L).coerceAtLeast(1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
