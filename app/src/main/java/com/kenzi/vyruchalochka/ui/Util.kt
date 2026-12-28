package com.kenzi.vyruchalochka.ui

import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

fun numD(s: String): Double? = s.replace(',', '.').toDoubleOrNull()

fun Context.findActivity(): FragmentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is FragmentActivity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun rememberSensor(type: Int, delay: Int = SensorManager.SENSOR_DELAY_UI): State<FloatArray?> {
    val ctx = LocalContext.current
    val st = remember { mutableStateOf<FloatArray?>(null) }
    DisposableEffect(type) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(type)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { st.value = e.values.clone() }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, delay)
        onDispose { sm.unregisterListener(l) }
    }
    return st
}

@Composable
fun rememberGravity(): State<FloatArray?> {
    val ctx = LocalContext.current
    val type = remember {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if (sm.getDefaultSensor(Sensor.TYPE_GRAVITY) != null) Sensor.TYPE_GRAVITY else Sensor.TYPE_ACCELEROMETER
    }
    return rememberSensor(type, SensorManager.SENSOR_DELAY_GAME)
}

object Session {
    var tagId by mutableStateOf("")
    fun name(ctx: Context): String {
        if (tagId.isEmpty()) return ""
        return ctx.getSharedPreferences("tags", Context.MODE_PRIVATE).getString(tagId, null) ?: tagId
    }
    fun rename(ctx: Context, n: String) {
        if (tagId.isNotEmpty()) ctx.getSharedPreferences("tags", Context.MODE_PRIVATE).edit().putString(tagId, n).apply()
    }
}

data class Entry(val time: Long, val obj: String, val title: String, val value: String)

object Journal {
    val entries = mutableStateListOf<Entry>()
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val f = File(ctx.filesDir, "journal.json")
        if (!f.exists()) return
        try {
            val a = JSONArray(f.readText())
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                entries.add(Entry(o.getLong("t"), o.optString("o"), o.getString("title"), o.getString("v")))
            }
        } catch (e: Exception) {
        }
    }

    private fun save(ctx: Context) {
        val a = JSONArray()
        entries.forEach {
            a.put(JSONObject().put("t", it.time).put("o", it.obj).put("title", it.title).put("v", it.value))
        }
        File(ctx.filesDir, "journal.json").writeText(a.toString())
    }

    fun add(ctx: Context, title: String, value: String) {
        load(ctx)
        entries.add(0, Entry(System.currentTimeMillis(), Session.name(ctx), title, value))
        save(ctx)
        Toast.makeText(ctx, "Записано в журнал", Toast.LENGTH_SHORT).show()
    }

    fun remove(ctx: Context, e: Entry) { entries.remove(e); save(ctx) }
    fun clear(ctx: Context) { entries.clear(); save(ctx) }

    fun csv(): String {
        val df = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
        val sb = StringBuilder("Время;Объект;Измерение;Значение\n")
        entries.reversed().forEach {
            sb.append(df.format(java.util.Date(it.time))).append(';')
                .append(it.obj.replace(';', ',')).append(';')
                .append(it.title.replace(';', ',')).append(';')
                .append(it.value.replace(';', ',')).append('\n')
        }
        return sb.toString()
    }
}
