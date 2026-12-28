package com.kenzi.vyruchalochka.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Suppress("DEPRECATION")
fun currentVersionCode(ctx: android.content.Context): Long {
    val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
    return if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else pi.versionCode.toLong()
}

@Composable
fun SettingsScreen(s: UiSettings) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf("") }
    var url by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Вид · v0.8.1", style = MaterialTheme.typography.headlineSmall)

        Text("Режим", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ModeNames.forEachIndexed { i, n ->
                val m = Modifier.weight(1f)
                if (s.mode == i) Button(onClick = { s.mode = i; s.save() }, m) { Text(n, maxLines = 1) }
                else OutlinedButton(onClick = { s.mode = i; s.save() }, m) { Text(n, maxLines = 1) }
            }
        }
        Text("Авто: как в системе телефона.", style = MaterialTheme.typography.bodySmall)

        Text("Тема", style = MaterialTheme.typography.titleMedium)
        Themes.forEachIndexed { i, t ->
            val m = Modifier.fillMaxWidth()
            if (s.theme == i) Button(onClick = { s.theme = i; s.save() }, m) { Text(t.name) }
            else OutlinedButton(onClick = { s.theme = i; s.save() }, m) { Text(t.name) }
        }

        Text("Шрифт", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FontNames.take(2).forEachIndexed { i, n ->
                val m = Modifier.weight(1f)
                if (s.font == i) Button(onClick = { s.font = i; s.save() }, m) { Text(n, maxLines = 1) }
                else OutlinedButton(onClick = { s.font = i; s.save() }, m) { Text(n, maxLines = 1) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FontNames.drop(2).forEachIndexed { j, n ->
                val i = j + 2
                val m = Modifier.weight(1f)
                if (s.font == i) Button(onClick = { s.font = i; s.save() }, m) { Text(n, maxLines = 1) }
                else OutlinedButton(onClick = { s.font = i; s.save() }, m) { Text(n, maxLines = 1) }
            }
        }

        Row {
            Checkbox(s.keepOn, { s.keepOn = it; s.save() })
            Text("Не гасить экран", Modifier.padding(top = 12.dp))
        }
        Row {
            Checkbox(s.lock, { s.lock = it; s.save() })
            Text("Защитить журнал отпечатком", Modifier.padding(top = 12.dp))
        }

        Text("Обновление", style = MaterialTheme.typography.titleMedium)
        Text("Сборка: ${currentVersionCode(ctx)}", style = MaterialTheme.typography.bodySmall)
        Button(onClick = {
            status = "Проверяю..."
            url = null
            Thread {
                try {
                    val c = URL("https://api.github.com/repos/KenziHimura90/Vyruchalochka/releases/latest").openConnection() as HttpURLConnection
                    c.setRequestProperty("User-Agent", "Vyruchalochka")
                    c.setRequestProperty("Accept", "application/vnd.github+json")
                    c.connectTimeout = 8000
                    c.readTimeout = 8000
                    if (c.responseCode != 200) {
                        status = "Релизов нет или репозиторий закрыт (код ${c.responseCode})"
                        return@Thread
                    }
                    val o = JSONObject(c.inputStream.bufferedReader().readText())
                    val n = o.getString("tag_name").filter { it.isDigit() }.toLongOrNull() ?: 0L
                    val a = o.optJSONArray("assets")
                    val u = if (a != null && a.length() > 0) a.getJSONObject(0).getString("browser_download_url") else o.getString("html_url")
                    if (n > currentVersionCode(ctx)) { status = "Есть новая сборка $n"; url = u }
                    else status = "У вас последняя версия"
                } catch (e: Exception) {
                    status = "Нет связи"
                }
            }.start()
        }) { Text("Проверить обновление") }
        if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodyMedium)
        url?.let { u ->
            Button(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }) { Text("Скачать") }
        }

        PixelCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Образец", style = MaterialTheme.typography.titleMedium)
                Text("Уровень 0,0°, кабель 2,5 мм², автомат C16.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
