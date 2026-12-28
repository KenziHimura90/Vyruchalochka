package com.kenzi.vyruchalochka.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
private fun xyOf(pts: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
    val r = 6371000.0
    val lat0 = Math.toRadians(pts.map { it.first }.average())
    return pts.map { Pair(r * Math.toRadians(it.second) * cos(lat0), r * Math.toRadians(it.first)) }
}

fun polygonAreaM2(pts: List<Pair<Double, Double>>): Double {
    if (pts.size < 3) return 0.0
    val xy = xyOf(pts)
    var s = 0.0
    for (i in xy.indices) {
        val j = (i + 1) % xy.size
        s += xy[i].first * xy[j].second - xy[j].first * xy[i].second
    }
    return abs(s) / 2
}

fun polygonPerimeterM(pts: List<Pair<Double, Double>>): Double {
    if (pts.size < 2) return 0.0
    val xy = xyOf(pts)
    var s = 0.0
    for (i in xy.indices) {
        val j = (i + 1) % xy.size
        val dx = xy[i].first - xy[j].first
        val dy = xy[i].second - xy[j].second
        s += sqrt(dx * dx + dy * dy)
    }
    return s
}

@Composable
fun GpsScreen() {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var last by remember { mutableStateOf<Location?>(null) }
    val pts = remember { mutableStateListOf<Pair<Double, Double>>() }

    DisposableEffect(granted) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val l = object : LocationListener {
            override fun onLocationChanged(loc: Location) { last = loc }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        if (granted) {
            try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, l) } catch (e: Exception) { }
        }
        onDispose { try { lm.removeUpdates(l) } catch (e: Exception) { } }
    }

    val area = polygonAreaM2(pts)
    val per = polygonPerimeterM(pts)
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Участок по GPS", style = MaterialTheme.typography.titleLarge)
        if (!granted) {
            Text("Нужен доступ к геолокации. Данные остаются на телефоне.")
            Button(onClick = { launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) { Text("Разрешить") }
        } else {
            val loc = last
            if (loc == null) Text("Ищу спутники... выйдите на открытое место.")
            else {
                Text("Точность: ±%.0f м".format(loc.accuracy), style = MaterialTheme.typography.titleMedium)
                Text("%.6f, %.6f".format(loc.latitude, loc.longitude), style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { last?.let { pts.add(Pair(it.latitude, it.longitude)) } }) { Text("Точка") }
                OutlinedButton(onClick = { if (pts.isNotEmpty()) pts.removeAt(pts.size - 1) }) { Text("Назад") }
                OutlinedButton(onClick = { pts.clear() }) { Text("Сброс") }
            }
            Text("Точек: ${pts.size}", style = MaterialTheme.typography.bodyMedium)
            if (pts.size >= 3) {
                Text("Площадь: %.0f м²".format(area), style = MaterialTheme.typography.titleMedium)
                Text("Периметр: %.0f м".format(per), style = MaterialTheme.typography.titleMedium)
                Button(onClick = { Journal.add(ctx, "Участок (GPS)", "%.0f м², периметр %.0f м".format(area, per)) }) { Text("В журнал") }
            }
        }
        Text("Обойдите углы участка и ставьте точку в каждом. Точность GPS обычно несколько метров: для чертежей и кадастра не годится.",
            style = MaterialTheme.typography.bodySmall)
    }
}
