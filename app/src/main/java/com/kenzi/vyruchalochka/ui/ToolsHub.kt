package com.kenzi.vyruchalochka.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
private val toolNames = listOf(
    "Шаблон угла", "Расчёты", "Люксметр", "Шумомер", "Компас", "Поиск металла",
    "Вибромер", "Высота и расстояние", "Замер по фото", "Участок (GPS)", "Фонарь", "Датчики"
)

@Composable
fun ToolsHub() {
    var sel by remember { mutableIntStateOf(-1) }
    BackHandler(enabled = sel >= 0) { sel = -1 }
    if (sel < 0) {
        Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Приборы", style = MaterialTheme.typography.headlineSmall)
            toolNames.forEachIndexed { i, n ->
                OutlinedButton(onClick = { sel = i }, Modifier.fillMaxWidth()) { Text(n) }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            TextButton(onClick = { sel = -1 }) { Text("← Приборы") }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (sel) {
                    0 -> AnglePickerScreen()
                    1 -> CalcScreen()
                    2 -> LuxScreen()
                    3 -> SoundScreen()
                    4 -> CompassScreen()
                    5 -> MetalScreen()
                    6 -> VibroScreen()
                    7 -> HeightScreen()
                    8 -> PhotoMeasureScreen()
                    9 -> GpsScreen()
                    10 -> TorchScreen()
                    else -> SensorsScreen()
                }
            }
        }
    }
}
