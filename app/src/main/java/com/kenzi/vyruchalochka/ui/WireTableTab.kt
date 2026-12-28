package com.kenzi.vyruchalochka.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kenzi.vyruchalochka.calc.*
import kotlin.math.sqrt

private val typical = mapOf(
    1.0 to "C6", 1.5 to "C10", 2.5 to "C16", 4.0 to "C25",
    6.0 to "C32", 10.0 to "C40", 16.0 to "C50", 25.0 to "C63"
)
private val stdBreakers = listOf(6, 10, 16, 20, 25, 32, 40, 50, 63)

@Composable
private fun RowScope.Cell(text: String, bold: Boolean = false) {
    Text(text, Modifier.weight(1f).padding(vertical = 6.dp, horizontal = 1.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center)
}

@Composable
fun WireTableTab() {
    val pal = LocalPal.current
    var layIdx by remember { mutableIntStateOf(5) }
    var three by remember { mutableStateOf(false) }
    var power by remember { mutableStateOf("3500") }
    val lay = Laying.values()[layIdx]
    val p = power.replace(',', '.').toDoubleOrNull()
    val need = if (p != null && p > 0) WiringCalc.current(p, three) else null
    val rows = CopperTable.rows
    val firstOk = need?.let { n -> rows.indexOfFirst { it.second[lay.ordinal] >= n } } ?: -1

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Таблица сечений (медь)", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(power, { power = it }, label = { Text("Нагрузка, Вт") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Row { Checkbox(three, { three = it }); Text("Три фазы (380 В)", Modifier.padding(top = 12.dp)) }
        OutlinedButton(onClick = { layIdx = (layIdx + 1) % Laying.values().size }, Modifier.fillMaxWidth()) {
            Text("Прокладка: " + lay.title)
        }
        if (need != null) {
            if (firstOk >= 0) Text("Ток %.1f А. Минимум по току: %s мм² (отмечено ✔). Длину линии проверьте на вкладке «Расчёт».".format(need, rows[firstOk].first),
                style = MaterialTheme.typography.bodyMedium)
            else Text("Ток %.1f А выше таблицы: нужен проект.".format(need), style = MaterialTheme.typography.bodyMedium)
        }

        Row(Modifier.fillMaxWidth().background(pal.primary)) {
            listOf("мм²", "I доп, А", "1ф, кВт", "3ф, кВт", "Авт. макс", "Типово").forEach {
                Text(it, Modifier.weight(1f).padding(vertical = 6.dp, horizontal = 1.dp),
                    style = MaterialTheme.typography.labelMedium, color = pal.onPrimary, textAlign = TextAlign.Center)
            }
        }
        rows.forEachIndexed { i, (s, cur) ->
            val iDop = cur[lay.ordinal]
            val ok = need != null && iDop >= need
            val bg = if (ok) pal.primary.copy(alpha = 0.25f) else pal.panel
            val kw1 = iDop * 220 * 0.95 / 1000
            val kw3 = sqrt(3.0) * 380 * iDop * 0.95 / 1000
            val br = stdBreakers.lastOrNull { it <= iDop }
            Row(Modifier.fillMaxWidth().background(bg)) {
                Cell((if (s % 1.0 == 0.0) s.toInt().toString() else s.toString()) + if (i == firstOk) " ✔" else "", bold = i == firstOk)
                Cell(iDop.toString())
                Cell("%.1f".format(kw1))
                Cell("%.1f".format(kw3))
                Cell(if (br != null) "C$br" else "—")
                Cell(typical[s] ?: "—")
            }
        }
        Text("Мощность при cos φ 0,95. «Авт. макс» — наибольший номинал, не выше допустимого тока кабеля. «Типово» — обычная практика с запасом: освещение 1,5 мм² C10, розетки 2,5 мм² C16. Данные ПУЭ, табл. 1.3.4. Не заменяет проект.",
            style = MaterialTheme.typography.bodySmall)
    }
}
