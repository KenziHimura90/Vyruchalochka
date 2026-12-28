package com.kenzi.vyruchalochka.ui

import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

class Pal(
    val bg: Color, val alt: Color, val panel: Color, val ink: Color,
    val primary: Color, val onPrimary: Color, val secondary: Color, val line: Color
)

// pattern: 0 клетка-пиксель, 1 разметка опасной зоны, 2 бетон, 3 чертёж (синька), 4 кирпич
class AppTheme(val name: String, val pattern: Int, val light: Pal, val dark: Pal)

private fun c(v: Long) = Color(v)

val Themes = listOf(
    AppTheme("Стройка", 1,
        Pal(c(0xFFFFF4C2), c(0xFFFFE680), c(0xFFFFFFFF), c(0xFF1A1A1A), c(0xFFFFC400), c(0xFF000000), c(0xFFFF6D00), c(0xFF1A1A1A)),
        Pal(c(0xFF151515), c(0xFF1E1E1E), c(0xFF262626), c(0xFFF5F5F5), c(0xFFFFC400), c(0xFF000000), c(0xFFFF9100), c(0xFFFFC400))),
    AppTheme("Бетон", 2,
        Pal(c(0xFFD5D6D2), c(0xFFB9BBB6), c(0xFFECECE8), c(0xFF1F2124), c(0xFF3F4448), c(0xFFFFFFFF), c(0xFF6B7075), c(0xFF4A4F54)),
        Pal(c(0xFF2A2C2E), c(0xFF45484B), c(0xFF3A3D40), c(0xFFE6E7E8), c(0xFFB0B5BA), c(0xFF111111), c(0xFF8E949A), c(0xFF9AA0A6))),
    AppTheme("Чертёж", 3,
        Pal(c(0xFFE6F0FA), c(0xFFBFD7F0), c(0xFFF7FBFF), c(0xFF0B3D91), c(0xFF0B3D91), c(0xFFFFFFFF), c(0xFF1976D2), c(0xFF1565C0)),
        Pal(c(0xFF0A2A5E), c(0xFF2B58A0), c(0xFF123A78), c(0xFFE8F2FF), c(0xFF8FC1FF), c(0xFF04193A), c(0xFFFFFFFF), c(0xFF8FC1FF))),
    AppTheme("Кирпич", 4,
        Pal(c(0xFFF1E0D3), c(0xFFD9B8A3), c(0xFFFBF1EA), c(0xFF3B1D12), c(0xFFB5472D), c(0xFFFFFFFF), c(0xFF7B4B3A), c(0xFF8C3A24)),
        Pal(c(0xFF2A1612), c(0xFF4A2B22), c(0xFF37201A), c(0xFFF5DCCF), c(0xFFE5775A), c(0xFF1E0C07), c(0xFFC9A08E), c(0xFFE5775A))),
    AppTheme("Ретро", 0,
        Pal(c(0xFFFFF1E8), c(0xFFF5E4D6), c(0xFFFFFFFF), c(0xFF1D2B53), c(0xFF008751), c(0xFFFFFFFF), c(0xFF29ADFF), c(0xFF1D2B53)),
        Pal(c(0xFF14142B), c(0xFF1B1B3A), c(0xFF22224A), c(0xFFF2F0E6), c(0xFF00E436), c(0xFF000000), c(0xFF29ADFF), c(0xFF29ADFF)))
)
val FontNames = listOf("Пиксель", "Чертёж", "Рукопись", "Строгий")
val ModeNames = listOf("День", "Ночь", "Авто")

val LocalPal = staticCompositionLocalOf { Themes[0].dark }
val LocalAppTheme = staticCompositionLocalOf { Themes[0] }

class UiSettings(private val prefs: SharedPreferences) {
    var mode by mutableIntStateOf(prefs.getInt("mode", 2))
    var theme by mutableIntStateOf(prefs.getInt("theme", 0))
    var font by mutableIntStateOf(prefs.getInt("font", 0))
    var lock by mutableStateOf(prefs.getBoolean("lock", false))
    var keepOn by mutableStateOf(prefs.getBoolean("keep", true))
    fun save() {
        prefs.edit().putInt("mode", mode).putInt("theme", theme).putInt("font", font).putBoolean("lock", lock).putBoolean("keep", keepOn).apply()
    }
}

@Composable
fun fontFamilyFor(idx: Int): FontFamily {
    val ctx = LocalContext.current
    return remember(idx) {
        fun res(name: String) = ctx.resources.getIdentifier(name, "font", ctx.packageName)
        when (idx) {
            0 -> res("pixel").let { if (it != 0) FontFamily(Font(it)) else FontFamily.Monospace }
            1 -> FontFamily.Monospace
            2 -> res("hand").let { if (it != 0) FontFamily(Font(it)) else FontFamily.Cursive }
            else -> FontFamily.SansSerif
        }
    }
}

private fun typo(f: FontFamily, k: Float): Typography {
    val d = Typography()
    fun s(b: Int) = (b * k).roundToInt()
    fun st(b: TextStyle, size: Int) =
        b.copy(fontFamily = f, fontSize = s(size).sp, lineHeight = (s(size) * 1.5f).sp, letterSpacing = 0.sp)
    return Typography(
        displayLarge = st(d.displayLarge, 20), displayMedium = st(d.displayMedium, 18), displaySmall = st(d.displaySmall, 16),
        headlineLarge = st(d.headlineLarge, 16), headlineMedium = st(d.headlineMedium, 15), headlineSmall = st(d.headlineSmall, 14),
        titleLarge = st(d.titleLarge, 13), titleMedium = st(d.titleMedium, 11), titleSmall = st(d.titleSmall, 10),
        bodyLarge = st(d.bodyLarge, 11), bodyMedium = st(d.bodyMedium, 10), bodySmall = st(d.bodySmall, 8),
        labelLarge = st(d.labelLarge, 9), labelMedium = st(d.labelMedium, 8), labelSmall = st(d.labelSmall, 7)
    )
}

@Composable
fun PixelTheme(settings: UiSettings, content: @Composable () -> Unit) {
    val dark = when (settings.mode) { 0 -> false; 1 -> true; else -> isSystemInDarkTheme() }
    val t = Themes[settings.theme]
    val pal = if (dark) t.dark else t.light
    val ff = fontFamilyFor(settings.font)
    val k = when (settings.font) { 0 -> 1.0f; 1 -> 1.45f; 2 -> 1.7f; else -> 1.5f }
    val err = Color(0xFFFF1744)
    val scheme = if (dark) darkColorScheme(
        primary = pal.primary, onPrimary = pal.onPrimary, secondary = pal.secondary, onSecondary = pal.onPrimary,
        background = pal.bg, onBackground = pal.ink, surface = pal.bg, onSurface = pal.ink,
        surfaceVariant = pal.panel, onSurfaceVariant = pal.ink, surfaceContainer = pal.panel,
        surfaceContainerHighest = pal.panel, outline = pal.line, error = err
    ) else lightColorScheme(
        primary = pal.primary, onPrimary = pal.onPrimary, secondary = pal.secondary, onSecondary = pal.onPrimary,
        background = pal.bg, onBackground = pal.ink, surface = pal.bg, onSurface = pal.ink,
        surfaceVariant = pal.panel, onSurfaceVariant = pal.ink, surfaceContainer = pal.panel,
        surfaceContainerHighest = pal.panel, outline = pal.line, error = err
    )
    val sq = RoundedCornerShape(0.dp)
    CompositionLocalProvider(LocalPal provides pal, LocalAppTheme provides t) {
        MaterialTheme(colorScheme = scheme, typography = typo(ff, k), shapes = Shapes(sq, sq, sq, sq, sq), content = content)
    }
}

@Composable
fun PixelBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pal = LocalPal.current
    val pattern = LocalAppTheme.current.pattern
    Box(modifier.drawBehind {
        drawRect(pal.bg)
        val u = density
        when (pattern) {
            0 -> {
                val t = 16f * u
                val cols = (size.width / t).toInt() + 1
                val rows = (size.height / t).toInt() + 1
                for (r in 0 until rows) for (cc in 0 until cols) {
                    if ((r + cc) % 2 == 0) drawRect(pal.alt, Offset(cc * t, r * t), Size(t, t))
                }
            }
            1 -> {
                val h = 14f * u
                drawRect(Color.Black, Offset(0f, 0f), Size(size.width, h))
                clipRect(0f, 0f, size.width, h) {
                    var x = -h
                    while (x < size.width + h) {
                        drawLine(pal.primary, Offset(x, h), Offset(x + h, 0f), 8f * u)
                        x += 20f * u
                    }
                }
            }
            2 -> {
                val rnd = java.util.Random(7)
                repeat(700) {
                    drawRect(pal.alt, Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), Size(3f * u, 3f * u))
                }
            }
            3 -> {
                val t = 16f * u
                var x = 0f
                var i = 0
                while (x < size.width) {
                    drawLine(pal.alt, Offset(x, 0f), Offset(x, size.height), if (i % 5 == 0) 2f else 1f); x += t; i++
                }
                var y = 0f
                i = 0
                while (y < size.height) {
                    drawLine(pal.alt, Offset(0f, y), Offset(size.width, y), if (i % 5 == 0) 2f else 1f); y += t; i++
                }
            }
            else -> {
                val h = 14f * u
                val w = 36f * u
                var r = 0
                var y = 0f
                while (y < size.height) {
                    drawLine(pal.alt, Offset(0f, y), Offset(size.width, y), 2f)
                    var x = if (r % 2 == 0) 0f else w / 2
                    while (x < size.width) {
                        drawLine(pal.alt, Offset(x, y), Offset(x, y + h), 2f); x += w
                    }
                    y += h; r++
                }
            }
        }
    }) {
        CompositionLocalProvider(LocalContentColor provides pal.ink) { content() }
    }
}

@Composable
fun PixelCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPal.current
    Card(
        modifier = modifier, shape = RectangleShape,
        colors = CardDefaults.cardColors(containerColor = pal.panel, contentColor = pal.ink),
        border = BorderStroke(3.dp, pal.line), content = content
    )
}

private val defPad = PaddingValues(horizontal = 8.dp, vertical = 8.dp)

@Composable
fun Button(
    onClick: () -> Unit, modifier: Modifier = Modifier,
    contentPadding: PaddingValues = defPad, content: @Composable RowScope.() -> Unit
) = androidx.compose.material3.Button(
    onClick = onClick, modifier = modifier, shape = RectangleShape,
    border = BorderStroke(2.dp, LocalPal.current.ink), contentPadding = contentPadding, content = content
)

@Composable
fun OutlinedButton(
    onClick: () -> Unit, modifier: Modifier = Modifier,
    contentPadding: PaddingValues = defPad, content: @Composable RowScope.() -> Unit
) = androidx.compose.material3.OutlinedButton(
    onClick = onClick, modifier = modifier, shape = RectangleShape,
    colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalPal.current.ink),
    border = BorderStroke(2.dp, LocalPal.current.line), contentPadding = contentPadding, content = content
)

@Composable
fun TextButton(
    onClick: () -> Unit, modifier: Modifier = Modifier,
    contentPadding: PaddingValues = defPad, content: @Composable RowScope.() -> Unit
) = androidx.compose.material3.TextButton(
    onClick = onClick, modifier = modifier, shape = RectangleShape,
    colors = ButtonDefaults.textButtonColors(contentColor = LocalPal.current.ink),
    contentPadding = contentPadding, content = content
)

@Composable
fun PixelNav(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().background(pal.panel).border(2.dp, pal.line).navigationBarsPadding()) {
        tabs.forEachIndexed { i, t ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).background(if (sel) pal.primary else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    t, maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
                    color = if (sel) pal.onPrimary else pal.ink,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
