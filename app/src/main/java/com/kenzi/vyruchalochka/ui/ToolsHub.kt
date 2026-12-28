package com.kenzi.vyruchalochka.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
private val toolNames = listOf(
    "Шаблон угла", "Расчёты", "Люксметр", "Шумомер", "Компас", "Поиск металла",
    "Вибромер", "Высота и расстояние", "Замер по фото", "Участок (GPS)", "Фонарь", "Датчики"
)

private val helps = listOf(
        listOf("Положите деталь на экран телефона.", "Перетащите кружок-вершину в угол детали, а два конца линий совместите с её сторонами.", "Угол показан вверху. Рядом дополнение до 180°.", "Слайдером задайте радиус: зелёная дуга должна совпасть со скруглением детали.", "Для точности масштаба сравните длину с банковской картой (85,6 мм) и подправьте слайдер калибровки."),
        listOf("Выберите нужный блок: уклон, уклон трубы, плитка или бетон.", "Введите числа в поля, результат считается сразу.", "Для плитки запас на подрезку по умолчанию 10 %, его можно менять."),
        listOf("Датчик света находится у фронтальной камеры, рядом с динамиком.", "Направьте эту сторону экрана на измеряемую поверхность, как будто хотите снять её на селфи.", "Число в люксах (лк) меняется сразу. «Мин» и «Макс» показывают крайние значения.", "Нажмите «В журнал», чтобы сохранить результат."),
        listOf("Нажмите «Разрешить» и дайте доступ к микрофону. Звук не записывается.", "Держите телефон на месте, микрофон не закрывайте пальцем.", "Число в дБ условное: оно годится для сравнения мест, но не для официальных замеров.", "«Сброс» очищает максимум."),
        listOf("Держите телефон ровно, экраном вверх, подальше от металла и магнитов.", "Красная стрелка показывает на магнитный север.", "Сверху написан азимут в градусах и сторона света.", "Если стрелка скачет, подвигайте телефоном «восьмёркой»."),
        listOf("Отойдите от стены и нажмите «Обнулить на чистом месте».", "Медленно водите задней стороной телефона вдоль стены.", "Если полоса растёт и краснеет, рядом стальной предмет (арматура, труба, профиль).", "Провода под напряжением и цветной металл не определяются. Точность низкая."),
        listOf("Положите телефон на вибрирующую поверхность (станок, стол с инструментом).", "Включите вибрацию и подождите пару секунд.", "СКЗ показывает среднюю силу вибрации, «Пик» — самый сильный толчок.", "Для сохранения нажмите «В журнал»."),
        listOf("Встаньте на ровном месте и введите высоту, на которой держите телефон (у глаз около 1,5 м).", "Наведите перекрестие на камере на самый низ объекта и нажмите «Основание».", "Не сходя с места, наведите перекрестие на самый верх и нажмите «Верх».", "Приложение покажет расстояние и высоту. Если расстояние известно, введите его и пропустите первый шаг."),
        listOf("Сфотографируйте объект камерой телефона строго прямо, положив рядом эталон известной длины (например, банковскую карту).", "Нажмите «Фото» и выберите снимок.", "В режиме «Длина» отметьте два конца эталона, затем два конца измеряемого.", "В режиме «Угол» отметьте три точки: конец, вершину, конец.", "«Назад» убирает последнюю точку."),
        listOf("Разрешите геолокацию и выйдите на открытое место: ждите, пока точность станет лучше ±5 м.", "Подойдите к первому углу участка и нажмите «Точка».", "Обойдите остальные углы по кругу и ставьте точку в каждом.", "С трёх точек показываются площадь и периметр."),
        listOf("Нажмите большую кнопку, чтобы включить фонарь.", "При выходе из раздела фонарь выключится."),
        listOf("Здесь список всех датчиков вашего телефона.", "Галочка значит, что датчик есть, крестик — нет.", "Если есть барометр, нажмите «Ноль здесь» и ходите по этажам: приложение покажет перепад высоты.")
    )

@Composable
fun ToolsHub() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("help", Context.MODE_PRIVATE) }
    var sel by rememberSaveable { mutableStateOf(-1) }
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
        var open by remember(sel) { mutableStateOf(!prefs.getBoolean("seen$sel", false)) }
        LaunchedEffect(sel) { prefs.edit().putBoolean("seen$sel", true).apply() }
        Column(Modifier.fillMaxSize()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { sel = -1 }) { Text("← Приборы") }
                OutlinedButton(onClick = { open = !open }) { Text(if (open) "Скрыть" else "? Как пользоваться") }
            }
            if (open) {
                PixelCard(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(toolNames[sel], style = MaterialTheme.typography.titleMedium)
                        helps[sel].forEachIndexed { i, t -> Text("${i + 1}. $t", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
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
