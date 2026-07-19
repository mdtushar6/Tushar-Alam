package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.util.NotificationHelper

class BrainPalRepository(private val context: Context) {

    private val database: BrainPalDatabase by lazy {
        Room.databaseBuilder(
            context.applicationContext,
            BrainPalDatabase::class.java,
            "brainpal_database"
        ).fallbackToDestructiveMigration().build()
    }

    private val dao = database.dao()

    val allLimits: Flow<List<ScrollLimitEntity>> = dao.getAllScrollLimitsFlow()
    val leaderboard: Flow<List<FriendEntity>> = dao.getLeaderboardFlow()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.getAllFocusSessionsFlow()
    val userFlow: Flow<UserEntity?> = dao.getUserFlow()
    val focusStreakFlow: Flow<FocusStreakEntity?> = dao.getFocusStreakFlow()

    fun getTodayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formatter.format(Date())
    }

    fun getYesterdayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.DATE, -1)
        return formatter.format(calendar.time)
    }

    suspend fun getTodayLimit(): ScrollLimitEntity {
        val today = getTodayDateString()
        var entity = dao.getScrollLimitByDate(today)
        if (entity == null) {
            entity = ScrollLimitEntity(date = today, limitCount = 100)
            dao.insertScrollLimit(entity)
        }
        return entity
    }

    suspend fun updateLimitCount(newLimit: Int) {
        val todayEntity = getTodayLimit()
        dao.insertScrollLimit(todayEntity.copy(limitCount = newLimit))
    }

    suspend fun incrementScrollCount(platform: String) {
        val todayEntity = getTodayLimit()
        val updated = when (platform.lowercase()) {
            "instagram" -> todayEntity.copy(
                instagramCount = todayEntity.instagramCount + 1,
                lastUpdated = System.currentTimeMillis()
            )
            "facebook" -> todayEntity.copy(
                facebookCount = todayEntity.facebookCount + 1,
                lastUpdated = System.currentTimeMillis()
            )
            "youtube" -> todayEntity.copy(
                youtubeCount = todayEntity.youtubeCount + 1,
                lastUpdated = System.currentTimeMillis()
            )
            "tiktok" -> todayEntity.copy(
                tiktokCount = todayEntity.tiktokCount + 1,
                lastUpdated = System.currentTimeMillis()
            )
            else -> todayEntity.copy(
                instagramCount = todayEntity.instagramCount + 1,
                lastUpdated = System.currentTimeMillis()
            )
        }
        
        // Check if total count exceeds limit
        val totalScrolls = updated.instagramCount + updated.facebookCount + updated.youtubeCount + updated.tiktokCount
        val finalEntity = if (totalScrolls >= updated.limitCount) {
            updated.copy(isLocked = true)
        } else {
            updated
        }
        dao.insertScrollLimit(finalEntity)
        
        // Also update 'Me' on leaderboard
        updateMyLeaderboardScore(totalScrolls)
    }

    suspend fun setLockedState(isLocked: Boolean) {
        val todayEntity = getTodayLimit()
        dao.insertScrollLimit(todayEntity.copy(isLocked = isLocked))
    }

    suspend fun updateScreenTime(minutes: Long) {
        val todayEntity = getTodayLimit()
        dao.insertScrollLimit(todayEntity.copy(screenTimeMinutes = todayEntity.screenTimeMinutes + minutes))
    }

    suspend fun insertFocusSession(challengeType: String, durationMinutes: Int) {
        val today = getTodayDateString()
        dao.insertFocusSession(FocusSessionEntity(date = today, durationMinutes = durationMinutes, challengeType = challengeType))
        recordFocusSessionStreak()
    }

    suspend fun loginUser(username: String, email: String) {
        val hash = kotlin.math.abs(username.hashCode() % 1000000)
        val formattedHash = String.format("%06d", hash)
        val uniqueId = "BP-$formattedHash"
        
        val user = UserEntity(
            username = username,
            email = email,
            isLoggedIn = true,
            loginTime = System.currentTimeMillis(),
            userIdCode = uniqueId
        )
        dao.insertUser(user)
        updateMyLeaderboardWithUserId(username, uniqueId)
    }

    suspend fun logoutUser() {
        val currentUser = dao.getUser()
        if (currentUser != null) {
            dao.insertUser(currentUser.copy(isLoggedIn = false))
        } else {
            dao.insertUser(UserEntity(username = "", isLoggedIn = false))
        }
    }

    suspend fun getOrCreateFocusStreak(): FocusStreakEntity {
        var streak = dao.getFocusStreak()
        if (streak == null) {
            streak = FocusStreakEntity(currentStreak = 0, maxStreak = 0, lastActiveDate = "")
            dao.insertFocusStreak(streak)
        }
        return streak
    }

    suspend fun recordFocusSessionStreak() {
        val today = getTodayDateString()
        val streak = getOrCreateFocusStreak()
        
        if (streak.lastActiveDate == today) {
            return
        }
        
        val yesterday = getYesterdayDateString()
        val newCurrentStreak = if (streak.lastActiveDate == yesterday || streak.lastActiveDate.isEmpty()) {
            streak.currentStreak + 1
        } else {
            1
        }
        
        val newMaxStreak = maxOf(newCurrentStreak, streak.maxStreak)
        val updatedStreak = streak.copy(
            currentStreak = newCurrentStreak,
            maxStreak = newMaxStreak,
            lastActiveDate = today
        )
        dao.insertFocusStreak(updatedStreak)
        
        // Congratulate them with a notification for maintaining their streak!
        if (newCurrentStreak > 0) {
            NotificationHelper.showStreakMilestoneNotification(context, newCurrentStreak)
        }
    }

    suspend fun incrementFocusStreakManually() {
        val streak = getOrCreateFocusStreak()
        val newCurrent = streak.currentStreak + 1
        val newMax = maxOf(newCurrent, streak.maxStreak)
        dao.insertFocusStreak(streak.copy(currentStreak = newCurrent, maxStreak = newMax, lastActiveDate = getTodayDateString()))
        
        // Show immediate notification for play/test feedback!
        NotificationHelper.showStreakMilestoneNotification(context, newCurrent)
    }

    suspend fun resetFocusStreak() {
        val streak = getOrCreateFocusStreak()
        dao.insertFocusStreak(streak.copy(currentStreak = 0))
    }

    suspend fun populateLeaderboard() {
        val currentList = dao.getLeaderboardFlow().firstOrNull()
        if (currentList.isNullOrEmpty()) {
            val meUser = dao.getUser()
            val myId = meUser?.userIdCode ?: "BP-777888"
            val myName = if (meUser != null) "${meUser.username} (You)" else "Tushar (You)"
            dao.insertFriend(FriendEntity(name = myName, scrolls = 0, streak = 5, isMe = true, badge = "Warrior", userIdCode = myId))
            dao.insertFriend(FriendEntity(name = "Rahat Hasan", scrolls = 45, streak = 12, isMe = false, badge = "Zen Master", userIdCode = "BP-829304"))
            dao.insertFriend(FriendEntity(name = "Nusrat Jahan", scrolls = 78, streak = 8, isMe = false, badge = "Focus Champ", userIdCode = "BP-473910"))
            dao.insertFriend(FriendEntity(name = "Siam Ahmed", scrolls = 120, streak = 3, isMe = false, badge = "Scrolling Zombie", userIdCode = "BP-102938"))
            dao.insertFriend(FriendEntity(name = "Anika Tabassum", scrolls = 156, streak = 0, isMe = false, badge = "Phone Addict", userIdCode = "BP-562910"))
        }
    }

    private suspend fun updateMyLeaderboardScore(scrolls: Int) {
        val list = dao.getLeaderboardFlow().firstOrNull() ?: emptyList()
        val me = list.firstOrNull { it.isMe }
        val meUser = dao.getUser()
        val myId = meUser?.userIdCode ?: me?.userIdCode ?: "BP-777888"
        val myName = if (meUser != null) "${meUser.username} (You)" else (me?.name ?: "Tushar (You)")
        if (me != null) {
            dao.insertFriend(me.copy(scrolls = scrolls, name = myName, userIdCode = myId))
        } else {
            dao.insertFriend(FriendEntity(name = myName, scrolls = scrolls, streak = 5, isMe = true, badge = "Warrior", userIdCode = myId))
        }
    }

    suspend fun updateMyLeaderboardWithUserId(username: String, userIdCode: String) {
        val list = dao.getLeaderboardFlow().firstOrNull() ?: emptyList()
        val me = list.firstOrNull { it.isMe }
        val displayName = "$username (You)"
        if (me != null) {
            dao.insertFriend(me.copy(name = displayName, userIdCode = userIdCode))
        } else {
            dao.insertFriend(FriendEntity(name = displayName, scrolls = 0, streak = 0, isMe = true, badge = "Warrior", userIdCode = userIdCode))
        }
    }

    // Add friend with unique ID. Returns error string if invalid or duplicate, null if success.
    suspend fun addFriendWithId(friendName: String, friendUserIdCode: String, lang: String): String? {
        val formattedCode = friendUserIdCode.trim().uppercase()
        
        // 1. Validate format
        if (!formattedCode.matches(Regex("^BP-\\d{6}$"))) {
            return if (lang == "bn") "ইউজার আইডি অবশ্যই BP-XXXXXX ফরম্যাটে হতে হবে (যেমন: BP-123456)" else "User ID must be in BP-XXXXXX format (e.g., BP-123456)"
        }

        // 2. Prevent adding self
        val meUser = dao.getUser()
        val myId = meUser?.userIdCode ?: ""
        if (formattedCode == myId) {
            return if (lang == "bn") "আপনি নিজেকে বন্ধু হিসেবে যোগ করতে পারবেন না!" else "You cannot add yourself as a friend!"
        }

        // 3. Prevent duplicate user ID
        val currentList = dao.getLeaderboardFlow().firstOrNull() ?: emptyList()
        val isDuplicate = currentList.any { it.userIdCode.uppercase() == formattedCode }
        if (isDuplicate) {
            return if (lang == "bn") "এই ইউজার আইডি ইতিমধ্যে আপনার ফ্রেন্ড লিস্টে যোগ করা আছে!" else "This User ID is already added to your friend list!"
        }

        // 4. Success: Insert the new friend with a unique, non-duplicable code
        val scrolls = kotlin.random.Random.nextInt(20, 160)
        val streak = kotlin.random.Random.nextInt(1, 15)
        val badges = listOf("Fighter", "Zen Beginner", "Focus Rookie", "Screen Warrior", "Dopamine Conqueror")
        val randomBadge = badges.random()

        val finalName = if (friendName.trim().isBlank()) {
            if (lang == "bn") "বন্ধু (${formattedCode})" else "Friend (${formattedCode})"
        } else {
            friendName.trim()
        }

        dao.insertFriend(
            FriendEntity(
                name = finalName,
                scrolls = scrolls,
                streak = streak,
                isMe = false,
                badge = randomBadge,
                userIdCode = formattedCode
            )
        )
        return null
    }
}
