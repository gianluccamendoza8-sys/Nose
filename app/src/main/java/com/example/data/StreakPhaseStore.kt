package com.example.data

import android.content.Context
import android.content.SharedPreferences

enum class LaunchPhase {
    ALERT_ARMED,
    VIDEO_NEXT
}

class StreakPhaseStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPhase(): LaunchPhase {
        val raw = prefs.getString(KEY_PHASE, LaunchPhase.ALERT_ARMED.name)
        return runCatching { LaunchPhase.valueOf(raw ?: LaunchPhase.ALERT_ARMED.name) }
            .getOrDefault(LaunchPhase.ALERT_ARMED)
    }

    fun setPhase(phase: LaunchPhase) {
        prefs.edit().putString(KEY_PHASE, phase.name).commit()
    }

    companion object {
        private const val PREFS_NAME = "streak_alert_prefs"
        private const val KEY_PHASE = "launch_phase"
    }
}
