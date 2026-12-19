package com.nopalarip.gesturerush.ui.audio

import android.content.Context
import android.media.MediaPlayer
import com.nopalarip.gesturerush.R

class LobbyMusicPlayer(context: Context) {
    private var mediaPlayer: MediaPlayer? = MediaPlayer.create(context, R.raw.bgm_lobby)?.apply {
        isLooping = true
        setVolume(0.28f, 0.28f)
    }

    fun update(shouldPlay: Boolean) {
        val player = mediaPlayer ?: return
        if (shouldPlay && !player.isPlaying) {
            player.start()
        } else if (!shouldPlay && player.isPlaying) {
            player.pause()
        }
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
