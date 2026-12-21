package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val labelTr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PLAY("Oyna", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_play"),
    SOCIAL("Sosyal", Icons.Rounded.Group, Icons.Outlined.Group, "nav_social"),
    LEADERBOARD("Liderlik", Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard, "nav_leaderboard"),
    PROFILE("Profil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
    SETTINGS("Ayarlar", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

sealed class AppOverlayScreen {
    data object None : AppOverlayScreen()
    data object AiSetup : AppOverlayScreen()
    data object OnlineMatchmaking : AppOverlayScreen()
    data class PrivateRoomLobby(val roomCode: String? = null) : AppOverlayScreen()
    data object ActiveGame : AppOverlayScreen()
    data object Puzzles : AppOverlayScreen()
    data object Tutorial : AppOverlayScreen()
    data object TournamentCup : AppOverlayScreen()
    data object DailyQuests : AppOverlayScreen()
    data object Cosmetics : AppOverlayScreen()
    data object CustomMatch : AppOverlayScreen()
}
