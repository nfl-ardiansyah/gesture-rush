package com.nopalarip.gesturerush.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.nopalarip.gesturerush.R

interface SfxPlayer {
    fun playTick(muted: Boolean)
    fun playCorrect(muted: Boolean)
    fun playTimeUp(muted: Boolean)
    fun playSkip(muted: Boolean)
    fun release()
}

class SoundEffectPlayer(context: Context) : SfxPlayer {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val tickId = soundPool.load(context, R.raw.sfx_tick, 1)
    private val correctId = soundPool.load(context, R.raw.sfx_correct, 1)
    private val timeUpId = soundPool.load(context, R.raw.sfx_timeup, 1)
    private val skipId = soundPool.load(context, R.raw.sfx_skip, 1)

    override fun playTick(muted: Boolean) {
        if (!muted) soundPool.play(tickId, 0.8f, 0.8f, 1, 0, 1.0f)
    }

    override fun playCorrect(muted: Boolean) {
        if (!muted) soundPool.play(correctId, 1.0f, 1.0f, 1, 0, 1.0f)
    }

    override fun playTimeUp(muted: Boolean) {
        if (!muted) soundPool.play(timeUpId, 1.0f, 1.0f, 1, 0, 1.0f)
    }

    override fun playSkip(muted: Boolean) {
        if (!muted) soundPool.play(skipId, 0.7f, 0.7f, 1, 0, 1.0f)
    }

    override fun release() {
        soundPool.release()
    }
}

object NoOpSfxPlayer : SfxPlayer {
    override fun playTick(muted: Boolean) = Unit
    override fun playCorrect(muted: Boolean) = Unit
    override fun playTimeUp(muted: Boolean) = Unit
    override fun playSkip(muted: Boolean) = Unit
    override fun release() = Unit
}
