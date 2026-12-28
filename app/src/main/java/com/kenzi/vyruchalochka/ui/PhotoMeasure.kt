package com.kenzi.vyruchalochka.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import kotlin.math.acos
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
fun loadBitmap(ctx: Context, uri: Uri): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    var s = 1
    while (o.outWidth / s > 2000 || o.outHeight / s > 2000) s *= 2
    val o2 = BitmapFactory.Options().apply { inSampleSize = s }
    val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
    val ori = ctx.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
    } ?: 1
    val deg = when (ori) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
    if (bmp != null && deg != 0f) {
        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true)
    } else bmp
} catch (e: Exception) { null }

@Composable
fun PhotoMeasureScreen() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) bmp = loadBitmap(ctx, uri)
    }
    var mode by remember { mutableIntStateOf(0) }
    val pts = remember { mutableStateListOf<Offset>() }
    var refMm by remember { mutableStateOf("85.6") }
    val need = if (mode == 0) 4 else 3

    var resultText = "Точек: ${pts.size} из $need"
    var resultValue: String? = null
    if (mode == 0 && pts.size == 4) {
        val ref = (pts[1] - pts[0]).getDistance()
        val obj = (pts[3] - pts[2]).getDistance()
        val r = numD(refMm)
        if (r != null && ref > 1f) {
            val mm = obj / ref * r
            resultValue = "%.1f мм".format(mm)
            resultText = "Длина: %.1f мм (%.2f см)".format(mm, mm / 10)
        }
    }
    if (mode == 1 && pts.size == 3) {
        val u = pts[0] - pts[1]
        val w = pts[2] - pts[1]
        val d = u.getDistance() * w.getDistance()
        if (d > 1f) {
            val ang = Math.toDegrees(acos(((u.x * w.x + u.y * w.y) / d).coerceIn(-1f, 1f).toDouble()))
            resultValue = "%.1f°".format(ang)
            resultText = "Угол: %.1f°".format(ang)
        }
    }

    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Замер по фото", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { picker.launch("image/*") }) { Text("Фото") }
            if (mode == 0) Button(onClick = { mode = 0 }) { Text("Длина") } else OutlinedButton(onClick = { mode = 0; pts.clear() }) { Text("Длина") }
            if (mode == 1) Button(onClick = { mode = 1 }) { Text("Угол") } else OutlinedButton(onClick = { mode = 1; pts.clear() }) { Text("Угол") }
        }
        if (mode == 0) {
            OutlinedTextField(refMm, { refMm = it }, label = { Text("Длина эталона, мм (карта 85,6)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Нажмите 2 конца эталона, затем 2 конца измеряемого.", style = MaterialTheme.typography.bodySmall)
        } else Text("Нажмите 3 точки: конец, вершина, конец.", style = MaterialTheme.typography.bodySmall)

        Box(Modifier.fillMaxWidth().weight(1f).pointerInput(mode) {
            detectTapGestures { p -> if (pts.size < need) pts.add(p) }
        }) {
            val b = bmp
            if (b != null) Image(bitmap = b.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
            else Text("Сделайте фото камерой телефона и загрузите его кнопкой «Фото».", Modifier.align(Alignment.Center))
            Canvas(Modifier.fillMaxSize()) {
                for (i in pts.indices) {
                    val col = if (mode == 0 && i < 2) pal.secondary else pal.primary
                    drawCircle(col, 10f, pts[i])
                }
                if (mode == 0) {
                    if (pts.size >= 2) drawLine(pal.secondary, pts[0], pts[1], 4f)
                    if (pts.size >= 4) drawLine(pal.primary, pts[2], pts[3], 4f)
                } else {
                    if (pts.size >= 2) drawLine(pal.primary, pts[0], pts[1], 4f)
                    if (pts.size >= 3) drawLine(pal.primary, pts[1], pts[2], 4f)
                }
            }
        }
        Text(resultText, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { if (pts.isNotEmpty()) pts.removeAt(pts.size - 1) }) { Text("Назад") }
            OutlinedButton(onClick = { pts.clear() }) { Text("Сброс") }
            val rv = resultValue
            if (rv != null) Button(onClick = { Journal.add(ctx, if (mode == 0) "Длина по фото" else "Угол по фото", rv) }) { Text("В журнал") }
        }
        Text("Снимайте строго перпендикулярно, эталон в одной плоскости с объектом.", style = MaterialTheme.typography.bodySmall)
    }
}
