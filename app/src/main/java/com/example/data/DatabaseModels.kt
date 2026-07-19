package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "scroll_limits")
data class ScrollLimitEntity(
    @PrimaryKey val date: String, // format: YYYY-MM-DD
    val instagramCount: Int = 0,
    val facebookCount: Int = 0,
    val youtubeCount: Int = 0,
    val tiktokCount: Int = 0,
    val limitCount: Int = 100, // max scrolls allowed
    val isLocked: Boolean = false,
    val screenTimeMinutes: Long = 0,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "friends_leaderboard")
data class FriendEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val scrolls: Int,
    val streak: Int,
    val isMe: Boolean = false,
    val badge: String = "Novice",
    val userIdCode: String = ""
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val durationMinutes: Int,
    val challengeType: String, // "Math", "Meditation", "Reading", "Walk"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserEntity(
    @PrimaryKey val id: Int = 1,
    val username: String,
    val email: String = "",
    val isLoggedIn: Boolean = false,
    val loginTime: Long = 0L,
    val userIdCode: String = ""
)

@Entity(tableName = "focus_streaks")
data class FocusStreakEntity(
    @PrimaryKey val id: Int = 1,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val lastActiveDate: String = "" // format: YYYY-MM-DD
)

@Dao
interface BrainPalDao {
    @Query("SELECT * FROM scroll_limits WHERE date = :date")
    suspend fun getScrollLimitByDate(date: String): ScrollLimitEntity?

    @Query("SELECT * FROM scroll_limits ORDER BY date DESC")
    fun getAllScrollLimitsFlow(): Flow<List<ScrollLimitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScrollLimit(entity: ScrollLimitEntity)

    @Query("SELECT * FROM friends_leaderboard ORDER BY scrolls ASC, streak DESC")
    fun getLeaderboardFlow(): Flow<List<FriendEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriend(friend: FriendEntity)

    @Query("DELETE FROM friends_leaderboard")
    suspend fun clearLeaderboard()

    @Query("SELECT * FROM focus_sessions ORDER BY timestamp DESC")
    fun getAllFocusSessionsFlow(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)

    // User profile queries
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserFlow(): Flow<UserEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUser(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clearUser()

    // Focus streak queries
    @Query("SELECT * FROM focus_streaks WHERE id = 1")
    fun getFocusStreakFlow(): Flow<FocusStreakEntity?>

    @Query("SELECT * FROM focus_streaks WHERE id = 1")
    suspend fun getFocusStreak(): FocusStreakEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusStreak(streak: FocusStreakEntity)
}

@Database(
    entities = [
        ScrollLimitEntity::class,
        FriendEntity::class,
        FocusSessionEntity::class,
        UserEntity::class,
        FocusStreakEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class BrainPalDatabase : RoomDatabase() {
    abstract fun dao(): BrainPalDao
}
