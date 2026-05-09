package com.company.ussdenroller

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

object RateLimiter {

    private const val PREFS_NAME = "rate_limiter_prefs"
    private const val KEY_DATE = "last_date"
    private const val KEY_COUNT = "daily_count"
    private const val MAX_DAILY_LIMIT = 100

    private var stoppedManually = false
    private var isPaused = false

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun checkAndResetDaily(context: Context) {
        val prefs = getPrefs(context)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val lastDate = prefs.getString(KEY_DATE, "")

        if (today != lastDate) {
            prefs.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_COUNT, 0)
                .apply()
        }
    }

    fun getDailyCount(context: Context): Int {
        checkAndResetDaily(context)
        return getPrefs(context).getInt(KEY_COUNT, 0)
    }

    fun resetSession() {
        stoppedManually = false
        isPaused = false
    }

    fun stopManually() {
        stoppedManually = true
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun isPaused(): Boolean = isPaused
    fun isStopped(): Boolean = stoppedManually

    /**
     * Enforces delay and daily cap.
     * Call this BEFORE each USSD request.
     */
    suspend fun beforeNext(context: Context, delaySeconds: Long) {
        if (stoppedManually) {
            throw IllegalStateException("Processing stopped by user")
        }

        // Handle pause
        while (isPaused) {
            delay(1000)
            if (stoppedManually) throw IllegalStateException("Processing stopped by user")
        }

        if (getDailyCount(context) >= MAX_DAILY_LIMIT) {
            throw IllegalStateException("Daily limit reached ($MAX_DAILY_LIMIT numbers)")
        }

        delay(delaySeconds * 1000)
    }

    /**
     * Call this AFTER a USSD attempt to increment daily count.
     */
    fun recordResult(context: Context) {
        checkAndResetDaily(context)
        val prefs = getPrefs(context)
        val currentCount = prefs.getInt(KEY_COUNT, 0)
        prefs.edit().putInt(KEY_COUNT, currentCount + 1).apply()
    }
}
