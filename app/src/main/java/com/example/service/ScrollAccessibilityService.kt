package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.data.BrainPalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScrollAccessibilityService : AccessibilityService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private lateinit var repository: BrainPalRepository

    private var lastScrollTime = 0L
    private val SCROLL_THROTTLE_MS = 1500L // 1.5 seconds cooldown to count single reel swipe

    companion object {
        private const val TAG = "ScrollService"
        val socialPackages = setOf(
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.lite",
            "com.google.android.youtube",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill"
        )
    }

    override fun onCreate() {
        super.onCreate()
        repository = BrainPalRepository(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return
        if (!socialPackages.contains(packageName)) return

        // 1. Check if the user is locked out due to limit reached
        serviceScope.launch(Dispatchers.Main) {
            val todayLimit = repository.getTodayLimit()
            if (todayLimit.isLocked) {
                // If they are locked out, redirect to BrainPal's overlay/unlock view
                Log.d(TAG, "Redirecting user to unlock screen! Social App locked.")
                val intent = Intent(applicationContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("LOCK_TRIGGERED", true)
                }
                startActivity(intent)
                return@launch
            }

            // 2. Count scrolls on social platforms
            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastScrollTime > SCROLL_THROTTLE_MS) {
                    lastScrollTime = currentTime
                    val platform = getPlatformName(packageName)
                    Log.d(TAG, "Scroll detected on $platform!")
                    repository.incrementScrollCount(platform)
                }
            }
        }
    }

    private fun getPlatformName(packageName: String): String {
        return when {
            packageName.contains("instagram") -> "Instagram"
            packageName.contains("facebook") -> "Facebook"
            packageName.contains("youtube") -> "YouTube"
            packageName.contains("tiktok") || packageName.contains("musically") -> "TikTok"
            else -> "Social App"
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Service Interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
