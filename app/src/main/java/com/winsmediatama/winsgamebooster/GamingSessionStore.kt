package com.winsmediatama.winsgamebooster

import android.content.Context

data class SessionState(
    val isRunning: Boolean,
    val elapsedMillis: Long,
    val lastSessionMillis: Long
)

object GamingSessionStore {
    private const val PREFS = "gaming_session"
    private const val KEY_START = "started_at"
    private const val KEY_LAST = "last_duration"

    fun state(context: Context, now: Long = System.currentTimeMillis()): SessionState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val start = prefs.getLong(KEY_START, 0L)
        val last = prefs.getLong(KEY_LAST, 0L)
        return if (start > 0L) {
            SessionState(true, (now - start).coerceAtLeast(0L), last)
        } else {
            SessionState(false, 0L, last)
        }
    }

    fun start(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_START, 0L) == 0L) {
            prefs.edit().putLong(KEY_START, System.currentTimeMillis()).apply()
        }
    }

    fun stop(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val start = prefs.getLong(KEY_START, 0L)
        if (start == 0L) return prefs.getLong(KEY_LAST, 0L)
        val duration = (System.currentTimeMillis() - start).coerceAtLeast(0L)
        prefs.edit().remove(KEY_START).putLong(KEY_LAST, duration).apply()
        return duration
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = millis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
        else "%02d:%02d".format(minutes, seconds)
    }
}
