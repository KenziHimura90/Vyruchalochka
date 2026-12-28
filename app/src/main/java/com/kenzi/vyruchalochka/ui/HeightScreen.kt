package com.kenzi.vyruchalochka.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlin.math.asin
import kotlin.math.sqrt
import kotlin.math.tan
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable
fun CameraPreview(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    DisposableEffect(Unit) {
        onDispose {
            try { ProcessCameraProvider.getInstance(ctx).get().unbindAll() } catch (e: Exception) { }
        }
    }
    AndroidView(modifier = modifier, factory = { c ->
        val pv = PreviewView(c)
        val fut = ProcessCameraProvider.getInstance(c)
        fut.addListener({
            try {
                val provider = fut.get()
                val prev = Preview.Builder().build()
                prev.setSurfaceProvider(pv.surfaceProvider)
                provider.unbindAll()
                provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, prev)
            } catch (e: Exception) { }
        }, ContextCompat.getMainExecutor(c))
        pv
    })
}

@Composable
fun HeightScreen() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val g = rememberGravity()
    var useCam by remember { mutableStateOf(true) }
    var camGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { camGranted = it }

    val elev = g.value?.let { v ->
        val gg = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(0.1f)
        val comp = if (useCam) -v[2] else v[1]
        Math.toDegrees(asin((comp / gg).coerceIn(-1f, 1f).toDouble()))
    }
    var a1 by remember { mutableStateOf<Double?>(null) }
    var a2 by remember { mutableStateOf<Double?>(null) }
    var hs by remember { mutableStateOf("1.5") }
    var ds by remember { mutableStateOf("") }
    val h = numD(hs)
    val known = numD(ds)
    val hasKnown = known != null && known > 0
    val dist: Double? = when {
        hasKnown -> known
        h != null && a1 != null && a1!! < -0.5 -> h / tan(Math.toRadians(-a1!!))
        else -> null
    }
    val height: Double? = if (h != null && dist != null && a2 != null) h + dist * tan(Math.toRadians(a2!!)) else null
    val step = when {
        !hasKnown && a1 == null -> 1
        a2 == null -> 2
        else -> 3
    }

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Высота и расстояние", style = MaterialTheme.typography.titleLarge)
        PixelCard(Modifier.fillMaxWidth()) {
            Text(
                when (step) {
                    1 -> "Шаг 1: наведите перекрестие на САМЫЙ НИЗ объекта (где он стоит на земле) и нажмите «Основание»."
                    2 -> if (hasKnown) "Расстояние задано. Наведите перекрестие на САМЫЙ ВЕРХ объекта и нажмите «Верх»."
                         else "Шаг 2: не сходя с места, наведите перекрестие на САМЫЙ ВЕРХ объекта и нажмите «Верх»."
                    else -> "Готово. Результат ниже. Кнопка «Сброс» начинает заново."
                },
                Modifier.padding(10.dp), style = MaterialTheme.typography.bodyMedium
            )
        }

        if (useCam) {
            if (camGranted) {
                Box(Modifier.fillMaxWidth().height(260.dp)) {
                    CameraPreview(Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) {
                        val c = center
                        drawLine(Color.White, Offset(c.x - 60f, c.y), Offset(c.x + 60f, c.y), 3f)
                        drawLine(Color.White, Offset(c.x, c.y - 60f), Offset(c.x, c.y + 60f), 3f)
                        drawCircle(Color.White, 26f, c, style = Stroke(3f))
                    }
                    Text(
                        "Угол: " + (elev?.let { "%.1f°".format(it) } ?: "—"),
                        Modifier.align(Alignment.TopStart).background(Color(0xAA000000)).padding(6.dp),
                        color = Color.White, style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                Text("Для наведения нужна камера. Фото не сохраняются.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { camLauncher.launch(Manifest.permission.CAMERA) }) { Text("Разрешить камеру") }
            }
        } else {
            Text("Угол верхнего торца: " + (elev?.let { "%.1f°".format(it) } ?: "—"), style = MaterialTheme.typography.titleMedium)
            Text("Держите телефон вертикально у глаза и цельтесь верхним торцом как стволом.", style = MaterialTheme.typography.bodySmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { a1 = elev }) { Text("Основание") }
            Button(onClick = { a2 = elev }) { Text("Верх") }
            OutlinedButton(onClick = { a1 = null; a2 = null }) { Text("Сброс") }
        }
        OutlinedButton(onClick = { useCam = !useCam }, Modifier.fillMaxWidth()) {
            Text(if (useCam) "Метод: камера (сменить на торец)" else "Метод: торец (сменить на камеру)")
        }
        OutlinedTextField(hs, { hs = it }, label = { Text("Высота телефона над землёй, м") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ds, { ds = it }, label = { Text("Расстояние до объекта, м (если знаете)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Text("Основание: " + (a1?.let { "%.1f°".format(it) } ?: "—") + "   Верх: " + (a2?.let { "%.1f°".format(it) } ?: "—"))
        if (dist != null) Text("Расстояние: %.2f м".format(dist), style = MaterialTheme.typography.titleMedium)
        if (height != null) {
            Text("Высота объекта: %.2f м".format(height), style = MaterialTheme.typography.titleMedium)
            Button(onClick = { Journal.add(ctx, "Высота объекта", "%.2f м (расст. %.2f м)".format(height, dist ?: 0.0)) }) { Text("В журнал") }
        }
        if (!hasKnown && a1 != null && a1!! >= -0.5) {
            Text("Угол на основание слишком мал. Встаньте ближе, чтобы смотреть вниз хотя бы на 10°.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
