package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

class FoldSensorController(
    context: Context,
    private val config: FoldSensorConfig = FoldSensorConfig(),
    private val onProgressChanged: (Float, Boolean) -> Unit
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)

    private var filteredTilt = 0f
    private var listening = false
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    fun start() {
        if (listening) return
        listening = true
        val activeSensor = rotationSensor ?: gravitySensor ?: return
        sensorManager.registerListener(this, activeSensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        if (!listening) return
        sensorManager.unregisterListener(this)
        listening = false
        filteredTilt = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        val tiltDegrees = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            }

            Sensor.TYPE_GRAVITY -> {
                Math.toDegrees(
                    kotlin.math.atan2(event.values[0].toDouble(), event.values[2].toDouble())
                ).toFloat()
            }

            else -> return
        }

        filteredTilt += (tiltDegrees - filteredTilt) * config.lowPassAlpha
        val magnitude = abs(filteredTilt)
        val progress = when {
            magnitude <= config.previewTiltDegrees -> {
                (magnitude / config.previewTiltDegrees) * 0.24f
            }

            magnitude >= config.completeTiltDegrees -> 1f
            else -> {
                val normalized = (magnitude - config.previewTiltDegrees) /
                    (config.completeTiltDegrees - config.previewTiltDegrees)
                0.24f + normalized * 0.76f
            }
        }.coerceIn(0f, 1f)

        val returnedToNeutral = magnitude <= config.neutralToleranceDegrees
        onProgressChanged(progress, returnedToNeutral)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
