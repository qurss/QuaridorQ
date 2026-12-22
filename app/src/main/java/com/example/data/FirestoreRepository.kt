package com.example.data

import android.content.Context
import com.example.R
import com.example.game.EloSystem
import com.example.game.LeagueTier
import com.example.game.QuoridorEngine
import com.example.game.QuoridorMove
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.security.SecureRandom

class FirestoreRepository(
    private val dbOrNull: FirebaseFirestore?,
    private val authOrNull: FirebaseAuth? = null
) {

    constructor(context: Context) : this(
        dbOrNull = FirebaseGuard.safeFirestore(context),
        authOrNull = FirebaseGuard.safeAuth(context)
    )

    val isAvailable: Boolean get() = dbOrNull != null && authOrNull != null

    private val db: FirebaseFirestore
        get() = dbOrNull ?: throw IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE)

    private val auth: FirebaseAuth?
        get() = authOrNull ?: FirebaseGuard.safeAuth()

    private val rng = SecureRandom()

    private fun requireUserId(): String {
        if (dbOrNull == null) throw IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE)
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("Bu işlem için Google hesabınızla giriş yapmalısınız.")
    }

    private fun currentUserIdOrNull(): String? {
        if (dbOrNull == null) return null
        return auth?.currentUser?.uid?.takeIf { it.isNotBlank() }
    }

    private fun sanitizeUsername(raw: String): String {
        val cleaned = raw.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' || it == ' ' }
            .replace(" ", "_")
            .take(20)
        return if (cleaned.length >= 3) cleaned else "Oyuncu_${(100..999).random()}"
    }

    private fun usernameLockId(username: String): String {
        val lower = username.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
        return lower.take(24).ifBlank { "player_${System.currentTimeMillis() % 10000}" }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars[rng.nextInt(chars.length)]) }
        }
    }

    private suspend fun <T> withTransientRetry(
        maxAttempts: Int = 2,
        initialDelayMs: Long = 350L,
        block: suspend () -> T
    ): T {
        var attempt = 0
        var delayMs = initialDelayMs
        while (true) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                val transient = e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                attempt++
                if (!transient || attempt >= maxAttempts) throw e
                delay(delayMs)
                delayMs *= 2
            }
        }
    }

    suspend fun checkConnection(context: Context): FirebaseConnectionStatus {
        val base = FirebaseGuard.diagnose(context)
        if (base !is FirebaseConnectionStatus.Connected) {
            return base
        }
        val uid = currentUserIdOrNull() ?: return FirebaseConnectionStatus.ReadySignedOut
        val dbRef = dbOrNull ?: return FirebaseConnectionStatus.MissingConfig
        val startMs = System.currentTimeMillis()
        return try {
            val result = withTimeoutOrNull(8_000L) {
                dbRef.collection("users").document(uid).get(Source.SERVER).await()
            }
            if (result == null) {
                FirebaseConnectionStatus.Error("Sunucuya 8 saniyede ulaşılamadı. İnternet bağlantınızı kontrol edin.")
            } else {
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val userLabel = auth?.currentUser?.displayName
                    ?: auth?.currentUser?.email
                    ?: "Oyuncu"
                FirebaseConnectionStatus.Connected(latency, userLabel)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            FirebaseConnectionStatus.Error(formatTurkishFirestoreError(e))
        }
    }

    // --- Profile & Username ---

    suspend fun ensureProfileExists(displayNameFallback: String): Result<UserProfile> {
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Giriş gerekli"))
        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        return try {
            val snap = withTransientRetry { userRef.get().await() }
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (profile != null) {
                    return Result.success(profile)
                }
            }

            val baseName = sanitizeUsername(displayNameFallback.ifBlank { "Oyuncu" })
            val candidate = if (isUsernameAvailable(baseName)) baseName else "${baseName.take(15)}_${uid.take(4)}"
            val lower = usernameLockId(candidate)
            val lockRef = db.collection("usernames").document(lower)

            val profileMap = mapOf(
                "userId" to uid,
                "username" to candidate,
                "usernameLower" to lower,
                "avatarId" to "avatar_brass_crown",
                "bio" to "Quoridor oyuncusu",
                "elo" to EloSystem.STARTING_ELO.toLong(),
                "wins" to 0L,
                "losses" to 0L,
                "streak" to 0L,
                "weeklyDelta" to 0L,
                "league" to LeagueTier.fromElo(EloSystem.STARTING_ELO).titleTr,
                "achievements" to emptyList<String>(),
                "boardThemeId" to "WALNUT_IVORY",
                "uiThemeMode" to "DARK",
                "pawnStyleId" to "CLASSIC_TURNED",
                "wallStyleId" to "ALTIN_BARIYER",
                "soundEnabled" to true,
                "publicProfileVisible" to true,
                "allowFriendInvites" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val lbMap = mapOf(
                "userId" to uid,
                "username" to candidate,
                "avatarId" to "avatar_brass_crown",
                "elo" to EloSystem.STARTING_ELO.toLong(),
                "weeklyDelta" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "streak" to 0L,
                "league" to LeagueTier.fromElo(EloSystem.STARTING_ELO).titleTr,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            withTransientRetry {
                db.runBatch { batch ->
                    batch.set(userRef, profileMap)
                    batch.set(lbRef, lbMap)
                    batch.set(
                        lockRef,
                        mapOf(
                            "userId" to uid,
                            "username" to candidate,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }

            val created = withTransientRetry { userRef.get().await() }
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, username = candidate, usernameLower = lower)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    private suspend fun isUsernameAvailable(username: String): Boolean {
        val lockId = usernameLockId(username)
        return try {
            !db.collection("usernames").document(lockId).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank() || currentUserIdOrNull() != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUserIdOrNull() == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfileDetails(
        currentProfile: UserProfile,
        newUsername: String,
        newBio: String,
        newAvatarId: String
    ): Result<Unit> {
        val path = "users/${currentUserIdOrNull() ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val trimmedName = newUsername.trim().take(24)
            require(trimmedName.length >= 3) { "Kullanıcı adı en az 3 karakter olmalıdır." }
            val trimmedBio = newBio.trim().take(180)
            val newLower = usernameLockId(trimmedName)
            val oldLower = currentProfile.usernameLower

            if (newLower != oldLower) {
                val newLockSnap = db.collection("usernames").document(newLower).get().await()
                if (newLockSnap.exists() && newLockSnap.getString("userId") != uid) {
                    return Result.failure(IllegalArgumentException("Bu kullanıcı adı başka bir oyuncu tarafından kullanılıyor."))
                }
            }

            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            db.runBatch { batch ->
                batch.update(
                    userRef,
                    mapOf(
                        "username" to trimmedName,
                        "usernameLower" to newLower,
                        "bio" to trimmedBio,
                        "avatarId" to newAvatarId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    lbRef,
                    mapOf(
                        "username" to trimmedName,
                        "avatarId" to newAvatarId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (newLower != oldLower) {
                    if (oldLower.isNotBlank()) {
                        batch.delete(db.collection("usernames").document(oldLower))
                    }
                    batch.set(
                        db.collection("usernames").document(newLower),
                        mapOf(
                            "userId" to uid,
                            "username" to trimmedName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPreferencesToCloud(settings: UserSettingsEntity): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "boardThemeId" to settings.boardThemeId,
                    "uiThemeMode" to settings.uiThemeMode,
                    "pawnStyleId" to settings.pawnStyleId,
                    "wallStyleId" to settings.wallStyleId,
                    "soundEnabled" to settings.soundEnabled,
                    "publicProfileVisible" to settings.publicProfileVisible,
                    "allowFriendInvites" to settings.allowFriendInvites,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                // Profile doc is still being created; ignore quietly instead of failing UX
                return Result.success(Unit)
            }
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Leaderboard ---

    fun observeLeaderboard(weeklyMode: Boolean = false): Flow<List<LeaderboardEntry>> = flow {
        if (dbOrNull == null || currentUserIdOrNull() == null) {
            emit(emptyList())
            return@flow
        }
        val sortField = if (weeklyMode) "weeklyDelta" else "elo"
        emitAll(
            db.collection("leaderboard")
                .orderBy(sortField, Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap -> snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "leaderboard")
                    throw error
                }
        )
    }

    suspend fun searchPlayerByUsername(username: String): Result<LeaderboardEntry?> {
        return try {
            requireUserId()
            val lockId = usernameLockId(username)
            val lockSnap = db.collection("usernames").document(lockId).get().await()
            val targetUid = lockSnap.getString("userId") ?: return Result.success(null)
            val lbSnap = db.collection("leaderboard").document(targetUid).get().await()
            val entry = lbSnap.toObject(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$username")
            Result.failure(e)
        }
    }

    // --- Friends & Requests ---

    fun observeFriends(uid: String): Flow<List<FriendRecord>> = flow {
        if (uid.isBlank() || currentUserIdOrNull() != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/friends"
        emitAll(
            db.collection("users").document(uid).collection("friends")
                .snapshots()
                .map { snap -> snap.toObjects(FriendRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUserIdOrNull() == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeIncomingFriendRequests(uid: String): Flow<List<FriendRequest>> = flow {
        if (uid.isBlank() || currentUserIdOrNull() != uid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("friendRequests")
                .whereEqualTo("toUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "pending" }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUserIdOrNull() == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, "friendRequests")
                    throw error
                }
        )
    }

    suspend fun sendFriendRequest(fromProfile: UserProfile, target: LeaderboardEntry): Result<Unit> {
        val path = "friendRequests"
        return try {
            val uid = requireUserId()
            require(target.userId != uid) { "Kendinizi arkadaş olarak ekleyemezsiniz." }
            val docId = "${uid}_${target.userId}".take(120)
            val payload = mapOf(
                "fromUid" to uid,
                "fromUsername" to fromProfile.username,
                "toUid" to target.userId,
                "toUsername" to target.username,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("friendRequests").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(request: FriendRequest, accept: Boolean, myProfile: UserProfile): Result<Unit> {
        val path = "friendRequests/${request.docId}"
        return try {
            val uid = requireUserId()
            val reqRef = db.collection("friendRequests").document(request.docId)
            val status = if (accept) "accepted" else "declined"
            db.runBatch { batch ->
                batch.update(reqRef, mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                if (accept) {
                    batch.set(
                        db.collection("users").document(uid).collection("friends").document(request.fromUid),
                        mapOf(
                            "friendUid" to request.fromUid,
                            "username" to request.fromUsername,
                            "avatarId" to "avatar_walnut_pawn",
                            "elo" to 1200L,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            // Sync sender's friend entry isn't allowed cross-user by strict rules; they can view accepted request
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Giriş gerekli"))
        val path = "users/$uid/friends/$friendUid"
        return try {
            db.collection("users").document(uid).collection("friends").document(friendUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Invites ---

    fun observeIncomingInvites(uid: String): Flow<List<RoomInvite>> = flow {
        if (uid.isBlank() || currentUserIdOrNull() != uid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("invites")
                .whereEqualTo("toUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "pending" }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUserIdOrNull() == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, "invites")
                    throw error
                }
        )
    }

    suspend fun sendRoomInvite(room: PrivateRoom, fromProfile: UserProfile, toFriendUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("invites").document()
            ref.set(
                mapOf(
                    "roomCode" to room.roomCode,
                    "fromUid" to uid,
                    "fromUsername" to fromProfile.username,
                    "toUid" to toFriendUid,
                    "playerCount" to room.playerCount,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "invites")
            Result.failure(e)
        }
    }

    suspend fun respondRoomInvite(inviteId: String, accept: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("invites").document(inviteId).update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "invites/$inviteId")
            Result.failure(e)
        }
    }

    // --- Private Rooms ---

    suspend fun createPrivateRoom(
        profile: UserProfile,
        playerCount: Int,
        ranked: Boolean,
        allowUndo: Boolean,
        turnTimeSec: Int
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "playerCount" to playerCount.toLong(),
                "ranked" to ranked,
                "allowUndo" to allowUndo,
                "turnTimeSec" to turnTimeSec.coerceIn(15, 300).toLong(),
                "status" to "waiting",
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to profile.username),
                "memberReady" to mapOf(uid to true),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms")
            Result.failure(e)
        }
    }

    suspend fun joinPrivateRoom(rawCode: String, profile: UserProfile): Result<String> {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Oda kodu 6 haneli harf ve rakamlardan oluşmalıdır."))
        }
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val roomRef = db.collection("rooms").document(code)
        return try {
            val uid = requireUserId()
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("Bu koda sahip bir oda bulunamadı.")
                val room = snap.toObject(PrivateRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Oda bilgisi okunamadı.")
                if (room.status != "waiting") throw IllegalStateException("Bu oda artık oyuncu kabul etmiyor.")
                if (uid in room.memberUids) return@runTransaction
                if (room.memberUids.size >= room.playerCount.toInt()) {
                    throw IllegalStateException("Oda tamamen dolu.")
                }
                val newMembers = room.memberUids + uid
                val newNames = room.memberNames.toMutableMap().apply { put(uid, profile.username) }
                val newReady = room.memberReady.toMutableMap().apply { put(uid, false) }
                tx.update(
                    roomRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "memberNames" to newNames,
                        "memberReady" to newReady,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<PrivateRoom?> = flow {
        if (dbOrNull == null || currentUserIdOrNull() == null) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snap -> snap.toObject(PrivateRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun toggleRoomReady(room: PrivateRoom, ready: Boolean): Result<Unit> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val roomRef = db.collection("rooms").document(room.roomCode)
        return try {
            val uid = requireUserId()
            val updatedReady = room.memberReady.toMutableMap().apply { put(uid, ready) }
            roomRef.update(
                mapOf(
                    "memberReady" to updatedReady,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomCode: String,
        playerCount: Int,
        allowUndo: Boolean,
        turnTimeSec: Int
    ): Result<Unit> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val roomRef = db.collection("rooms").document(roomCode)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "playerCount" to playerCount.toLong(),
                    "allowUndo" to allowUndo,
                    "turnTimeSec" to turnTimeSec.coerceIn(15, 300).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(room: PrivateRoom): Result<String> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val roomRef = db.collection("rooms").document(room.roomCode)
        val matchRef = db.collection("matches").document()
        return try {
            val uid = requireUserId()
            require(room.hostUid == uid) { "Maçı yalnızca oda sahibi başlatabilir." }
            require(room.memberUids.size == room.playerCount.toInt()) {
                "Maçı başlatmak için ${room.playerCount} oyuncu odaya katılmalıdır."
            }
            val names = room.memberUids.map { room.memberNames[it] ?: "Oyuncu" }
            val elos = List(room.memberUids.size) { 1200L }

            val matchPayload = mapOf(
                "playerUids" to room.memberUids,
                "playerNames" to names,
                "playerElos" to elos,
                "playerCount" to room.playerCount,
                "ranked" to room.ranked,
                "allowUndo" to room.allowUndo,
                "turnTimeSec" to room.turnTimeSec,
                "status" to "active",
                "currentTurnIndex" to 0L,
                "moveNumber" to 0L,
                "moves" to emptyList<String>(),
                "resignedUids" to emptyList<String>(),
                "undoStatus" to "none",
                "lastHeartbeatMs" to mapOf(uid to System.currentTimeMillis()),
                "eloProcessed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(matchRef, matchPayload)
                batch.update(
                    roomRef,
                    mapOf(
                        "status" to "started",
                        "matchId" to matchRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(matchRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomRef.path)
            Result.failure(e)
        }
    }

    // --- Real-Time Matchmaking ---

    suspend fun enterMatchmakingQueue(
        profile: UserProfile,
        playerCount: Int,
        ranked: Boolean
    ): Result<String?> {
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Giriş gerekli"))
        val myTicketRef = db.collection("matchmakingQueue").document(uid)
        return try {
            // 1. Check waiting players matching mode & ranked flag
            val waitingSnap = db.collection("matchmakingQueue")
                .whereEqualTo("status", "waiting")
                .limit(20)
                .get()
                .await()

            val compatible = waitingSnap.toObjects(MatchmakingTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter {
                    it.userId != uid &&
                        it.playerCount.toInt() == playerCount &&
                        it.ranked == ranked
                }
                .sortedBy { kotlin.math.abs(it.elo - profile.elo) }

            val neededOpponents = playerCount - 1
            if (compatible.size >= neededOpponents) {
                val selected = compatible.take(neededOpponents)
                val matchRef = db.collection("matches").document()
                val allUids = listOf(uid) + selected.map { it.userId }
                val allNames = listOf(profile.username) + selected.map { it.username }
                val allElos = listOf(profile.elo) + selected.map { it.elo }

                val matchPayload = mapOf(
                    "playerUids" to allUids,
                    "playerNames" to allNames,
                    "playerElos" to allElos,
                    "playerCount" to playerCount.toLong(),
                    "ranked" to ranked,
                    "allowUndo" to !ranked,
                    "turnTimeSec" to if (ranked) 60L else 90L,
                    "status" to "active",
                    "currentTurnIndex" to 0L,
                    "moveNumber" to 0L,
                    "moves" to emptyList<String>(),
                    "resignedUids" to emptyList<String>(),
                    "undoStatus" to "none",
                    "lastHeartbeatMs" to mapOf(uid to System.currentTimeMillis()),
                    "eloProcessed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                db.runBatch { batch ->
                    batch.set(matchRef, matchPayload)
                    selected.forEach { opp ->
                        batch.update(
                            db.collection("matchmakingQueue").document(opp.userId),
                            mapOf(
                                "status" to "matched",
                                "matchId" to matchRef.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.set(
                        myTicketRef,
                        mapOf(
                            "userId" to uid,
                            "username" to profile.username,
                            "elo" to profile.elo,
                            "playerCount" to playerCount.toLong(),
                            "ranked" to ranked,
                            "status" to "matched",
                            "matchId" to matchRef.id,
                            "joinedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
                return Result.success(matchRef.id)
            } else {
                // Enter queue waiting for opponents
                myTicketRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to profile.username,
                        "elo" to profile.elo,
                        "playerCount" to playerCount.toLong(),
                        "ranked" to ranked,
                        "status" to "waiting",
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matchmakingQueue")
            Result.failure(e)
        }
    }

    fun observeMyQueueTicket(uid: String): Flow<MatchmakingTicket?> = flow {
        if (uid.isBlank() || currentUserIdOrNull() != uid) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("matchmakingQueue").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(MatchmakingTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUserIdOrNull() == uid) handleFirestoreError(fsError ?: error, OperationType.GET, "matchmakingQueue/$uid")
                    throw error
                }
        )
    }

    suspend fun cancelMatchmaking(): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.success(Unit)
        return try {
            db.collection("matchmakingQueue").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "matchmakingQueue/$uid")
            Result.failure(e)
        }
    }

    // --- Real-Time Online Matches (Reconnect, Move Transaction, Undo, ELO) ---

    fun observeActiveMatches(uid: String): Flow<List<OnlineMatch>> = flow {
        if (uid.isBlank() || currentUserIdOrNull() != uid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("matches")
                .whereArrayContains("playerUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "active" }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUserIdOrNull() == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, "matches")
                    throw error
                }
        )
    }

    fun observeMatch(matchId: String): Flow<OnlineMatch?> = flow {
        if (dbOrNull == null || currentUserIdOrNull() == null) {
            emit(null)
            return@flow
        }
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { snap -> snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    /**
     * Submits a move inside an atomic Firestore transaction.
     * Prevents simultaneous race conditions, duplicate moveNumber submissions, and invalid states.
     */
    suspend fun submitOnlineMove(
        matchId: String,
        move: QuoridorMove,
        expectedMoveNumber: Int
    ): Result<Unit> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val matchRef = db.collection("matches").document(matchId)
        return try {
            val uid = requireUserId()
            db.runTransaction { tx ->
                val snap = tx.get(matchRef)
                val match = snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Maç bulunamadı.")
                if (match.status != "active") throw IllegalStateException("Maç sona ermiş.")
                if (match.moveNumber.toInt() != expectedMoveNumber) {
                    throw IllegalStateException("Sıra güncellendi, lütfen tekrar deneyin.")
                }
                val activeIdx = match.currentTurnIndex.toInt()
                if (match.playerUids.getOrNull(activeIdx) != uid) {
                    throw IllegalStateException("Şu an hamle sırası sizde değil.")
                }

                // Authoritative rule replay validation before writing
                val rebuilt = QuoridorEngine.replay(
                    playerCount = match.playerCount.toInt(),
                    playerNames = match.playerNames,
                    botIndices = emptySet(),
                    moveNotations = match.moves
                )
                val nextState = QuoridorEngine.applyMove(rebuilt, move).getOrThrow()

                val newMoves = match.moves + move.toNotation()
                val newMoveNumber = match.moveNumber + 1L
                val isFinished = nextState.isFinished
                val winnerUid = nextState.winnerIndex?.let { match.playerUids.getOrNull(it) }
                val newHeartbeats = match.lastHeartbeatMs.toMutableMap().apply {
                    put(uid, System.currentTimeMillis())
                }

                val updates = mutableMapOf<String, Any>(
                    "moves" to newMoves,
                    "moveNumber" to newMoveNumber,
                    "currentTurnIndex" to nextState.currentPlayerIndex.toLong(),
                    "status" to if (isFinished) "finished" else "active",
                    "undoStatus" to "none",
                    "lastHeartbeatMs" to newHeartbeats,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (winnerUid != null) updates["winnerUid"] = winnerUid
                tx.update(matchRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, matchRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendHeartbeat(matchId: String, currentMap: Map<String, Long>): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.success(Unit)
        return try {
            val updated = currentMap.toMutableMap().apply { put(uid, System.currentTimeMillis()) }
            db.collection("matches").document(matchId).update(
                mapOf(
                    "lastHeartbeatMs" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun requestUndoOnline(matchId: String): Result<Unit> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val matchRef = db.collection("matches").document(matchId)
        return try {
            val uid = requireUserId()
            matchRef.update(
                mapOf(
                    "undoRequesterUid" to uid,
                    "undoStatus" to "pending",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, matchRef.path)
            Result.failure(e)
        }
    }

    suspend fun respondUndoOnline(matchId: String, accept: Boolean): Result<Unit> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val matchRef = db.collection("matches").document(matchId)
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val snap = tx.get(matchRef)
                val match = snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Maç bulunamadı.")
                if (match.ranked || !match.allowUndo) {
                    throw IllegalStateException("Bu maçta geri alma kapalı.")
                }
                if (accept && match.moves.isNotEmpty()) {
                    val trimmed = match.moves.dropLast(1)
                    val rebuilt = QuoridorEngine.replay(
                        playerCount = match.playerCount.toInt(),
                        playerNames = match.playerNames,
                        botIndices = emptySet(),
                        moveNotations = trimmed
                    )
                    tx.update(
                        matchRef,
                        mapOf(
                            "moves" to trimmed,
                            "moveNumber" to trimmed.size.toLong(),
                            "currentTurnIndex" to rebuilt.currentPlayerIndex.toLong(),
                            "undoStatus" to "accepted",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        matchRef,
                        mapOf(
                            "undoStatus" to "declined",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, matchRef.path)
            Result.failure(e)
        }
    }

    suspend fun resignOnlineMatch(matchId: String): Result<Unit> {
        if (dbOrNull == null) return Result.failure(IllegalStateException(FirebaseGuard.UNAVAILABLE_MESSAGE))
        val matchRef = db.collection("matches").document(matchId)
        return try {
            val uid = requireUserId()
            db.runTransaction { tx ->
                val snap = tx.get(matchRef)
                val match = snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Maç bulunamadı.")
                if (match.status != "active") return@runTransaction
                val resigned = (match.resignedUids + uid).distinct()
                val remaining = match.playerUids.filter { it !in resigned }
                val updates = mutableMapOf<String, Any>(
                    "resignedUids" to resigned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (remaining.size == 1) {
                    updates["status"] = "finished"
                    updates["winnerUid"] = remaining.first()
                }
                tx.update(matchRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, matchRef.path)
            Result.failure(e)
        }
    }

    /**
     * Records a player's own ELO & leaderboard update after a finished **online ranked** match.
     * Local AI / 2P / unranked private room matches NEVER call this.
     */
    suspend fun applyRankedResultForSelf(
        match: OnlineMatch,
        profile: UserProfile,
        bestWallDelay: Int
    ): Result<Int> {
        if (!match.ranked || match.status != "finished") return Result.success(0)
        val uid = currentUserIdOrNull() ?: return Result.success(0)
        val myIdx = match.playerUids.indexOf(uid)
        if (myIdx < 0) return Result.success(0)

        val didWin = match.winnerUid == uid
        val oppElos = match.playerElos.filterIndexed { idx, _ -> idx != myIdx }.map { it.toInt() }
        val delta = if (match.playerCount.toInt() == 2) {
            EloSystem.calculateDelta(
                playerElo = profile.elo.toInt(),
                opponentElo = oppElos.firstOrNull() ?: 1200,
                score = if (didWin) 1.0 else 0.0,
                gamesPlayed = (profile.wins + profile.losses).toInt()
            )
        } else {
            EloSystem.calculateFourPlayerDelta(
                playerElo = profile.elo.toInt(),
                otherElos = oppElos,
                placementIndex = if (didWin) 0 else 2,
                gamesPlayed = (profile.wins + profile.losses).toInt()
            )
        }.coerceIn(-45, 45)

        val newElo = (profile.elo.toInt() + delta).coerceIn(EloSystem.MIN_ELO, EloSystem.MAX_ELO).toLong()
        val newWins = profile.wins + if (didWin) 1L else 0L
        val newLosses = profile.losses + if (didWin) 0L else 1L
        val newStreak = if (didWin) profile.streak + 1L else 0L
        val newLeague = LeagueTier.fromElo(newElo.toInt()).titleTr
        val newWeekly = profile.weeklyDelta + delta
        val newAchievements = EloSystem.evaluateUnlockedAchievements(
            existing = profile.achievements.toSet(),
            didWin = didWin,
            moveCount = match.moves.size,
            bestWallDelay = bestWallDelay,
            aiDifficulty = null,
            isOnline = true,
            newStreak = newStreak.toInt(),
            newElo = newElo.toInt()
        ).toList()

        return try {
            db.runBatch { batch ->
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "elo" to newElo,
                        "wins" to newWins,
                        "losses" to newLosses,
                        "streak" to newStreak,
                        "weeklyDelta" to newWeekly,
                        "league" to newLeague,
                        "achievements" to newAchievements,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("leaderboard").document(uid),
                    mapOf(
                        "elo" to newElo,
                        "wins" to newWins,
                        "losses" to newLosses,
                        "streak" to newStreak,
                        "weeklyDelta" to newWeekly,
                        "league" to newLeague,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(delta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }
}
