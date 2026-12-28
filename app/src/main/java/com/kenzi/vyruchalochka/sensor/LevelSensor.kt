package com.kenzi.vyruchalochka.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class LevelSensor(context: Context) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    var onGravity: (x: Float, y: Float, z: Float) -> Unit = { _, _, _ -> }
    private var fx = 0f
    private var fy = 0f
    private var fz = 9.8f
    private val alpha = 0.15f

    fun start() { sensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } }
    fun stop() = sm.unregisterListener(this)

    override fun onSensorChanged(e: SensorEvent) {
        fx += alpha * (e.values[0] - fx)
        fy += alpha * (e.values[1] - fy)
        fz += alpha * (e.values[2] - fz)
        onGravity(fx, fy, fz)
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
