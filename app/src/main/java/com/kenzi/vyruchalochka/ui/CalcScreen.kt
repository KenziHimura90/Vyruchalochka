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
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.tan

private fun num(s: String): Double? = s.replace(',', '.').toDoubleOrNull()

@Composable
private fun NF(label: String, v: String, set: (String) -> Unit) {
    OutlinedTextField(v, set, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth())
}

@Composable
fun CalcScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Расчёты", style = MaterialTheme.typography.headlineSmall)
        SlopeCard()
        PipeSlopeCard()
        TileCard()
        ConcreteCard()
    }
}

@Composable
private fun SlopeCard() {
    var ang by remember { mutableStateOf("") }
    var pct by remember { mutableStateOf("") }
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Уклон: градусы, проценты, мм/м", style = MaterialTheme.typography.titleMedium)
            NF("Угол, °", ang) { ang = it }
            num(ang)?.let {
                val t = tan(Math.toRadians(it))
                Text("= %.2f %%  =  %.1f мм на метр".format(t * 100, t * 1000))
            }
            NF("Уклон, %", pct) { pct = it }
            num(pct)?.let {
                Text("= %.2f°  =  %.1f мм на метр".format(Math.toDegrees(atan(it / 100)), it * 10))
            }
        }
    }
}

@Composable
private fun PipeSlopeCard() {
    var len by remember { mutableStateOf("") }
    var big by remember { mutableStateOf(false) }
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Уклон канализационной трубы", style = MaterialTheme.typography.titleMedium)
            Row {
                RadioButton(!big, { big = false }); Text("40–50 мм (3 см/м)", Modifier.padding(top = 12.dp))
            }
            Row {
                RadioButton(big, { big = true }); Text("75–110 мм (2 см/м)", Modifier.padding(top = 12.dp))
            }
            NF("Длина участка, м", len) { len = it }
            num(len)?.let {
                val drop = it * (if (big) 2.0 else 3.0)
                Text("Перепад высоты на участке: %.1f см".format(drop))
            }
        }
    }
}

@Composable
private fun TileCard() {
    var w by remember { mutableStateOf("") }
    var l by remember { mutableStateOf("") }
    var ta by remember { mutableStateOf("30") }
    var tb by remember { mutableStateOf("30") }
    var res by remember { mutableStateOf("10") }
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Плитка", style = MaterialTheme.typography.titleMedium)
            NF("Ширина помещения, м", w) { w = it }
            NF("Длина помещения, м", l) { l = it }
            NF("Плитка: сторона A, см", ta) { ta = it }
            NF("Плитка: сторона B, см", tb) { tb = it }
            NF("Запас на подрезку, %", res) { res = it }
            val W = num(w); val L = num(l); val A = num(ta); val B = num(tb); val R = num(res)
            if (W != null && L != null && A != null && B != null && R != null && A > 0 && B > 0) {
                val area = W * L
                val n = ceil(area / (A * B / 10000.0) * (1 + R / 100))
                Text("Площадь: %.2f м². Плиток с запасом: %d шт.".format(area, n.toInt()))
            }
        }
    }
}

@Composable
private fun ConcreteCard() {
    var l by remember { mutableStateOf("") }
    var w by remember { mutableStateOf("") }
    var h by remember { mutableStateOf("") }
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Бетон / стяжка", style = MaterialTheme.typography.titleMedium)
            NF("Длина, м", l) { l = it }
            NF("Ширина, м", w) { w = it }
            NF("Толщина, см", h) { h = it }
            val L = num(l); val W = num(w); val H = num(h)
            if (L != null && W != null && H != null) {
                val v = L * W * H / 100.0
                Text("Объём: %.2f м³. С запасом 5 %%: %.2f м³".format(v, v * 1.05))
            }
        }
    }
}
