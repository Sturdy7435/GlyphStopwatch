package com.sudoplease.glyphstopwatch

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.util.Log
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphException
import com.nothing.ketchum.GlyphMatrixFrame
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphMatrixObject
import com.nothing.ketchum.GlyphToy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class GlyphStopwatchService : Service() {
    private var glyphMatrixManager: GlyphMatrixManager? = null
    private var seconds: Int = 0
    private var scope: CoroutineScope? = null
    private var loopJob: Job? = null

    // Calls the corresponding function on glyph toy events
    private val serviceHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                GlyphToy.MSG_GLYPH_TOY -> {
                    val data = msg.data ?: return
                    val event = data.getString(GlyphToy.MSG_GLYPH_TOY_DATA) ?: return
                    Log.d(TAG, "Toy event: $event")
                    when (event) {
                        GlyphToy.STATUS_PREPARE -> onPrepare()
                        GlyphToy.STATUS_START -> onToyStart()
                        GlyphToy.STATUS_END -> onToyEnd()
                        GlyphToy.EVENT_AOD -> onAod()
                    }
                }

                else -> super.handleMessage(msg)
            }
        }
    }
    private val messenger = Messenger(serviceHandler)

    // Logs glyph matrix data on initialization/uninitialization
    private val initCallback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val target = Glyph.DEVICE_25111p
            val registered = glyphMatrixManager?.register(target)
            val matrixLen = Common.getDeviceMatrixLength()

            Log.d(
                TAG,
                "Glyph service connected — target=$target registered=$registered matrixLen=$matrixLen"
            )

            startStopwatch()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.d(TAG, "Glyph service disconnected")
        }
    }

    // Initialize glyphMatrixManager
    override fun onBind(intent: Intent?): IBinder? {
        Log.d(TAG, "onBind")
        glyphMatrixManager = GlyphMatrixManager.getInstance(applicationContext)?.also {
            it.init(initCallback)
        }
        return messenger.binder
    }

    // Uninitialize glyphMatrixManager
    override fun onUnbind(intent: Intent?): Boolean {
        Log.d(TAG, "onUnbind")
        killStopwatch()
        try {
            glyphMatrixManager?.turnOff()
        } catch (_: GlyphException) {
        }
        glyphMatrixManager?.unInit()
        glyphMatrixManager = null
        return false
    }

    private fun startStopwatch() {
        // Will be incremented to 0 before rendering
        seconds = -1
        scope = CoroutineScope(Dispatchers.Default)
        loopJob = scope?.launch {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()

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

                glyphMatrixManager?.setMatrixFrame(frameBuilder.build(applicationContext).render())

                val loopDuration = SystemClock.elapsedRealtime() - now
                delay((1000 - loopDuration).coerceAtLeast(0))
            }
        }
        Log.d(TAG, "Stopwatch started")
    }

    private fun killStopwatch() {
        loopJob?.cancel()
        scope?.cancel()
        scope = null
        Log.d(TAG, "Stopwatch killed")
    }

    private fun onPrepare() {
        Log.d(TAG, "Toy prepare")
    }

    private fun onToyStart() {
        Log.d(TAG, "Toy start")
        startStopwatch()
    }

    private fun onToyEnd() {
        Log.d(TAG, "Toy end")
        killStopwatch()
        try {
            glyphMatrixManager?.turnOff()
        } catch (_: GlyphException) {
        }
    }

    // Called every minute when AOD is active
    private fun onAod() {
        Log.d(TAG, "AOD event")
    }

    companion object {
        private const val TAG = "GlyphStopwatch"
    }
}