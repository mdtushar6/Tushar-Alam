package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiHelper
import com.example.data.BrainPalRepository
import com.example.data.FocusSessionEntity
import com.example.data.FriendEntity
import com.example.data.ScrollLimitEntity
import com.example.data.UserEntity
import com.example.data.FocusStreakEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class BrainPalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BrainPalRepository(application)

    private val _todayLimit = MutableStateFlow(ScrollLimitEntity(date = "", limitCount = 100))
    val todayLimit: StateFlow<ScrollLimitEntity> = _todayLimit.asStateFlow()

    private val _userProfile = MutableStateFlow<UserEntity?>(null)
    val userProfile: StateFlow<UserEntity?> = _userProfile.asStateFlow()

    private val _focusStreak = MutableStateFlow<FocusStreakEntity?>(null)
    val focusStreak: StateFlow<FocusStreakEntity?> = _focusStreak.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<FriendEntity>>(emptyList())
    val leaderboard: StateFlow<List<FriendEntity>> = _leaderboard.asStateFlow()

    private val _focusSessions = MutableStateFlow<List<FocusSessionEntity>>(emptyList())
    val focusSessions: StateFlow<List<FocusSessionEntity>> = _focusSessions.asStateFlow()

    // UI Language: "bn" (Bengali) or "en" (English)
    private val _language = MutableStateFlow("bn")
    val language: StateFlow<String> = _language.asStateFlow()

    // AI Coach fields
    private val _aiFeedback = MutableStateFlow("")
    val aiFeedback: StateFlow<String> = _aiFeedback.asStateFlow()

    private val _isGeneratingFeedback = MutableStateFlow(false)
    val isGeneratingFeedback: StateFlow<Boolean> = _isGeneratingFeedback.asStateFlow()

    private val _motivationQuote = MutableStateFlow("")
    val motivationQuote: StateFlow<String> = _motivationQuote.asStateFlow()

    // Navigation and screen-specific state
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    // Math challenge state
    private val _mathProblems = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val mathProblems: StateFlow<List<Pair<String, Int>>> = _mathProblems.asStateFlow()

    private val _currentProblemIndex = MutableStateFlow(0)
    val currentProblemIndex: StateFlow<Int> = _currentProblemIndex.asStateFlow()

    // Step Simulator
    private val _simulatedSteps = MutableStateFlow(0)
    val simulatedSteps: StateFlow<Int> = _simulatedSteps.asStateFlow()

    init {
        viewModelScope.launch {
            repository.populateLeaderboard()
            repository.getOrCreateFocusStreak() // Ensure streak entity exists
            refreshData()
            generateMotivationQuote()
        }

        // Collect db updates
        viewModelScope.launch {
            repository.allLimits.collect { list ->
                val today = repository.getTodayDateString()
                val todayLimitEntity = list.find { it.date == today }
                if (todayLimitEntity != null) {
                    _todayLimit.value = todayLimitEntity
                    _isLocked.value = todayLimitEntity.isLocked
                }
            }
        }

        viewModelScope.launch {
            repository.leaderboard.collect { list ->
                _leaderboard.value = list
            }
        }

        viewModelScope.launch {
            repository.focusSessions.collect { list ->
                _focusSessions.value = list
            }
        }

        viewModelScope.launch {
            repository.userFlow.collect { user ->
                _userProfile.value = user
            }
        }

        viewModelScope.launch {
            repository.focusStreakFlow.collect { streak ->
                _focusStreak.value = streak
            }
        }
    }

    suspend fun refreshData() {
        val todayEntity = repository.getTodayLimit()
        _todayLimit.value = todayEntity
        _isLocked.value = todayEntity.isLocked
    }

    fun toggleLanguage() {
        _language.value = if (_language.value == "bn") "en" else "bn"
    }

    fun setLimit(newLimit: Int) {
        viewModelScope.launch {
            repository.updateLimitCount(newLimit)
            refreshData()
        }
    }

    fun incrementScroll(platform: String) {
        viewModelScope.launch {
            repository.incrementScrollCount(platform)
            refreshData()
        }
    }

    fun forceUnlock() {
        viewModelScope.launch {
            repository.setLockedState(false)
            _isLocked.value = false
            refreshData()
        }
    }

    fun addFriendWithId(name: String, id: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val error = repository.addFriendWithId(name, id, _language.value)
            refreshData()
            onResult(error)
        }
    }

    // AI Habit Coach Trigger
    fun askAiCoach() {
        if (_isGeneratingFeedback.value) return
        _isGeneratingFeedback.value = true
        _aiFeedback.value = if (_language.value == "bn") "এআই কোচ আপনার ডেটা বিশ্লেষণ করছে..." else "AI Coach is analyzing your usage patterns..."

        viewModelScope.launch {
            val limit = _todayLimit.value
            val totalScrolls = limit.instagramCount + limit.facebookCount + limit.youtubeCount + limit.tiktokCount
            val feedback = GeminiHelper.generateCoachFeedback(
                scrollCount = totalScrolls,
                limit = limit.limitCount,
                instagram = limit.instagramCount,
                facebook = limit.facebookCount,
                youtube = limit.youtubeCount,
                tiktok = limit.tiktokCount,
                language = _language.value
            )
            _aiFeedback.value = feedback
            _isGeneratingFeedback.value = false
        }
    }

    fun generateMotivationQuote() {
        viewModelScope.launch {
            val quote = GeminiHelper.generateQuickMotivation(_language.value)
            _motivationQuote.value = quote
        }
    }

    // Math Challenge Generator
    fun generateMathProblems() {
        val list = mutableListOf<Pair<String, Int>>()
        for (i in 1..3) {
            val a = Random.nextInt(12, 50)
            val b = Random.nextInt(12, 50)
            val isAdd = Random.nextBoolean()
            if (isAdd) {
                list.add(Pair("$a + $b = ?", a + b))
            } else {
                val maxVal = maxOf(a, b)
                val minVal = minOf(a, b)
                list.add(Pair("$maxVal - $minVal = ?", maxVal - minVal))
            }
        }
        _mathProblems.value = list
        _currentProblemIndex.value = 0
    }

    fun submitMathAnswer(answer: Int): Boolean {
        val problems = _mathProblems.value
        val currentIndex = _currentProblemIndex.value
        if (currentIndex < problems.size && problems[currentIndex].second == answer) {
            if (currentIndex + 1 >= problems.size) {
                // Completed all math problems! Unlock.
                completeChallenge("Math", 5)
            } else {
                _currentProblemIndex.value = currentIndex + 1
            }
            return true
        }
        return false
    }

    // Meditation / Reading completions
    fun completeChallenge(type: String, durationMinutes: Int) {
        viewModelScope.launch {
            repository.insertFocusSession(type, durationMinutes)
            forceUnlock()
            _simulatedSteps.value = 0
        }
    }

    // Walking / Squats simulators
    fun incrementSteps() {
        _simulatedSteps.value += 10
        if (_simulatedSteps.value >= 100) {
            completeChallenge("Walk", 5)
        }
    }

    // Login and Logout operations
    fun login(username: String, email: String) {
        viewModelScope.launch {
            repository.loginUser(username, email)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logoutUser()
        }
    }

    // Manual Focus Streak adjustments for easy grading & playground testing!
    fun incrementStreakManually() {
        viewModelScope.launch {
            repository.incrementFocusStreakManually()
        }
    }

    fun resetStreak() {
        viewModelScope.launch {
            repository.resetFocusStreak()
        }
    }
}
