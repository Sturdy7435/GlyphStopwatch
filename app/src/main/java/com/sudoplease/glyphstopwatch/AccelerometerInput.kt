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
    }
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    /** Called when a flick is detected. */
    var onFlick: (() -> Unit)? = null

    // Flick detection — track acceleration magnitude
    private var prevMagnitude: Float = 0f
    private var flickCooldownMs: Long = 0L
    private var lastEventTime: Long = 0L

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
        val magnitude = sqrt(x * x + y * y + z * z)
        val now = event.timestamp / 1_000_000L

        if (lastEventTime > 0 && flickCooldownMs <= 0) {
            val delta = magnitude - prevMagnitude
            if (delta > FLICK_THRESHOLD) {
                Log.d(TAG, "Flick detected: delta=$delta mag=$magnitude")
                onFlick?.invoke()
                flickCooldownMs = 500
            }
        }

        if (lastEventTime > 0) {
            val deltaMs = now - lastEventTime
            if (flickCooldownMs > 0) flickCooldownMs -= deltaMs
        }

        prevMagnitude = magnitude
        lastEventTime = now
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}