package com.nopalarip.gesturerush.ui.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.abs

/**
 * Detects Heads-Up style forehead tilt gestures in landscape orientation.
 *
 * On Android's sensor coordinate system, the +Z axis points straight out of the screen:
 * - Holding the phone vertical (screen perpendicular to the floor): z ≈ 0 m/s².
 * - Tilting the screen UP toward the ceiling: z > +[TILT_THRESHOLD_MS2] → [onTiltUp] (Correct).
 * - Tilting the screen DOWN toward the floor: z < -[TILT_THRESHOLD_MS2] → [onTiltDown] (Pass).
 *
 * Requires passing through neutral (|z| < [NEUTRAL_THRESHOLD_MS2]) before arming,
 * preventing accidental triggers when raising the phone to the forehead.
 */
class TiltGestureDetector(
    context: Context,
    private val onTiltUp: () -> Unit,
    private val onTiltDown: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var armed = false
    private var lastTriggerMs = 0L

    fun start() {
        armed = false
        lastTriggerMs = SystemClock.elapsedRealtime()
        sensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val z = event.values[2]
        val now = SystemClock.elapsedRealtime()

        if (!armed) {
            if (abs(z) < NEUTRAL_THRESHOLD_MS2 && now - lastTriggerMs >= COOLDOWN_MS) {
                armed = true
            }
            return
        }

        when {
            z >= TILT_THRESHOLD_MS2 -> {
                armed = false
                lastTriggerMs = now
                onTiltUp()
            }
            z <= -TILT_THRESHOLD_MS2 -> {
                armed = false
                lastTriggerMs = now
                onTiltDown()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val NEUTRAL_THRESHOLD_MS2 = 3.5f
        private const val TILT_THRESHOLD_MS2 = 6.5f
        private const val COOLDOWN_MS = 800L
    }
}
