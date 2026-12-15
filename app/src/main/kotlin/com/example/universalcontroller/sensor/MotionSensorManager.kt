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

    private var rawGyroX = 0f
    private var rawGyroY = 0f
    private var rawGyroZ = 0f
    private var biasGyroX = 0f
    private var biasGyroY = 0f
    private var biasGyroZ = 0f

    fun zeroCalibration() {
        biasGyroX = rawGyroX
        biasGyroY = rawGyroY
        biasGyroZ = rawGyroZ
        _motionData.value = _motionData.value.copy(gyroX = 0f, gyroY = 0f, gyroZ = 0f)
    }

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
                rawGyroX = event.values[0]
                rawGyroY = event.values[1]
                rawGyroZ = event.values[2]
                _motionData.value = current.copy(
                    gyroX = (rawGyroX - biasGyroX) * sensitivity,
                    gyroY = (rawGyroY - biasGyroY) * sensitivity,
                    gyroZ = (rawGyroZ - biasGyroZ) * sensitivity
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
