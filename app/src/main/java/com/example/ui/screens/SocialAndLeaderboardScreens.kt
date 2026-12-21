package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FriendRecord
import com.example.data.FriendRequest
import com.example.data.LeaderboardEntry
import com.example.data.RoomInvite
import com.example.data.UserProfile
import com.example.ui.UiStatus
import com.example.ui.components.AvatarBadge
import com.example.ui.components.LeagueBadgePill
import com.example.ui.components.SignInRequiredCard

@Composable
fun SocialScreen(
    userProfile: UserProfile?,
    friends: List<FriendRecord>,
    friendRequests: List<FriendRequest>,
    roomInvites: List<RoomInvite>,
    searchResult: LeaderboardEntry?,
    searchError: String?,
    onSearch: (String) -> Unit,
    onSendFriendRequest: (LeaderboardEntry) -> Unit,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onRemoveFriend: (FriendRecord) -> Unit,
    onAcceptInvite: (RoomInvite) -> Unit,
    onDeclineInvite: (RoomInvite) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Sosyal ve Arkadaşlar",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        if (userProfile == null) {
            item {
                SignInRequiredCard(
                    title = "Arkadaşlarınızla Bağlanın",
                    description = "Arkadaş eklemek, oda daveti göndermek ve gelen davetleri kabul etmek için Google hesabınızla giriş yapın.",
                    onSuccess = onAuthSuccess,
                    onError = onAuthError,
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
            return@LazyColumn
        }

        // Player search & add friend
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Oyuncu Ara", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Kullanıcı adı") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_player_input")
                        )
                        Button(
                            onClick = { onSearch(searchQuery) },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("search_player_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Ara")
                        }
                    }

                    if (!searchError.isNullOrBlank()) {
                        Text(searchError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    searchResult?.let { found ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AvatarBadge(found.avatarId, size = 40.dp)
                                    Column {
                                        Text(found.username, style = MaterialTheme.typography.titleSmall)
                                        Text("ELO ${found.elo} • ${found.league}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Button(
                                    onClick = { onSendFriendRequest(found) },
                                    enabled = found.userId != userProfile.userId
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ekle")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Room Invites
        if (roomInvites.isNotEmpty()) {
            item {
                Text(
                    text = "Gelen Oda Davetleri",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                )
            }
            items(roomInvites, key = { it.docId }) { inv ->
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${inv.fromUsername} seni davet etti", style = MaterialTheme.typography.titleSmall)
                            Text("Oda: ${inv.roomCode} • ${inv.playerCount} kişilik", style = MaterialTheme.typography.bodySmall)
                        }
                        Row {
                            IconButton(onClick = { onDeclineInvite(inv) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Reddet")
                            }
                            Button(onClick = { onAcceptInvite(inv) }) {
                                Text("Katıl")
                            }
                        }
                    }
                }
            }
        }

        // Incoming Friend Requests
        if (friendRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Arkadaşlık İstekleri",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                )
            }
            items(friendRequests, key = { it.docId }) { req ->
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(req.fromUsername, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Row {
                            IconButton(onClick = { onRespondFriendRequest(req, false) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Reddet", tint = MaterialTheme.colorScheme.error)
                            }
                            IconButton(onClick = { onRespondFriendRequest(req, true) }) {
                                Icon(Icons.Rounded.Check, contentDescription = "Kabul et", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }

        // Friends List
        item {
            Text(
                text = "Arkadaşlarım (${friends.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }
        if (friends.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Henüz arkadaşınız yok. Yukarıdan kullanıcı adıyla oyuncu arayıp istek gönderebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(friends, key = { it.friendUid }) { friend ->
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AvatarBadge(friend.avatarId, size = 40.dp)
                            Column {
                                Text(friend.username, style = MaterialTheme.typography.titleSmall)
                                Text("ELO ${friend.elo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onRemoveFriend(friend) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Arkadaşlıktan çıkar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(
    userProfile: UserProfile?,
    weeklyMode: Boolean,
    leaderboardState: UiStatus<List<LeaderboardEntry>>,
    onToggleWeekly: (Boolean) -> Unit,
    onAddFriend: (LeaderboardEntry) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    var inspectedPlayer by remember { mutableStateOf<LeaderboardEntry?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Liderlik Tablosu",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        if (userProfile == null) {
            item {
                SignInRequiredCard(
                    title = "Global Sıralamayı Görün",
                    description = "Canlı global ve haftalık ELO sıralamalarını incelemek ve rakiplerinizi eklemek için Google hesabınızla giriş yapın.",
                    onSuccess = onAuthSuccess,
                    onError = onAuthError,
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = !weeklyMode,
                    onClick = { onToggleWeekly(false) },
                    label = { Text("Genel Sıralama") }
                )
                FilterChip(
                    selected = weeklyMode,
                    onClick = { onToggleWeekly(true) },
                    label = { Text("Haftalık Çıkış") }
                )
            }
        }

        when (leaderboardState) {
            UiStatus.Idle, UiStatus.Loading -> {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(32.dp))
                }
            }
            is UiStatus.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                    ) {
                        Text(
                            leaderboardState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiStatus.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    item {
                        Text(
                            "Henüz sıralama kaydı yok. İlk dereceli maçı sen oyna!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    itemsIndexed(entries, key = { _, e -> e.userId }) { idx, entry ->
                        val isMe = entry.userId == userProfile.userId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .clickable { inspectedPlayer = entry },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (isMe) 1.5.dp else 1.dp,
                                if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when (idx) {
                                        0 -> Color(0xFFD49A2A)
                                        1 -> Color(0xFF7D858E)
                                        2 -> Color(0xFF9E6B47)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.width(34.dp)
                                )
                                AvatarBadge(entry.avatarId, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${entry.username} (Sen)" else entry.username,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.league} • ${entry.wins}G ${entry.losses}M",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (weeklyMode) {
                                            "${if (entry.weeklyDelta >= 0) "+" else ""}${entry.weeklyDelta}"
                                        } else "${entry.elo}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (weeklyMode) "Haftalık" else "ELO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedPlayer?.let { player ->
        AlertDialog(
            onDismissRequest = { inspectedPlayer = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvatarBadge(player.avatarId, size = 44.dp)
                    Text(player.username, style = MaterialTheme.typography.headlineMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LeagueBadgePill(elo = player.elo.toInt())
                    Text("Galibiyet / Mağlubiyet: ${player.wins}G / ${player.losses}M")
                    Text("Galibiyet Serisi: ${player.streak}")
                    Text("Haftalık Değişim: ${if (player.weeklyDelta >= 0) "+" else ""}${player.weeklyDelta}")
                }
            },
            confirmButton = {
                if (userProfile != null && player.userId != userProfile.userId) {
                    Button(onClick = { onAddFriend(player); inspectedPlayer = null }) {
                        Text("Arkadaş Ekle")
                    }
                } else {
                    Button(onClick = { inspectedPlayer = null }) { Text("Tamam") }
                }
            },
            dismissButton = {
                if (userProfile != null && player.userId != userProfile.userId) {
                    TextButton(onClick = { inspectedPlayer = null }) { Text("Kapat") }
                }
            }
        )
    }
}
