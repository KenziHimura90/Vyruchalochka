package com.kenzi.vyruchalochka.ui

import android.content.Context
import android.content.res.Configuration
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kenzi.vyruchalochka.sensor.LevelSensor
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.math.tan

// Углы считаются относительно Земли: за эталон берётся вектор силы тяжести.
// Режим 0: телефон лежит (плоскость к горизонту)
// Режим 1: телефон стоит вертикально (отвес)
// Режим 2: телефон стоит на длинном ребре (горизонталь вдоль длинной стороны)
fun detectMode(x: Float, y: Float, z: Float, prev: Int): Int {
    val v = floatArrayOf(abs(z), abs(y), abs(x))
    var best = 0
    for (i in 1..2) if (v[i] > v[best]) best = i
    return if (v[prev] * 1.15f >= v[best]) prev else best
}

fun earthAngles(mode: Int, x: Float, y: Float, z: Float): Pair<Float, Float> {
    val g = sqrt((x * x + y * y + z * z).toDouble()).coerceAtLeast(0.1)
    fun inc(v: Float) = Math.toDegrees(asin((v / g).coerceIn(-1.0, 1.0))).toFloat()
    return when (mode) {
        0 -> inc(x) to inc(y)
        1 -> Math.toDegrees(atan2(x.toDouble(), abs(y).toDouble())).toFloat() to inc(z)
        else -> inc(y) to 0f
    }
}

private fun dir(a: Float, pos: String, neg: String): String =
    if (abs(a) < 0.05f) "ровно" else "%s на %.1f°".format(if (a > 0) pos else neg, abs(a))

private fun cl(v: Float, lo: Float, hi: Float): Float = if (lo >= hi) (lo + hi) / 2f else v.coerceIn(lo, hi)

@Composable
private fun FlatMetrics(a: Float, b: Float) {
    Text("Правый край: " + dir(a, "выше", "ниже"), style = MaterialTheme.typography.titleMedium)
    Text("Верхний край: " + dir(b, "выше", "ниже"), style = MaterialTheme.typography.titleMedium)
    Text("Общий наклон: %.1f°".format(hypot(a.toDouble(), b.toDouble())), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun PlumbMetrics(a: Float, b: Float) {
    Text("Вбок: " + dir(a, "вправо", "влево"), style = MaterialTheme.typography.titleMedium)
    Text("Вперёд/назад: " + dir(b, "назад", "вперёд"), style = MaterialTheme.typography.titleMedium)
    val mm = hypot(tan(Math.toRadians(a.toDouble())), tan(Math.toRadians(b.toDouble()))) * 1000
    Text("Отклонение от отвеса: %.1f мм/м".format(mm), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun EdgeMetrics(a: Float) {
    Text("Верх телефона: " + dir(a, "выше", "ниже"), style = MaterialTheme.typography.titleMedium)
    Text("Уклон: %.1f мм/м".format(tan(Math.toRadians(a.toDouble())) * 1000), style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun LevelScreen() {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val prefs = remember { ctx.getSharedPreferences("level", Context.MODE_PRIVATE) }
    var manual by rememberSaveable { mutableStateOf(-1) }
    var frozen by remember { mutableStateOf(false) }
    var g by remember { mutableStateOf(Triple(0f, 0f, 9.8f)) }
    var tick by remember { mutableIntStateOf(0) }
    val frozenNow by rememberUpdatedState(frozen)
    val last = remember { intArrayOf(0) }

    DisposableEffect(Unit) {
        val s = LevelSensor(ctx)
        s.onGravity = { x, y, z -> if (!frozenNow) g = Triple(x, y, z) }
        s.start()
        onDispose { s.stop() }
    }

    val mode = if (manual >= 0) manual else detectMode(g.first, g.second, g.third, last[0])
    last[0] = mode
    val (rawA, rawB) = earthAngles(mode, g.first, g.second, g.third)
    val offA = remember(mode, tick) { prefs.getFloat("e_offA$mode", 0f) }
    val offB = remember(mode, tick) { prefs.getFloat("e_offB$mode", 0f) }
    val a = rawA - offA
    val b = rawB - offB
    val ok = abs(a) < 0.3f && (mode == 2 || abs(b) < 0.3f)
    LaunchedEffect(ok) { if (ok) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }

    val names = listOf("Лежит", "Стоит", "Ребро")
    val title = listOf(
        "Телефон лежит: плоскость к горизонту",
        "Телефон стоит: отвес. Ровно, когда пузырёк в центре колбы",
        "Телефон на ребре: линия к горизонту"
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!landscape) Text("Уровень v0.8.1", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (manual == -1) Button(onClick = { manual = -1 }, Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text("Авто", maxLines = 1) }
            else OutlinedButton(onClick = { manual = -1 }, Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text("Авто", maxLines = 1) }
            names.forEachIndexed { i, n ->
                if (manual == i) Button(onClick = { manual = i }, Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text(n, maxLines = 1) }
                else OutlinedButton(onClick = { manual = i }, Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text(n, maxLines = 1) }
            }
        }
        Text(title[mode] + if (manual == -1) " (авто)" else "", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))

        when (mode) {
            0 -> FlatMetrics(a, b)
            1 -> PlumbMetrics(a, b)
            else -> EdgeMetrics(a)
        }

        Box(Modifier.weight(1f).fillMaxWidth().heightIn(min = 100.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w < 80f || h < 80f) return@Canvas
                val c = center
                val col = if (ok) Color(0xFF2E7D32) else Color(0xFFEF6C00)
                when (mode) {
                    0 -> {
                        val rad = minOf(w, h) / 2.2f
                        drawCircle(pal.line, rad, c, style = Stroke(4f))
                        drawCircle(pal.line.copy(alpha = 0.5f), rad / 6f, c, style = Stroke(2f))
                        drawLine(pal.line.copy(alpha = 0.5f), Offset(c.x - rad, c.y), Offset(c.x + rad, c.y), 2f)
                        drawLine(pal.line.copy(alpha = 0.5f), Offset(c.x, c.y - rad), Offset(c.x, c.y + rad), 2f)
                        val k = rad / 20f
                        val bx = cl(c.x + a * k, c.x - rad, c.x + rad)
                        val by = cl(c.y - b * k, c.y - rad, c.y + rad)
                        drawCircle(col, 30f, Offset(bx, by))
                    }
                    1 -> {
                        val tw = minOf(w * 0.3f, 220f)
                        val th = h * 0.92f
                        val r = minOf(tw / 2f - 6f, 34f).coerceAtLeast(6f)
                        val left = c.x - tw / 2f
                        val top = c.y - th / 2f
                        drawRoundRect(pal.line, Offset(left, top), Size(tw, th), CornerRadius(tw / 2f, tw / 2f), style = Stroke(4f))
                        drawLine(pal.line.copy(alpha = 0.5f), Offset(c.x, top + 10f), Offset(c.x, top + th - 10f), 2f)
                        drawLine(pal.line, Offset(left - 16f, c.y - 44f), Offset(left + tw + 16f, c.y - 44f), 3f)
                        drawLine(pal.line, Offset(left - 16f, c.y + 44f), Offset(left + tw + 16f, c.y + 44f), 3f)
                        val rx = tw / 2f - r
                        val ry = th / 2f - r
                        val bx = cl(c.x + a * (rx / 10f), c.x - rx, c.x + rx)
                        val by = cl(c.y - b * (ry / 10f), c.y - ry, c.y + ry)
                        drawCircle(col, r, Offset(bx, by))
                    }
                    else -> {
                        val half = w / 2.2f
                        drawRoundRect(pal.line, Offset(c.x - half, c.y - 40f), Size(half * 2, 80f), CornerRadius(40f, 40f), style = Stroke(4f))
                        drawLine(pal.line, Offset(c.x, c.y - 55f), Offset(c.x, c.y + 55f), 3f)
                        val bx = cl(c.x + a * (half / 10f), c.x - half + 32f, c.x + half - 32f)
                        drawCircle(col, 30f, Offset(bx, c.y))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                prefs.edit().putFloat("e_offA$mode", rawA).putFloat("e_offB$mode", rawB).apply(); tick++
            }) { Text("Калибр.") }
            OutlinedButton(onClick = {
                prefs.edit().remove("e_offA$mode").remove("e_offB$mode").apply(); tick++
            }) { Text("Сброс") }
            OutlinedButton(onClick = { frozen = !frozen }) { Text(if (frozen) "Пуск" else "Стоп") }
            OutlinedButton(onClick = { Journal.add(ctx, "Уровень", "%.1f° / %.1f°".format(a, b)) }) { Text("Журнал") }
        }
        if (!landscape) {
            Text("Эталон: сила тяжести Земли. Для точности откалибруйте на заведомо ровной поверхности, затем разверните телефон на 180° и сравните показания.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
