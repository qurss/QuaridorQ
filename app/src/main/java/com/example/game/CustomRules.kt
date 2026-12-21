package com.example.game

import androidx.compose.runtime.Immutable
import kotlin.random.Random

/**
 * Sentinel value stored in PlayerState.wallsRemaining when infinite wall mode is active.
 */
const val INFINITE_WALLS = 999

enum class BoardPreset(
    val labelTr: String,
    val subtitleTr: String
) {
    KLASIK("Klasik", "Boş standart 9×9 arena"),
    MERKEZ_KALE("Merkez Kale", "Ortada simetrik bariyerler"),
    CIFT_KAPI("Çift Kapı", "Kanatlardan geçiş kapıları"),
    ZIKZAK("Zikzak", "Çapraz taktik duvarlar"),
    DIKEY_KORIDOR("Dikey Koridor", "Daralan merkez şeritleri"),
    SURPRIZ_LABIRENT("Sürpriz", "Her maçta yeni rastgele arena")
}

@Immutable
data class CustomGameRules(
    val infiniteWalls: Boolean = false,
    val startingWallsPerPlayer: Int? = null,
    val opponentWallsOverride: Int? = null,
    val wallRegenEveryMoves: Int = 0,
    val boardPreset: BoardPreset = BoardPreset.KLASIK,
    val turnTimeSec: Int = 60,
    val allowUndo: Boolean = true,
    val allowHints: Boolean = true,
    val opponentStarts: Boolean = false,
    val randomizeStarter: Boolean = false,
    val customPlayer1Name: String = "",
    val customPlayer2Name: String = ""
) {
    val isStandardRules: Boolean
        get() = !infiniteWalls &&
            startingWallsPerPlayer == null &&
            opponentWallsOverride == null &&
            wallRegenEveryMoves == 0 &&
            boardPreset == BoardPreset.KLASIK

    fun summaryBadgeTr(): String = buildList {
        when {
            infiniteWalls -> add("∞ Sonsuz Duvar")
            startingWallsPerPlayer != null -> add("$startingWallsPerPlayer Duvar")
        }
        if (opponentWallsOverride != null && !infiniteWalls) {
            add("Handikap $opponentWallsOverride")
        }
        if (wallRegenEveryMoves > 0 && !infiniteWalls) {
            add("+1/$wallRegenEveryMoves Hml")
        }
        if (boardPreset != BoardPreset.KLASIK) {
            add(boardPreset.labelTr)
        }
    }.joinToString(" • ")
}

@Immutable
data class CustomModePreset(
    val id: String,
    val titleTr: String,
    val subtitleTr: String,
    val badgeTr: String,
    val rules: CustomGameRules
)

object CustomModeCatalog {
    val PRESETS: List<CustomModePreset> = listOf(
        CustomModePreset(
            id = "infinite_walls",
            titleTr = "Sonsuz Duvar",
            subtitleTr = "Duvarlar hiç bitmez! Sadece yol kapatma yasağı geçerli.",
            badgeTr = "∞ Popüler",
            rules = CustomGameRules(
                infiniteWalls = true,
                boardPreset = BoardPreset.KLASIK,
                turnTimeSec = 45,
                allowUndo = true,
                allowHints = true
            )
        ),
        CustomModePreset(
            id = "no_walls_sprint",
            titleTr = "Duvarsız Yarış",
            subtitleTr = "Sadece piyon hızı, atlama ve çapraz taktikleri.",
            badgeTr = "0 Duvar",
            rules = CustomGameRules(
                infiniteWalls = false,
                startingWallsPerPlayer = 0,
                boardPreset = BoardPreset.KLASIK,
                turnTimeSec = 15,
                allowUndo = false,
                allowHints = false
            )
        ),
        CustomModePreset(
            id = "fortress_siege",
            titleTr = "Kale Kuşatması",
            subtitleTr = "Merkez kale engelleri ve oyuncu başı 15 duvar.",
            badgeTr = "15 Duvar",
            rules = CustomGameRules(
                startingWallsPerPlayer = 15,
                boardPreset = BoardPreset.MERKEZ_KALE,
                turnTimeSec = 60,
                allowUndo = true,
                allowHints = true
            )
        ),
        CustomModePreset(
            id = "regen_tactics",
            titleTr = "Yenilenen Duvar",
            subtitleTr = "4 duvarla başla; her 3 hamlede +1 yeni duvar kazan.",
            badgeTr = "+1/3",
            rules = CustomGameRules(
                startingWallsPerPlayer = 4,
                wallRegenEveryMoves = 3,
                boardPreset = BoardPreset.CIFT_KAPI,
                turnTimeSec = 45,
                allowUndo = true,
                allowHints = true
            )
        ),
        CustomModePreset(
            id = "blitz_duel",
            titleTr = "Yıldırım 15sn",
            subtitleTr = "Hızlı karar, geri alma kapalı, 15 saniye süre.",
            badgeTr = "15 sn",
            rules = CustomGameRules(
                startingWallsPerPlayer = 10,
                boardPreset = BoardPreset.DIKEY_KORIDOR,
                turnTimeSec = 15,
                allowUndo = false,
                allowHints = false
            )
        ),
        CustomModePreset(
            id = "surprise_maze",
            titleTr = "Sürpriz Labirent",
            subtitleTr = "Her maçta yeni rastgele bariyerler ve sonsuz duvar!",
            badgeTr = "∞ Arena",
            rules = CustomGameRules(
                infiniteWalls = true,
                boardPreset = BoardPreset.SURPRIZ_LABIRENT,
                turnTimeSec = 60,
                allowUndo = true,
                allowHints = true
            )
        )
    )

    /**
     * Generates deterministic starting horizontal & vertical wall sets for a [BoardPreset].
     * Every generated wall is guaranteed to be non-overlapping, non-crossing, and keeps
     * a valid shortest path open for every player.
     */
    fun generatePresetWalls(
        preset: BoardPreset,
        players: List<PlayerState>,
        seed: Long = System.nanoTime()
    ): Pair<Set<Pair<Int, Int>>, Set<Pair<Int, Int>>> {
        val h = LinkedHashSet<Pair<Int, Int>>()
        val v = LinkedHashSet<Pair<Int, Int>>()

        fun tryAdd(wall: Wall) {
            if (!wall.isInBounds()) return
            val anchor = wall.row to wall.col
            when (wall.orientation) {
                WallOrientation.HORIZONTAL -> {
                    if (anchor in h || anchor in v || (wall.row to (wall.col - 1)) in h || (wall.row to (wall.col + 1)) in h) return
                    h.add(anchor)
                    val ok = players.all { QuoridorEngine.shortestPathLength(it, h, v) >= 0 }
                    if (!ok) h.remove(anchor)
                }
                WallOrientation.VERTICAL -> {
                    if (anchor in v || anchor in h || ((wall.row - 1) to wall.col) in v || ((wall.row + 1) to wall.col) in v) return
                    v.add(anchor)
                    val ok = players.all { QuoridorEngine.shortestPathLength(it, h, v) >= 0 }
                    if (!ok) v.remove(anchor)
                }
            }
        }

        when (preset) {
            BoardPreset.KLASIK -> Unit
            BoardPreset.MERKEZ_KALE -> {
                tryAdd(Wall(2, 3, WallOrientation.HORIZONTAL))
                tryAdd(Wall(5, 4, WallOrientation.HORIZONTAL))
                tryAdd(Wall(3, 1, WallOrientation.VERTICAL))
                tryAdd(Wall(3, 6, WallOrientation.VERTICAL))
            }
            BoardPreset.CIFT_KAPI -> {
                tryAdd(Wall(2, 0, WallOrientation.HORIZONTAL))
                tryAdd(Wall(2, 6, WallOrientation.HORIZONTAL))
                tryAdd(Wall(5, 0, WallOrientation.HORIZONTAL))
                tryAdd(Wall(5, 6, WallOrientation.HORIZONTAL))
            }
            BoardPreset.ZIKZAK -> {
                tryAdd(Wall(1, 2, WallOrientation.HORIZONTAL))
                tryAdd(Wall(3, 5, WallOrientation.HORIZONTAL))
                tryAdd(Wall(4, 2, WallOrientation.HORIZONTAL))
                tryAdd(Wall(6, 5, WallOrientation.HORIZONTAL))
            }
            BoardPreset.DIKEY_KORIDOR -> {
                tryAdd(Wall(1, 2, WallOrientation.VERTICAL))
                tryAdd(Wall(5, 2, WallOrientation.VERTICAL))
                tryAdd(Wall(1, 5, WallOrientation.VERTICAL))
                tryAdd(Wall(5, 5, WallOrientation.VERTICAL))
            }
            BoardPreset.SURPRIZ_LABIRENT -> {
                val rng = Random(seed)
                val targetCount = if (players.size == 4) 6 else 8
                var attempts = 0
                while (h.size + v.size < targetCount && attempts < 80) {
                    attempts++
                    val r = rng.nextInt(1, 7)
                    val c = rng.nextInt(1, 7)
                    val orient = if (rng.nextBoolean()) WallOrientation.HORIZONTAL else WallOrientation.VERTICAL
                    tryAdd(Wall(r, c, orient))
                }
            }
        }
        return h to v
    }
}
