package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.example.R

class SoundController(private val context: Context) {
    private var alertPlayer: MediaPlayer? = null
    private var musicPlayer: MediaPlayer? = null

    fun playAlertOnce(onComplete: () -> Unit) {
        stopAlert()
        val player = createPlayer(R.raw.alert, looping = false)
        if (player == null) {
            onComplete()
            return
        }
        alertPlayer = player.apply {
            setOnCompletionListener {
                stopAlert()
                onComplete()
            }
            setOnErrorListener { _, _, _ ->
                stopAlert()
                onComplete()
                true
            }
            start()
        }
    }

    fun startMusicLoop() {
        if (musicPlayer?.isPlaying == true) return
        stopMusic()
        musicPlayer = createPlayer(R.raw.music, looping = true)?.apply {
            start()
        }
    }

    fun stopAlert() {
        runCatching {
            alertPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        alertPlayer = null
    }

    fun stopMusic() {
        runCatching {
            musicPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        musicPlayer = null
    }

    fun releaseAll() {
        stopAlert()
        stopMusic()
    }

    private fun createPlayer(@RawRes resId: Int, looping: Boolean): MediaPlayer? {
        return runCatching {
            MediaPlayer.create(context.applicationContext, resId)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                isLooping = looping
            }
        }.getOrNull()
    }
}
