package com.kenzi.vyruchalochka.ui

import android.content.Intent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
fun authenticate(a: FragmentActivity, ok: () -> Unit) {
    val can = BiometricManager.from(a).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
    if (can != BiometricManager.BIOMETRIC_SUCCESS) { ok(); return }
    val prompt = BiometricPrompt(a, ContextCompat.getMainExecutor(a), object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { ok() }
    })
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Журнал замеров")
        .setNegativeButtonText("Отмена")
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        .build()
    prompt.authenticate(info)
}

@Composable
fun JournalScreen(lockEnabled: Boolean) {
    val ctx = LocalContext.current
    var unlocked by remember { mutableStateOf(!lockEnabled) }
    var alias by remember { mutableStateOf("") }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { Journal.load(ctx) }
    val df = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Журнал замеров", style = MaterialTheme.typography.titleLarge)
        if (!unlocked) {
            Text("Журнал защищён отпечатком пальца.")
            Button(onClick = { ctx.findActivity()?.let { a -> authenticate(a) { unlocked = true } } }) { Text("Открыть") }
            return@Column
        }
        val name = remember(Session.tagId, tick) { Session.name(ctx) }
        Text(if (Session.tagId.isEmpty()) "Объект: не выбран. Приложите NFC-метку к телефону." else "Объект: $name",
            style = MaterialTheme.typography.titleMedium)
        if (Session.tagId.isNotEmpty()) {
            OutlinedTextField(alias, { alias = it }, label = { Text("Название объекта для метки") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = { Session.rename(ctx, alias); alias = ""; tick++ }) { Text("Назвать метку") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = {
                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, Journal.csv()) }
                ctx.startActivity(Intent.createChooser(i, "Экспорт журнала"))
            }) { Text("Экспорт") }
            OutlinedButton(onClick = { Journal.clear(ctx) }) { Text("Очистить") }
        }
        Text("Записей: ${Journal.entries.size}", style = MaterialTheme.typography.bodySmall)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(Journal.entries.toList()) { e ->
                PixelCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(8.dp)) {
                        Text(e.title + ": " + e.value, style = MaterialTheme.typography.bodyMedium)
                        Text(df.format(Date(e.time)) + if (e.obj.isNotEmpty()) " · " + e.obj else "", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { Journal.remove(ctx, e) }) { Text("Удалить") }
                    }
                }
            }
        }
    }
}
