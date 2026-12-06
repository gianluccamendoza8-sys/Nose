package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.example.data.LaunchPhase
import com.example.data.StreakPhaseStore
import com.example.overlay.OverlayChallengeService
import com.example.ui.components.ChallengeOverlay
import com.example.ui.components.OverlayPermissionScreen
import com.example.ui.components.StartVideoScreen
import com.example.ui.theme.MyApplicationTheme

private enum class ActivityMode {
    BLANK_EXITING,
    PERMISSION_SETUP,
    PLAYING_START_VIDEO,
    IN_APP_CHALLENGE
}

class MainActivity : ComponentActivity() {

    private lateinit var phaseStore: StreakPhaseStore
    private var activityMode by mutableStateOf(ActivityMode.BLANK_EXITING)
    private var allowInAppFallback by mutableStateOf(false)
    private var awaitingOverlaySettingsReturn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        phaseStore = StreakPhaseStore(this)
        handleCurrentPhase()

        setContent {
            MyApplicationTheme {
                when (activityMode) {
                    ActivityMode.BLANK_EXITING -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        )
                    }

                    ActivityMode.PERMISSION_SETUP -> {
                        OverlayPermissionScreen(
                            onGrantPermissionClick = {
                                awaitingOverlaySettingsReturn = true
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                startActivity(intent)
                            },
                            onContinueInAppClick = {
                                allowInAppFallback = true
                                triggerAlertAndKickOut()
                            }
                        )
                    }

                    ActivityMode.PLAYING_START_VIDEO -> {
                        BackHandler(enabled = true) {
                            // Prevent interrupting Start.mp4 sequence prematurely
                        }
                        StartVideoScreen(
                            onVideoFinished = {
                                onStartVideoCompleted()
                            }
                        )
                    }

                    ActivityMode.IN_APP_CHALLENGE -> {
                        BackHandler(enabled = true) {
                            // Keep challenge active until 50 coins or 10s Matrix finishes
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        ) {
                            ChallengeOverlay(
                                onReturnToNormal = {
                                    stopServiceAction(OverlayChallengeService.ACTION_STOP_ALL)
                                    phaseStore.setPhase(LaunchPhase.ALERT_ARMED)
                                    exitToHomeScreen()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (awaitingOverlaySettingsReturn) {
            awaitingOverlaySettingsReturn = false
            if (Settings.canDrawOverlays(this) &&
                phaseStore.getPhase() == LaunchPhase.ALERT_ARMED
            ) {
                triggerAlertAndKickOut()
            }
        }
    }

    private fun handleCurrentPhase() {
        if (OverlayChallengeService.isOverlayActive) {
            activityMode = ActivityMode.BLANK_EXITING
            exitToHomeScreen()
            return
        }
        when (phaseStore.getPhase()) {
            LaunchPhase.ALERT_ARMED -> {
                if (Settings.canDrawOverlays(this) || allowInAppFallback) {
                    triggerAlertAndKickOut()
                } else {
                    activityMode = ActivityMode.PERMISSION_SETUP
                }
            }

            LaunchPhase.VIDEO_NEXT -> {
                activityMode = ActivityMode.PLAYING_START_VIDEO
                startServiceAction(OverlayChallengeService.ACTION_START_MUSIC)
            }
        }
    }

    private fun triggerAlertAndKickOut() {
        activityMode = ActivityMode.BLANK_EXITING
        phaseStore.setPhase(LaunchPhase.VIDEO_NEXT)
        startServiceAction(OverlayChallengeService.ACTION_PLAY_ALERT)
        exitToHomeScreen()
    }

    private fun onStartVideoCompleted() {
        phaseStore.setPhase(LaunchPhase.ALERT_ARMED)
        if (Settings.canDrawOverlays(this)) {
            startServiceAction(OverlayChallengeService.ACTION_START_OVERLAY_CHALLENGE)
            exitToHomeScreen()
        } else {
            activityMode = ActivityMode.IN_APP_CHALLENGE
        }
    }

    private fun startServiceAction(action: String) {
        val intent = Intent(this, OverlayChallengeService::class.java).apply {
            this.action = action
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopServiceAction(action: String) {
        val intent = Intent(this, OverlayChallengeService::class.java).apply {
            this.action = action
        }
        startService(intent)
    }

    private fun exitToHomeScreen() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}
