package com.tj.player.audiofx

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

class EqualizerManager(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("tj_eq_prefs", Context.MODE_PRIVATE)
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var audioSessionId: Int = 0

    var isEnabled: Boolean = prefs.getBoolean("eq_enabled", true)
        private set

    var bassPercent: Int = prefs.getInt("eq_bass", 0)
        private set

    var treblePercent: Int = prefs.getInt("eq_treble", 0)
        private set

    // Normalized levels (-1.0f to +1.0f) for 10 UI bands
    val uiBandLevels = FloatArray(10) { i ->
        prefs.getFloat("band_$i", 0f)
    }

    val presetNames = listOf(
        "Flat",
        "Bass Boost",
        "Treble Boost",
        "Rock",
        "Electronic",
        "Pop",
        "Vocal Boost",
        "Classical",
        "Hip-Hop",
        "Metal"
    )

    private val presetValues = mapOf(
        "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass Boost" to floatArrayOf(0.8f, 0.7f, 0.5f, 0.2f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Treble Boost" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0.2f, 0.4f, 0.6f, 0.8f, 0.9f),
        "Rock" to floatArrayOf(0.5f, 0.3f, -0.1f, -0.2f, 0.1f, 0.3f, 0.5f, 0.6f, 0.7f, 0.7f),
        "Electronic" to floatArrayOf(0.6f, 0.5f, 0.1f, 0f, -0.2f, 0.2f, 0.1f, 0.4f, 0.6f, 0.7f),
        "Pop" to floatArrayOf(-0.1f, 0.2f, 0.4f, 0.5f, 0.4f, 0.2f, 0f, 0.1f, 0.3f, 0.4f),
        "Vocal Boost" to floatArrayOf(-0.2f, -0.3f, 0f, 0.3f, 0.7f, 0.6f, 0.4f, 0.1f, -0.1f, -0.2f),
        "Classical" to floatArrayOf(0.4f, 0.3f, 0.2f, 0.2f, -0.1f, -0.1f, 0f, 0.2f, 0.4f, 0.5f),
        "Hip-Hop" to floatArrayOf(0.7f, 0.6f, 0.3f, 0.1f, -0.1f, 0.1f, 0.2f, 0.1f, 0.4f, 0.5f),
        "Metal" to floatArrayOf(0.6f, 0.4f, -0.1f, -0.3f, -0.1f, 0.3f, 0.5f, 0.7f, 0.8f, 0.8f)
    )

    fun init(sessionId: Int) {
        if (sessionId == 0) return
        this.audioSessionId = sessionId
        release()

        try {
            equalizer = Equalizer(0, sessionId).apply {
                enabled = isEnabled
            }

            applyAllBands()

            bassBoost = BassBoost(0, sessionId).apply {
                enabled = isEnabled
                setStrength((bassPercent * 10).coerceIn(0, 1000).toShort())
            }

            applyTreble()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setEnabled(enabled: Boolean) {
        this.isEnabled = enabled
        prefs.edit().putBoolean("eq_enabled", enabled).apply()
        try {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setUIBandLevel(index: Int, normalized: Float) {
        if (index in uiBandLevels.indices) {
            uiBandLevels[index] = normalized.coerceIn(-1.0f, 1.0f)
            prefs.edit().putFloat("band_$index", uiBandLevels[index]).apply()
            applyBandToEqualizer(index, uiBandLevels[index])
        }
    }

    private fun applyBandToEqualizer(index: Int, normalized: Float) {
        equalizer?.let { eq ->
            try {
                val numBands = eq.numberOfBands.toInt()
                if (numBands <= 0) return
                val minLevel = eq.bandLevelRange[0]
                val maxLevel = eq.bandLevelRange[1]

                // Map 10 UI bands to hardware bands
                val targetHwBand = ((index.toFloat() / (uiBandLevels.size - 1)) * (numBands - 1)).toInt().toShort()

                val millibels = if (normalized >= 0) {
                    (normalized * maxLevel).toInt().toShort()
                } else {
                    ((-normalized) * minLevel).toInt().toShort()
                }

                eq.setBandLevel(targetHwBand, millibels)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun applyAllBands() {
        for (i in uiBandLevels.indices) {
            applyBandToEqualizer(i, uiBandLevels[i])
        }
    }

    fun applyPreset(presetName: String) {
        val levels = presetValues[presetName] ?: return
        for (i in levels.indices) {
            if (i < uiBandLevels.size) {
                uiBandLevels[i] = levels[i]
                prefs.edit().putFloat("band_$i", levels[i]).apply()
            }
        }
        applyAllBands()
    }

    fun reset() {
        applyPreset("Flat")
        setBass(0)
        setTreble(0)
    }

    fun setBass(percent: Int) {
        this.bassPercent = percent.coerceIn(0, 100)
        prefs.edit().putInt("eq_bass", this.bassPercent).apply()
        try {
            val strength = (bassPercent * 10).coerceIn(0, 1000).toShort()
            bassBoost?.setStrength(strength)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setTreble(percent: Int) {
        this.treblePercent = percent.coerceIn(0, 100)
        prefs.edit().putInt("eq_treble", this.treblePercent).apply()
        applyTreble()
    }

    private fun applyTreble() {
        equalizer?.let { eq ->
            try {
                val numBands = eq.numberOfBands
                if (numBands > 2) {
                    val maxLevel = eq.bandLevelRange[1]
                    val factor = treblePercent / 100f
                    val gain = (maxLevel * factor).toInt().toShort()

                    val highBand1 = (numBands - 1).toShort()
                    val highBand2 = (numBands - 2).toShort()

                    eq.setBandLevel(highBand1, gain)
                    eq.setBandLevel(highBand2, (gain * 0.7f).toInt().toShort())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun release() {
        try {
            equalizer?.release()
            bassBoost?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        equalizer = null
        bassBoost = null
    }
}
