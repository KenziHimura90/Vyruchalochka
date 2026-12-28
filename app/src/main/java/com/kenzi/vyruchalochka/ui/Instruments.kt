package com.kenzi.vyruchalochka.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.asin
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.math.tan
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable
fun LuxScreen() {
    val ctx = LocalContext.current
    val v = rememberSensor(Sensor.TYPE_LIGHT)
    val lux = v.value?.get(0)
    var mx by remember { mutableFloatStateOf(0f) }
    var mn by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    LaunchedEffect(lux) {
        if (lux != null) {
            if (lux > mx) mx = lux
            if (lux < mn) mn = lux
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Люксметр", style = MaterialTheme.typography.titleLarge)
        if (lux == null) Text("Датчик освещённости не отвечает.")
        else {
            Text("%.0f лк".format(lux), style = MaterialTheme.typography.headlineSmall)
            Text("Мин: %.0f   Макс: %.0f".format(if (mn == Float.MAX_VALUE) 0f else mn, mx))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mx = 0f; mn = Float.MAX_VALUE }) { Text("Сброс") }
            Button(onClick = { lux?.let { Journal.add(ctx, "Освещённость", "%.0f лк".format(it)) } }) { Text("В журнал") }
        }
        Text("Датчик находится у фронтальной камеры: направьте её на измеряемую поверхность. Значения ориентировочные.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SoundScreen() {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var level by remember { mutableFloatStateOf(0f) }
    var peak by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val rate = 44100
            val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = try {
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 4096))
            } catch (e: Exception) { null }
            if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) {
                rec?.release()
                return@withContext
            }
            val buf = ShortArray(4096)
            rec.startRecording()
            try {
                while (isActive) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n > 0) {
                        var s = 0.0
                        for (i in 0 until n) { val x = buf[i].toDouble(); s += x * x }
                        val rms = sqrt(s / n)
                        val db = (20 * log10(maxOf(rms, 1.0) / 32768.0) + 90).toFloat().coerceIn(0f, 120f)
                        level = db
                        if (db > peak) peak = db
                    }
                }
            } finally {
                rec.stop()
                rec.release()
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Шумомер", style = MaterialTheme.typography.titleLarge)
        if (!granted) {
            Text("Нужен доступ к микрофону. Звук не записывается, считается только уровень.")
            Button(onClick = { launcher.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Разрешить") }
        } else {
            Text("%.0f дБ".format(level), style = MaterialTheme.typography.headlineSmall)
            Text("Максимум: %.0f дБ".format(peak))
            Box(Modifier.fillMaxWidth(fraction = (level / 120f).coerceIn(0.02f, 1f)).height(16.dp)
                .background(MaterialTheme.colorScheme.primary))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { peak = 0f }) { Text("Сброс") }
                Button(onClick = { Journal.add(ctx, "Шум", "%.0f дБ (усл.)".format(level)) }) { Text("В журнал") }
            }
        }
        Text("Шкала условная, микрофон телефона не калиброван. Подходит для сравнения, не для официальных замеров.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun CompassScreen() {
    val pal = LocalPal.current
    val v = rememberSensor(Sensor.TYPE_ROTATION_VECTOR)
    val az = v.value?.let { vals ->
        val r = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(r, vals)
        val o = FloatArray(3)
        SensorManager.getOrientation(r, o)
        ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat()
    }
    val names = listOf("С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ")
    Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Компас", style = MaterialTheme.typography.titleLarge)
        if (az == null) Text("Датчик ориентации недоступен.")
        else Text("%.0f° %s".format(az, names[((az + 22.5f) / 45f).toInt() % 8]), style = MaterialTheme.typography.headlineSmall)
        Canvas(Modifier.fillMaxWidth().height(260.dp)) {
            val c = center
            val rad = size.minDimension / 2.2f
            drawCircle(pal.line, rad, c, style = Stroke(4f))
            rotate(-(az ?: 0f), c) {
                drawLine(Color(0xFFFF1744), c, Offset(c.x, c.y - rad), 10f)
                drawLine(pal.ink, c, Offset(c.x, c.y + rad), 10f)
                drawCircle(pal.primary, 12f, Offset(c.x, c.y - rad))
            }
            drawCircle(pal.ink, 8f, c)
        }
        Text("Красная стрелка показывает на магнитный север. Держите телефон горизонтально, вдали от металла и магнитов.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun MetalScreen() {
    val v = rememberSensor(Sensor.TYPE_MAGNETIC_FIELD)
    val mag = v.value?.let { sqrt(it[0] * it[0] + it[1] * it[1] + it[2] * it[2]) }
    var base by remember { mutableFloatStateOf(0f) }
    val delta = if (mag != null) kotlin.math.abs(mag - base) else 0f
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Поиск металла", style = MaterialTheme.typography.titleLarge)
        if (mag == null) Text("Магнитометр недоступен.")
        else {
            Text("Поле: %.0f мкТл".format(mag), style = MaterialTheme.typography.titleMedium)
            Text("Отклонение: %.1f мкТл".format(delta), style = MaterialTheme.typography.headlineSmall)
            Box(Modifier.fillMaxWidth(fraction = (delta / 80f).coerceIn(0.02f, 1f)).height(16.dp)
                .background(if (delta > 15f) Color(0xFFFF1744) else MaterialTheme.colorScheme.primary))
        }
        Button(onClick = { base = mag ?: 0f }) { Text("Обнулить на чистом месте") }
        Text("Водите задней стороной вдоль стены. Рост отклонения означает стальной предмет рядом (арматура, труба, профиль). Провода под напряжением не определяются. Точность низкая.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun VibroScreen() {
    val ctx = LocalContext.current
    var rms by remember { mutableFloatStateOf(0f) }
    var peak by remember { mutableFloatStateOf(0f) }
    var ok by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (sensor == null) ok = false
        var sum = 0.0
        var cnt = 0
        var t0 = System.nanoTime()
        var pk = 0f
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val a = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
                sum += (a * a).toDouble()
                cnt++
                if (a > pk) pk = a
                val t = System.nanoTime()
                if (t - t0 > 500_000_000L && cnt > 0) {
                    rms = sqrt(sum / cnt).toFloat()
                    peak = pk
                    sum = 0.0; cnt = 0; pk = 0f; t0 = t
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(l) }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Вибромер", style = MaterialTheme.typography.titleLarge)
        if (!ok) Text("Датчик линейного ускорения недоступен.")
        else {
            Text("СКЗ: %.2f м/с²".format(rms), style = MaterialTheme.typography.headlineSmall)
            Text("Пик: %.2f м/с²".format(peak))
        }
        Button(onClick = { Journal.add(ctx, "Вибрация", "СКЗ %.2f, пик %.2f м/с²".format(rms, peak)) }) { Text("В журнал") }
        Text("Положите телефон на вибрирующую поверхность (станок, перфоратор на столе). Оценка грубая.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun HeightScreen() {
    val ctx = LocalContext.current
    val g = rememberGravity()
    val elev = g.value?.let { v ->
        val gg = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(0.1f)
        Math.toDegrees(asin((v[1] / gg).coerceIn(-1f, 1f).toDouble()))
    }
    var a1 by remember { mutableStateOf<Double?>(null) }
    var a2 by remember { mutableStateOf<Double?>(null) }
    var hs by remember { mutableStateOf("1.5") }
    var ds by remember { mutableStateOf("") }
    val h = numD(hs)
    val known = numD(ds)
    val dist: Double? = when {
        known != null && known > 0 -> known
        h != null && a1 != null && a1!! < -0.5 -> h / tan(Math.toRadians(-a1!!))
        else -> null
    }
    val height: Double? = if (h != null && dist != null && a2 != null) h + dist * tan(Math.toRadians(a2!!)) else null

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Высота и расстояние", style = MaterialTheme.typography.titleLarge)
        Text("Угол верхней грани телефона: " + (elev?.let { "%.1f°".format(it) } ?: "—"), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(hs, { hs = it }, label = { Text("Высота телефона над полом, м") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ds, { ds = it }, label = { Text("Расстояние до объекта, м (если известно)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { a1 = elev }) { Text("Основание") }
            Button(onClick = { a2 = elev }) { Text("Верх") }
        }
        Text("Основание: " + (a1?.let { "%.1f°".format(it) } ?: "—") + "   Верх: " + (a2?.let { "%.1f°".format(it) } ?: "—"))
        if (dist != null) Text("Расстояние: %.2f м".format(dist), style = MaterialTheme.typography.titleMedium)
        if (height != null) {
            Text("Высота объекта: %.2f м".format(height), style = MaterialTheme.typography.titleMedium)
            Button(onClick = { Journal.add(ctx, "Высота объекта", "%.2f м (расст. %.2f м)".format(height, dist ?: 0.0)) }) { Text("В журнал") }
        }
        Text("Держите телефон у глаз, цельтесь верхним торцом: сначала на основание объекта, нажмите «Основание», затем на верхнюю точку и нажмите «Верх». Если расстояние известно, введите его. Точность зависит от наклона и роста.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun TorchScreen() {
    val ctx = LocalContext.current
    val cm = remember { ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val id = remember {
        try {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        } catch (e: Exception) { null }
    }
    var on by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { try { id?.let { cm.setTorchMode(it, false) } } catch (e: Exception) { } }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Фонарь", style = MaterialTheme.typography.titleLarge)
        if (id == null) Text("Вспышка не найдена.")
        else Button(onClick = {
            try { cm.setTorchMode(id, !on); on = !on } catch (e: Exception) { }
        }, Modifier.fillMaxWidth()) { Text(if (on) "ВЫКЛЮЧИТЬ" else "ВКЛЮЧИТЬ") }
        Text("При выходе из раздела фонарь выключается.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SensorsScreen() {
    val ctx = LocalContext.current
    val sm = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val all = remember { sm.getSensorList(Sensor.TYPE_ALL) }
    val checks = listOf(
        "Акселерометр" to Sensor.TYPE_ACCELEROMETER, "Гироскоп" to Sensor.TYPE_GYROSCOPE,
        "Магнитометр" to Sensor.TYPE_MAGNETIC_FIELD, "Освещённость" to Sensor.TYPE_LIGHT,
        "Барометр" to Sensor.TYPE_PRESSURE, "Гравитация" to Sensor.TYPE_GRAVITY,
        "Лин. ускорение" to Sensor.TYPE_LINEAR_ACCELERATION, "Вектор поворота" to Sensor.TYPE_ROTATION_VECTOR
    )
    val hasBaro = sm.getDefaultSensor(Sensor.TYPE_PRESSURE) != null
    val p = rememberSensor(Sensor.TYPE_PRESSURE)
    var p0 by remember { mutableFloatStateOf(0f) }
    val pr = p.value?.get(0)

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Датчики телефона", style = MaterialTheme.typography.titleLarge)
        checks.forEach { (n, t) ->
            Text((if (sm.getDefaultSensor(t) != null) "✔ " else "✘ ") + n, style = MaterialTheme.typography.bodyMedium)
        }
        if (hasBaro && pr != null) {
            Text("Барометр: %.1f гПа".format(pr), style = MaterialTheme.typography.titleMedium)
            if (p0 > 0f) {
                val alt = SensorManager.getAltitude(p0, pr)
                Text("Перепад высоты: %.1f м (≈ %.1f этажа по 3 м)".format(alt, alt / 3f))
            }
            Button(onClick = { p0 = pr }) { Text("Ноль здесь") }
        } else {
            Text("Барометра нет: перепад высот недоступен.", style = MaterialTheme.typography.bodySmall)
        }
        Text("Полный список (${all.size}):", style = MaterialTheme.typography.titleMedium)
        all.forEach { Text("• " + it.name, style = MaterialTheme.typography.bodySmall) }
    }
}
