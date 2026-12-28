package com.kenzi.vyruchalochka.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
fun AnglePickerScreen() {
    val pal = LocalPal.current
    val dm = LocalContext.current.resources.displayMetrics
    var calib by remember { mutableFloatStateOf(1f) }
    val pxPerMm = dm.xdpi / 25.4f * calib

    var v by remember { mutableStateOf(Offset(400f, 900f)) }
    var a by remember { mutableStateOf(Offset(850f, 900f)) }
    var b by remember { mutableStateOf(Offset(400f, 450f)) }
    var radiusMm by remember { mutableFloatStateOf(5f) }
    var active by remember { mutableIntStateOf(-1) }

    val ua = (a - v).let { it / it.getDistance() }
    val ub = (b - v).let { it / it.getDistance() }
    val cos = (ua.x * ub.x + ua.y * ub.y).coerceIn(-1f, 1f)
    val theta = acos(cos)
    val deg = Math.toDegrees(theta.toDouble())

    Column(Modifier.fillMaxSize()) {
        Text("Угол: %.1f°   Дополнение: %.1f°".format(deg, 180 - deg),
            Modifier.padding(12.dp), style = MaterialTheme.typography.titleLarge)

        Canvas(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { p ->
                    val pts = listOf(v, a, b)
                    val i = pts.indices.minByOrNull { (pts[it] - p).getDistance() }!!
                    active = if ((pts[i] - p).getDistance() < 90f) i else -1
                },
                onDragEnd = { active = -1 }
            ) { change, d ->
                change.consume()
                when (active) {
                    0 -> { v += d; a += d; b += d }
                    1 -> a += d
                    2 -> b += d
                }
            }
        }) {
            drawLine(Color.Red, v, a, 3f)
            drawLine(pal.secondary, v, b, 3f)
            val r = radiusMm * pxPerMm
            if (theta in 0.05f..3.09f) {
                val half = theta / 2
                val d = r / tan(half)
                val t1 = v + ua * d
                val t2 = v + ub * d
                val bis = (ua + ub).let { it / it.getDistance() }
                val c = v + bis * (r / sin(half))
                val s1 = Math.toDegrees(atan2((t1.y - c.y), (t1.x - c.x)).toDouble()).toFloat()
                val cross = (t1 - c).let { p -> (t2 - c).let { q -> p.x * q.y - p.y * q.x } }
                val sweep = (180f - deg.toFloat()) * if (cross > 0) 1 else -1
                drawArc(Color(0xFF2E7D32), s1, sweep, false,
                    topLeft = c - Offset(r, r), size = Size(2 * r, 2 * r), style = Stroke(5f))
                drawCircle(Color(0xFF2E7D32), 6f, t1)
                drawCircle(Color(0xFF2E7D32), 6f, t2)
            }
            listOf(v, a, b).forEach { drawCircle(pal.ink, 22f, it, style = Stroke(3f)) }
        }

        Column(Modifier.padding(12.dp)) {
            Text("Радиус скругления: %.1f мм".format(radiusMm))
            Slider(radiusMm, { radiusMm = it }, valueRange = 0.5f..50f)
            Text("Калибровка масштаба: %.3f".format(calib))
            Slider(calib, { calib = it }, valueRange = 0.8f..1.2f)
        }
    }
}
