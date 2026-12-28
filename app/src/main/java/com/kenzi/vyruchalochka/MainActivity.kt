package com.kenzi.vyruchalochka

import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.fragment.app.FragmentActivity
import com.kenzi.vyruchalochka.ui.*

class MainActivity : FragmentActivity() {
    private var nfc: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = UiSettings(getSharedPreferences("ui", MODE_PRIVATE))
        setContent {
            PixelTheme(settings) {
                PixelBackground(Modifier.fillMaxSize()) { App(settings) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfc = NfcAdapter.getDefaultAdapter(this)
        nfc?.enableReaderMode(
            this,
            NfcAdapter.ReaderCallback { tag -> Session.tagId = tag.id.joinToString("") { "%02X".format(it) } },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
            null
        )
    }

    override fun onPause() {
        super.onPause()
        nfc?.disableReaderMode(this)
    }
}

@Composable
fun App(settings: UiSettings) {
    val tabs = listOf("Уровень", "Приборы", "Ток", "Монтаж", "Журнал", "Вид")
    var tab by rememberSaveable { mutableStateOf(0) }
    val view = LocalView.current
    DisposableEffect(settings.keepOn) {
        view.keepScreenOn = settings.keepOn
        onDispose { }
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = LocalPal.current.ink,
        bottomBar = { PixelNav(tabs, tab) { tab = it } }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> LevelScreen()
                1 -> ToolsHub()
                2 -> WiringScreen()
                3 -> GuidesScreen()
                4 -> JournalScreen(settings.lock)
                else -> SettingsScreen(settings)
            }
        }
    }
}
