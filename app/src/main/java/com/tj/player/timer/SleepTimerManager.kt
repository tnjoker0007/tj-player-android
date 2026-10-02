package com.tj.player.timer

import android.os.CountDownTimer

object SleepTimerManager {

    private var countDownTimer: CountDownTimer? = null
    var isTimerActive: Boolean = false
        private set

    var remainingMillis: Long = 0
        private set

    var finishCurrentSongFirst: Boolean = false

    var onTickListener: ((remainingMillis: Long) -> Unit)? = null
    var onTimerFinishedListener: (() -> Unit)? = null

    fun startTimer(minutes: Int, finishSong: Boolean, onFinish: () -> Unit) {
        cancelTimer()
        finishCurrentSongFirst = finishSong
        val totalMillis = minutes * 60 * 1000L
        remainingMillis = totalMillis
        isTimerActive = true
        onTimerFinishedListener = onFinish

        countDownTimer = object : CountDownTimer(totalMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                remainingMillis = millisUntilFinished
                onTickListener?.invoke(millisUntilFinished)
            }

            override fun onFinish() {
                isTimerActive = false
                remainingMillis = 0
                onTimerFinishedListener?.invoke()
            }
        }.start()
    }

    fun cancelTimer() {
        countDownTimer?.cancel()
        countDownTimer = null
        isTimerActive = false
        remainingMillis = 0
        onTickListener?.invoke(0)
    }

    fun getRemainingFormatted(): String {
        if (!isTimerActive) return ""
        val totalSec = remainingMillis / 1000
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format("%02d:%02d", m, s)
    }
}
