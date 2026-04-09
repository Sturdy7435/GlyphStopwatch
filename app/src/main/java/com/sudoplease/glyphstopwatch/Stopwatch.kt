package com.sudoplease.glyphstopwatch

import android.content.Context
import android.os.SystemClock
import com.nothing.ketchum.GlyphMatrixFrame
import com.nothing.ketchum.GlyphMatrixObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class Stopwatch(private val context: Context) {
    private var scope: CoroutineScope? = null
    private var loopJob: Job? = null
    private var seconds: Int = 0

    /** Called when `seconds` changes. */
    var onNewFrame: ((GlyphMatrixFrame) -> Unit)? = null

    fun init() {
        seconds = -1
        scope = CoroutineScope(Dispatchers.Default)
        start()
    }

    private fun start() {
        loopJob = scope?.launch {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                onNewFrame?.invoke(generateFrame())
                val loopDuration = SystemClock.elapsedRealtime() - now
                delay((1000 - loopDuration).coerceAtLeast(0))
            }
        }
    }

    fun pause() {
        loopJob?.cancel()
        loopJob = null
    }

    fun kill() {
        pause()
        scope?.cancel()
        scope = null
    }

    fun toggle() {
        if (loopJob?.isActive == true) {
            pause()
        } else {
            start()
        }
    }

    private fun generateFrame(): GlyphMatrixFrame {
        seconds++
        if (seconds > 199) {
            seconds = 0
        }

        val showOne: Boolean = seconds >= 100
        val xPosition: Int = if (showOne) 4 else 2

        val frameBuilder: GlyphMatrixFrame.Builder = GlyphMatrixFrame.Builder()
            .addTop(
                GlyphMatrixObject.Builder()
                    .setText(String.format(Locale.UK, "%02d", seconds % 100))
                    .setPosition(xPosition, 3)
                    .build()
            )
        if (showOne) {
            frameBuilder.addMid(
                GlyphMatrixObject.Builder()
                    .setText("1")
                    .setPosition(0, 3)
                    .build()
            )
        }

        return frameBuilder.build(context)
    }
}