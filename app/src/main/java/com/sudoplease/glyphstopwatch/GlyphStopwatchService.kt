package com.sudoplease.glyphstopwatch

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.util.Log
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphException
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy

class GlyphStopwatchService : Service() {
    companion object {
        private const val TAG = "GlyphStopwatch"
    }

    private var glyphMatrixManager: GlyphMatrixManager? = null
    private var stopwatch: Stopwatch? = null
    private var accelInput: AccelerometerInput? = null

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

    private val initCallback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val target = Glyph.DEVICE_25111p
            val registered = glyphMatrixManager?.register(target)
            val matrixLen = Common.getDeviceMatrixLength()

            Log.d(
                TAG,
                "Glyph service connected - target=$target registered=$registered matrixLen=$matrixLen"
            )

            onToyStart()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.d(TAG, "Glyph service disconnected")
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        glyphMatrixManager = GlyphMatrixManager.getInstance(applicationContext)?.also {
            it.init(initCallback)
        }

        Log.d(TAG, "Glyph service bound")
        return messenger.binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        try {
            glyphMatrixManager?.turnOff()
        } catch (_: GlyphException) {
        }
        glyphMatrixManager?.unInit()
        glyphMatrixManager = null

        Log.d(TAG, "Glyph service unbound")
        return false
    }

    private fun onPrepare() {
        Log.d(TAG, "Toy prepared")
    }

    private fun onToyStart() {
        stopwatch = Stopwatch(applicationContext)
        stopwatch?.onNewFrame = { glyphMatrixManager?.setMatrixFrame(it.render()) }
        stopwatch?.init()

        accelInput = AccelerometerInput(applicationContext)
        accelInput?.onFlick = { stopwatch?.toggle() }
        accelInput?.onShake = { stopwatch?.reset() }
        accelInput?.start()

        Log.d(TAG, "Toy started")
    }

    private fun onToyEnd() {
        try {
            glyphMatrixManager?.turnOff()
        } catch (_: GlyphException) {
        }

        accelInput?.stop()
        accelInput = null
        stopwatch?.kill()
        stopwatch = null

        Log.d(TAG, "Toy ended")
    }

    // Called every minute when AOD is active
    private fun onAod() {
        Log.d(TAG, "AOD event")
    }
}