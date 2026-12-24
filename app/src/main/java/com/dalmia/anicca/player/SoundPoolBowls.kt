package com.dalmia.anicca.player

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.dalmia.anicca.R

/** Plays the two bell sounds. Both are short files, loaded once and kept in memory. */
class SoundPoolBowls(
    context: Context,
) : Bowls {
    private val pool =
        SoundPool
            .Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            ).build()
    private val full = pool.load(context, R.raw.bowl_start, 1)
    private val soft = pool.load(context, R.raw.bowl_change, 1)

    private val streams = mutableListOf<Int>()

    override fun playFull() {
        streams += pool.play(full, 1f, 1f, 1, 0, 1f)
    }

    override fun playSoft() {
        streams += pool.play(soft, 1f, 1f, 1, 0, 1f)
    }

    override fun stop() {
        streams.forEach(pool::stop)
        streams.clear()
    }
}
