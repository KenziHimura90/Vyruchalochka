package com.kenzi.vyruchalochka.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import kotlin.math.hypot
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable
fun RulerScreen() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val prefs = remember { ctx.getSharedPreferences("ruler", Context.MODE_PRIVATE) }
    val dm = ctx.resources.displayMetrics
    var k by remember { mutableStateOf(prefs.getFloat("k", 1f)) }
    var inch by rememberSaveable { mutableStateOf(false) }
    var cal by remember { mutableStateOf(false) }
    var p0 by remember { mutableStateOf<Offset?>(null) }
    var p1 by remember { mutableStateOf<Offset?>(null) }
    val dpiX = (if (dm.xdpi > 40f) dm.xdpi else dm.densityDpi.toFloat())
    val dpiY = (if (dm.ydpi > 40f) dm.ydpi else dm.densityDpi.toFloat())
    val pxX = dpiX / 25.4f * k
    val pxY = dpiY / 25.4f * k
    val u = if (inch) 25.4f / 16f else 1f
    val perBig = if (inch) 16 else 10
    val perMid = if (inch) 8 else 5

    val lenMm: Float? = if (p0 != null && p1 != null)
        hypot((p1!!.x - p0!!.x) / pxX, (p1!!.y - p0!!.y) / pxY) else null

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().pointerInput(pxX, pxY) {
            detectDragGestures(
                onDragStart = { p0 = it; p1 = it },
                onDrag = { ch, _ -> p1 = ch.position }
            )
        }) {
            val paint = android.graphics.Paint().apply {
                color = pal.line.toArgb(); textSize = 3.4f * pxY; isAntiAlias = true
            }
            fun tl(i: Int): Float = when {
                i % perBig == 0 -> 7f
                i % perMid == 0 -> 4.5f
                inch && i % 4 == 0 -> 3.5f
                else -> 2.5f
            }
            val nY = (size.height / (pxY * u)).toInt()
            for (i in 0..nY) {
                val y = i * u * pxY
                val l = tl(i) * pxX
                drawLine(pal.line, Offset(0f, y), Offset(l, y), if (i % perBig == 0) 3f else 1.5f)
                if (i % perBig == 0 && i > 0) drawContext.canvas.nativeCanvas.drawText("${i / perBig}", l + pxX, y + 1.2f * pxY, paint)
            }
            val nX = (size.width / (pxX * u)).toInt()
            for (i in 0..nX) {
                val x = i * u * pxX
                val l = tl(i) * pxY
                drawLine(pal.line, Offset(x, 0f), Offset(x, l), if (i % perBig == 0) 3f else 1.5f)
                if (i % perBig == 0 && i > 0) drawContext.canvas.nativeCanvas.drawText("${i / perBig}", x - 1.2f * pxX, l + 4.2f * pxY, paint)
            }
            if (cal) {
                val tl0 = Offset(15f * pxX, 22f * pxY)
                drawRect(pal.line, tl0, Size(85.6f * pxX, 53.98f * pxY), style = Stroke(3f))
            }
            val a = p0; val b = p1
            if (a != null && b != null) {
                drawLine(pal.line, a, b, 4f)
                drawCircle(pal.line, 10f, a)
                drawCircle(pal.line, 10f, b)
            }
        }
        Column(Modifier.align(Alignment.Center).padding(start = 40.dp, top = 40.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (lenMm == null) "Проведите пальцем между двумя точками"
                else if (inch) "Длина: %.2f дюйма".format(lenMm / 25.4f)
                else "Длина: %.1f мм (%.2f см)".format(lenMm, lenMm / 10f),
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { inch = !inch }) { Text(if (inch) "Сейчас: дюймы" else "Сейчас: мм") }
                OutlinedButton(onClick = { cal = !cal }) { Text(if (cal) "Скрыть калибровку" else "Калибровка") }
                OutlinedButton(onClick = { p0 = null; p1 = null }) { Text("Сброс") }
            }
            if (cal) {
                Text("Приложите банковскую карту к контуру и двигайте ползунок, пока размеры не совпадут.",
                    style = MaterialTheme.typography.bodySmall)
                Slider(k, { k = it }, valueRange = 0.8f..1.2f,
                    onValueChangeFinished = { prefs.edit().putFloat("k", k).apply() })
                Text("Масштаб: %.3f".format(k), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
