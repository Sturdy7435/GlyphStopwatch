package com.sudoplease.glyphstopwatch

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.sqrt

class AccelerometerInput(context: Context) : SensorEventListener {
    companion object {
        private const val TAG: String = "AccelerometerInput"

        private const val FLICK_THRESHOLD: Float = 8f
        private const val FLICK_COOLDOWN_MS: Long = 300L

        private const val SHAKE_FLICK_COUNT: Int = 3
        private const val SHAKE_WINDOW_MS: Long = 1000L
        private const val SHAKE_COOLDOWN_MS: Long = 1000L
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    /** Called when a flick is detected. */
    var onFlick: (() -> Unit)? = null

    /** Called when a shake is detected. */
    var onShake: (() -> Unit)? = null

    private var lastEventTime: Long = 0L

    // Flick detection: track acceleration magnitude
    private var prevMagnitude: Float = 0f
    private var flickCooldownMs: Long = 0L

    // Shake detection: track recent flicks
    private val recentFlicks: ArrayDeque<Long> = ArrayDeque()
    private var shakeCooldownMs: Long = 0L

    fun start() {
        prevMagnitude = 9.8f
        flickCooldownMs = 0L
        lastEventTime = 0L
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Flick detection: look for a sharp spike in total acceleration magnitude.
        // At rest, magnitude is around 9.8. A flick produces a spike well above that.
        val magnitude: Float = sqrt(x * x + y * y + z * z)
        val now: Long = event.timestamp / 1_000_000L

        if (lastEventTime > 0L) {
            if (flickCooldownMs <= 0L) {
                val delta: Float = magnitude - prevMagnitude
                if (delta > FLICK_THRESHOLD) {
                    Log.d(TAG, "Flick detected: delta=$delta mag=$magnitude")
                    recentFlicks.addLast(now)
                    onFlick?.invoke()
                    flickCooldownMs = FLICK_COOLDOWN_MS
                }
            }

            if (shakeCooldownMs <= 0L) {
                recentFlicks.removeIf { now - it > SHAKE_WINDOW_MS }

                val count: Int = recentFlicks.size
                if (count >= SHAKE_FLICK_COUNT) {
                    Log.d(TAG, "Shake detected: count=$count")
                    onShake?.invoke()
                    recentFlicks.clear()
                    shakeCooldownMs = SHAKE_COOLDOWN_MS
                }
            }

            val deltaMs = now - lastEventTime
            if (flickCooldownMs > 0L) flickCooldownMs -= deltaMs
            if (shakeCooldownMs > 0L) shakeCooldownMs -= deltaMs
        }

        prevMagnitude = magnitude
        lastEventTime = now
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}