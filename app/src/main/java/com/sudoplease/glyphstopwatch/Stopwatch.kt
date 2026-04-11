package com.sudoplease.glyphstopwatch

import android.content.Context
import android.os.SystemClock.elapsedRealtime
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
    private var remainingMs: Long = 0L
    private var lastUpdate: Long = 0L

    /** Called when `seconds` changes. */
    var onNewFrame: ((GlyphMatrixFrame) -> Unit)? = null

    fun init() {
        scope = CoroutineScope(Dispatchers.Default)
        seconds = -1
        onNewFrame?.invoke(generateFrame())
        seconds = -1
    }

    fun start() {
        if (loopJob?.isActive == true) {
            return
        }

        loopJob = scope?.launch {
            delay(remainingMs)
            remainingMs = 0L

            while (isActive) {
                val now = elapsedRealtime()

                onNewFrame?.invoke(generateFrame())

                lastUpdate = elapsedRealtime()
                delay((1000L - (lastUpdate - now)).coerceAtLeast(0))
            }
        }
    }

    fun pause() {
        loopJob?.cancel()
        loopJob = null
    }

    fun reset() {
        pause()
        seconds = -1
        onNewFrame?.invoke(generateFrame())
    }

    fun kill() {
        pause()
        scope?.cancel()
        scope = null
    }

    fun toggle() {
        if (loopJob?.isActive == true) {
            remainingMs = (1000L - (elapsedRealtime() - lastUpdate)).coerceAtLeast(0)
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