package com.kenzi.vyruchalochka.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject

data class Step(val text: String, val warning: String?)
data class Guide(
    val id: String, val category: String, val title: String,
    val tools: List<String>, val steps: List<Step>, val check: List<String>
)

fun loadGuides(ctx: Context): List<Guide> =
    (ctx.assets.list("guides") ?: emptyArray()).filter { it.endsWith(".json") }.sorted().map { f ->
        val o = JSONObject(ctx.assets.open("guides/$f").bufferedReader().readText())
        val tools = o.optJSONArray("tools")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
        val check = o.optJSONArray("check")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
        val steps = o.getJSONArray("steps").let { a ->
            List(a.length()) {
                val s = a.getJSONObject(it)
                Step(s.getString("text"), if (s.isNull("warning")) null else s.getString("warning"))
            }
        }
        Guide(o.optString("id"), o.optString("category", "Прочее"), o.getString("title"), tools, steps, check)
    }

@Composable
fun GuidesScreen() {
    val ctx = LocalContext.current
    val guides = remember { loadGuides(ctx) }
    var open by remember { mutableStateOf<Guide?>(null) }
    var query by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Все") }
    BackHandler(enabled = open != null) { open = null }

    val g = open
    if (g == null) {
        val cats = listOf("Все") + guides.map { it.category }.distinct()
        val shown = guides.filter {
            (cat == "Все" || it.category == cat) && it.title.contains(query, ignoreCase = true)
        }
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Инструкции по монтажу", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(query, { query = it }, label = { Text("Поиск") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cats.forEach { c ->
                    if (c == cat) Button(onClick = { cat = c }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text(c) }
                    else OutlinedButton(onClick = { cat = c }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text(c) }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown) { x ->
                    PixelCard(Modifier.fillMaxWidth().clickable { open = x }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(x.title, style = MaterialTheme.typography.titleMedium)
                            Text(x.category, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    } else {
        val done = remember(g) { mutableStateListOf<Boolean>().apply { repeat(g.steps.size) { add(false) } } }
        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { TextButton(onClick = { open = null }) { Text("← Назад") } }
            item { Text(g.title, style = MaterialTheme.typography.headlineSmall) }
            if (g.tools.isNotEmpty()) item { Text("Инструмент и материалы: " + g.tools.joinToString(", ")) }
            items(g.steps.size) { i ->
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(done[i], { done[i] = it })
                    Column(Modifier.padding(top = 12.dp)) {
                        Text("${i + 1}. ${g.steps[i].text}")
                        g.steps[i].warning?.let { Text("⚠ $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (g.check.isNotEmpty()) {
                item { Text("Проверка в конце", style = MaterialTheme.typography.titleMedium) }
                items(g.check) { Text("✔ $it") }
            }
            item { Text("Инструкция общая. Учитывайте требования производителя оборудования и местные нормы.", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
