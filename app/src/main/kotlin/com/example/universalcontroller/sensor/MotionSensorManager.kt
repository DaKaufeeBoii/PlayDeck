package com.example.universalcontroller.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MotionData(
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f
)

class MotionSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _motionData = MutableStateFlow(MotionData())
    val motionData: StateFlow<MotionData> = _motionData.asStateFlow()

    var isEnabled: Boolean = false
        private set

    var sensitivity: Float = 1.0f

    fun start() {
        if (isEnabled || sensorManager == null) return
        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        accelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        isEnabled = true
    }

    fun stop() {
        if (!isEnabled || sensorManager == null) return
        sensorManager.unregisterListener(this)
        isEnabled = false
        _motionData.value = MotionData()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !isEnabled) return
        val current = _motionData.value

        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                _motionData.value = current.copy(
                    gyroX = event.values[0] * sensitivity,
                    gyroY = event.values[1] * sensitivity,
                    gyroZ = event.values[2] * sensitivity
                )
            }
            Sensor.TYPE_ACCELEROMETER -> {
                _motionData.value = current.copy(
                    accelX = event.values[0],
                    accelY = event.values[1],
                    accelZ = event.values[2]
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
