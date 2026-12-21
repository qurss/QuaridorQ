package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_matches")
data class LocalMatchEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val mode: String,
    val playerCount: Int,
    val difficulty: String?,
    val playerNamesJson: String,
    val movesJson: String,
    val winnerIndex: Int?,
    val userPlayerIndex: Int = 0,
    val moveCount: Int,
    val bestWallDelay: Int,
    val durationMs: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.7f,
    val hapticsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val visualEffectsEnabled: Boolean = true,
    val lowPerformanceMode: Boolean = false,
    val showValidMoves: Boolean = true,
    val showShortestPathHint: Boolean = false,
    val boardThemeId: String = "WALNUT_IVORY",
    val uiThemeMode: String = "DARK", // DARK (default tournament gold), LIGHT, SYSTEM
    val pawnStyleId: String = "CLASSIC_TURNED",
    val wallStyleId: String = "ALTIN_BARIYER",
    val notificationsEnabled: Boolean = true,
    val allowFriendInvites: Boolean = true,
    val publicProfileVisible: Boolean = true,
    val guestDisplayName: String = "Misafir Oyuncu",
    val selectedAvatarId: String = "avatar_brass_crown",
    val primaryPawnColorIndex: Int = 0,
    val guestRatingEstimate: Int = 1200,
    val guestWins: Int = 0,
    val guestLosses: Int = 0,
    val guestStreak: Int = 0,
    val guestAchievementsCsv: String = "",
    val xp: Int = 0,
    val dailyQuestDate: String = "",
    val dailyQuestProgressCsv: String = "",
    val dailyQuestClaimedCsv: String = "",
    val solvedPuzzleIdsCsv: String = "",
    val tournamentCupsWon: Int = 0,
    val tournamentRound: Int = 0,
    val totalMatchesPlayed: Int = 0,
    val selectedProfileFrameId: String = "frame_classic",
    val selectedPawnAuraId: String = "aura_pulse_gold",
    val selectedMoveAnimId: String = "anim_classic",
    val selectedWallEffectId: String = "wall_fx_gold",
    val selectedTitleId: String = "title_novice",
    val showEvalBar: Boolean = true,
    val boardFlipped: Boolean = false,
    val accentPaletteId: String = "GOLD",
    val soundThemeId: String = "WOOD"
)

@Dao
interface LocalMatchDao {
    @Query("SELECT * FROM local_matches ORDER BY createdAtMs DESC LIMIT 100")
    fun observeRecentMatches(): Flow<List<LocalMatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: LocalMatchEntity): Long

    @Query("DELETE FROM local_matches")
    suspend fun clearAll()
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun getSettingsOnce(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)
}

@Database(
    entities = [LocalMatchEntity::class, UserSettingsEntity::class],
    version = 6,
    exportSchema = false
)
abstract class QuoridorDatabase : RoomDatabase() {
    abstract fun localMatchDao(): LocalMatchDao
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: QuoridorDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN xp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN dailyQuestDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN dailyQuestProgressCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN dailyQuestClaimedCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN solvedPuzzleIdsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN tournamentCupsWon INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN tournamentRound INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE user_settings SET wallStyleId = 'ALTIN_BARIYER' WHERE wallStyleId = 'WALNUT_BRASS'")
                db.execSQL("UPDATE user_settings SET uiThemeMode = 'DARK' WHERE uiThemeMode = 'LIGHT'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN totalMatchesPlayed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedProfileFrameId TEXT NOT NULL DEFAULT 'frame_classic'")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedPawnAuraId TEXT NOT NULL DEFAULT 'aura_pulse_gold'")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedMoveAnimId TEXT NOT NULL DEFAULT 'anim_classic'")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedWallEffectId TEXT NOT NULL DEFAULT 'wall_fx_gold'")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN showEvalBar INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN boardFlipped INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE user_settings SET totalMatchesPlayed = guestWins + guestLosses")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedTitleId TEXT NOT NULL DEFAULT 'title_novice'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN accentPaletteId TEXT NOT NULL DEFAULT 'GOLD'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN soundThemeId TEXT NOT NULL DEFAULT 'WOOD'")
            }
        }

        fun getInstance(context: Context): QuoridorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuoridorDatabase::class.java,
                    "quoridor_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalRepository(private val database: QuoridorDatabase) {
    private val matchDao = database.localMatchDao()
    private val settingsDao = database.userSettingsDao()

    val recentMatches: Flow<List<LocalMatchEntity>> = matchDao.observeRecentMatches()
    val settings: Flow<UserSettingsEntity?> = settingsDao.observeSettings()

    suspend fun getSettings(): UserSettingsEntity {
        return settingsDao.getSettingsOnce() ?: UserSettingsEntity().also {
            settingsDao.upsertSettings(it)
        }
    }

    suspend fun saveSettings(settings: UserSettingsEntity) {
        settingsDao.upsertSettings(settings.copy(id = 1))
    }

    suspend fun recordLocalMatch(match: LocalMatchEntity): Long {
        return matchDao.insertMatch(match)
    }

    suspend fun updateGuestStats(
        didWin: Boolean,
        newEstimate: Int,
        newAchievements: Set<String>
    ) {
        val current = getSettings()
        val updated = current.copy(
            guestWins = current.guestWins + if (didWin) 1 else 0,
            guestLosses = current.guestLosses + if (didWin) 0 else 1,
            guestStreak = if (didWin) current.guestStreak + 1 else 0,
            guestRatingEstimate = newEstimate.coerceIn(600, 2600),
            guestAchievementsCsv = newAchievements.sorted().joinToString(",")
        )
        settingsDao.upsertSettings(updated)
    }

    suspend fun awardXp(amount: Int): Pair<Int, Int> {
        val current = getSettings()
        val prevXp = current.xp
        val nextXp = (prevXp + amount).coerceAtLeast(0)
        settingsDao.upsertSettings(current.copy(xp = nextXp))
        return prevXp to nextXp
    }

    suspend fun clearLocalHistory() {
        matchDao.clearAll()
    }
}
