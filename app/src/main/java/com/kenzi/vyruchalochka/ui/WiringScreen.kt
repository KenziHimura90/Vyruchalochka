package com.kenzi.vyruchalochka.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kenzi.vyruchalochka.calc.*

@Composable
fun WiringScreen() {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Расчёт") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Справка") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Таблица") })
        }
        when (tab) { 0 -> WiringCalcTab(); 1 -> ElectricRefTab(); else -> WireTableTab() }
    }
}

@Composable
fun WiringCalcTab() {
    var power by remember { mutableStateOf("3500") }
    var length by remember { mutableStateOf("20") }
    var three by remember { mutableStateOf(false) }
    var laying by remember { mutableStateOf(Laying.ONE_3C) }
    val res = remember(power, length, three, laying) {
        val p = power.replace(',', '.').toDoubleOrNull()
        val l = length.replace(',', '.').toDoubleOrNull()
        if (p != null && l != null && p > 0) WiringCalc.calc(p, three, laying, l) else null
    }
    val kb = KeyboardOptions(keyboardType = KeyboardType.Decimal)

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Сечение кабеля и автомат", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(power, { power = it }, label = { Text("Мощность, Вт") }, singleLine = true, keyboardOptions = kb)
        OutlinedTextField(length, { length = it }, label = { Text("Длина линии, м") }, singleLine = true, keyboardOptions = kb)
        Row { Checkbox(three, { three = it }); Text("Три фазы (380 В)", Modifier.padding(top = 12.dp)) }
        Laying.values().forEach { l ->
            Row { RadioButton(laying == l, { laying = l }); Text(l.title, Modifier.padding(top = 12.dp)) }
        }
        res?.let {
            Text("Ток нагрузки: %.1f А".format(it.currentA))
            if (it.sectionMm2 != null) {
                Text("Сечение меди: ${it.sectionMm2} мм²", style = MaterialTheme.typography.titleMedium)
                Text("Автомат: C${it.breakerA}", style = MaterialTheme.typography.titleMedium)
                Text("Потеря напряжения: %.2f %%".format(it.dropPercent))
            } else Text(it.warning ?: "")
        }
        Text("Расчёт ориентировочный (ПУЭ, табл. 1.3.4, медь). Не заменяет проект. Работы в щитке выполняет электрик с допуском.",
            style = MaterialTheme.typography.bodySmall)
    }
}
