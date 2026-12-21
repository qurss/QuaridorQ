package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val avatarId: String = "avatar_walnut_pawn",
    val bio: String = "",
    val elo: Long = 1200L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val streak: Long = 0L,
    val weeklyDelta: Long = 0L,
    val league: String = "Gümüş",
    val achievements: List<String> = emptyList(),
    val boardThemeId: String = "WALNUT_IVORY",
    val uiThemeMode: String = "LIGHT",
    val pawnStyleId: String = "CLASSIC_TURNED",
    val wallStyleId: String = "WALNUT_BRASS",
    val soundEnabled: Boolean = true,
    val publicProfileVisible: Boolean = true,
    val allowFriendInvites: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarId: String = "avatar_walnut_pawn",
    val elo: Long = 1200L,
    val weeklyDelta: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val streak: Long = 0L,
    val league: String = "Gümüş",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRecord(
    @DocumentId val docId: String = "",
    val friendUid: String = "",
    val username: String = "",
    val avatarId: String = "avatar_walnut_pawn",
    val elo: Long = 1200L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val docId: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val toUid: String = "",
    val toUsername: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchmakingTicket(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val username: String = "",
    val elo: Long = 1200L,
    val playerCount: Long = 2L,
    val ranked: Boolean = true,
    val status: String = "waiting",
    val matchId: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateRoom(
    @DocumentId val docId: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val playerCount: Long = 2L,
    val ranked: Boolean = false,
    val allowUndo: Boolean = true,
    val turnTimeSec: Long = 60L,
    val status: String = "waiting",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberReady: Map<String, Boolean> = emptyMap(),
    val matchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomInvite(
    @DocumentId val docId: String = "",
    val roomCode: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val toUid: String = "",
    val playerCount: Long = 2L,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineMatch(
    @DocumentId val docId: String = "",
    val playerUids: List<String> = emptyList(),
    val playerNames: List<String> = emptyList(),
    val playerElos: List<Long> = emptyList(),
    val playerCount: Long = 2L,
    val ranked: Boolean = false,
    val allowUndo: Boolean = false,
    val turnTimeSec: Long = 60L,
    val status: String = "active",
    val currentTurnIndex: Long = 0L,
    val moveNumber: Long = 0L,
    val moves: List<String> = emptyList(),
    val resignedUids: List<String> = emptyList(),
    val winnerUid: String = "",
    val undoRequesterUid: String = "",
    val undoStatus: String = "none",
    val lastHeartbeatMs: Map<String, Long> = emptyMap(),
    val eloProcessed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
