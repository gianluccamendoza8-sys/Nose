package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.R
import com.example.data.LaunchPhase
import com.example.data.StreakPhaseStore
import com.example.media.SoundController
import com.example.ui.components.ChallengeOverlay
import com.example.ui.theme.MyApplicationTheme

class OverlayChallengeService : Service() {

    private lateinit var soundController: SoundController
    private lateinit var phaseStore: StreakPhaseStore
    private lateinit var windowManager: WindowManager

    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    override fun onCreate() {
        super.onCreate()
        soundController = SoundController(this)
        phaseStore = StreakPhaseStore(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_ALERT -> {
                promoteForeground(
                    title = getString(R.string.notification_alert_title),
                    body = getString(R.string.notification_alert_body)
                )
                soundController.playAlertOnce {
                    if (overlayView == null) {
                        stopForegroundAndSelf()
                    }
                }
            }

            ACTION_START_MUSIC -> {
                promoteForeground(
                    title = getString(R.string.notification_challenge_title),
                    body = getString(R.string.notification_challenge_body)
                )
                soundController.startMusicLoop()
            }

            ACTION_START_OVERLAY_CHALLENGE -> {
                promoteForeground(
                    title = getString(R.string.notification_challenge_title),
                    body = getString(R.string.notification_challenge_body)
                )
                soundController.startMusicLoop()
                showOverlayWindow()
            }

            ACTION_STOP_ALL -> {
                finishAndReturnToNormal()
            }
        }
        return START_NOT_STICKY
    }

    private fun showOverlayWindow() {
        if (!Settings.canDrawOverlays(this)) {
            finishAndReturnToNormal()
            return
        }
        removeOverlayWindow()

        val owner = OverlayLifecycleOwner().also {
            it.onCreate()
            lifecycleOwner = it
        }

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                MyApplicationTheme {
                    ChallengeOverlay(
                        onReturnToNormal = {
                            finishAndReturnToNormal()
                        }
                    )
                }
            }
        }

        @Suppress("DEPRECATION")
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            isOverlayActive = true
        }.onFailure {
            isOverlayActive = false
            owner.onDestroy()
            lifecycleOwner = null
            finishAndReturnToNormal()
        }
    }

    private fun removeOverlayWindow() {
        isOverlayActive = false
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun finishAndReturnToNormal() {
        removeOverlayWindow()
        soundController.releaseAll()
        phaseStore.setPhase(LaunchPhase.ALERT_ARMED)
        stopForegroundAndSelf()
    }

    private fun stopForegroundAndSelf() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun promoteForeground(title: String, body: String) {
        val notification = buildNotification(title, body)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        removeOverlayWindow()
        soundController.releaseAll()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile
        var isOverlayActive: Boolean = false
            private set

        const val ACTION_PLAY_ALERT = "com.example.action.PLAY_ALERT"
        const val ACTION_START_MUSIC = "com.example.action.START_MUSIC"
        const val ACTION_START_OVERLAY_CHALLENGE = "com.example.action.START_OVERLAY_CHALLENGE"
        const val ACTION_STOP_ALL = "com.example.action.STOP_ALL"

        private const val CHANNEL_ID = "streak_alert_channel"
        private const val NOTIFICATION_ID = 4041
    }
}
