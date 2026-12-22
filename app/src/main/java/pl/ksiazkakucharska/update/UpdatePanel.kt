package pl.ksiazkakucharska.update

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.DateFormat

@Composable
internal fun UpdatePanel() {
    val context = LocalContext.current
    val app = context.applicationContext
    val prefs = remember { app.prefs() }
    val version = remember { app.appInfo().versionName }
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled",true)) }
    val running by Updates.running.collectAsState()
    val message by Updates.message.collectAsState()
    val approval by Updates.approval.collectAsState()
    var allowed by remember { mutableStateOf(app.packageManager.canRequestPackageInstalls()) }
    val owner = context as? androidx.activity.ComponentActivity
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _,event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = app.packageManager.canRequestPackageInstalls()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Aktualizacje · " + version, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Automatycznie raz dziennie przez Wi-Fi")
                }
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    prefs.edit().putBoolean("enabled",it).apply()
                    Updates.schedule(app)
                },enabled = !running)
            }
            Text(message.ifBlank { prefs.getString("lastState",null) ?: "Sprawdzam nowe dania, zdjęcia i funkcje, gdy nie gotujesz." },
                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            val last = prefs.getLong("checked",0)
            if (last > 0) Text("Ostatnie sprawdzenie · " + DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(java.util.Date(last)), style = MaterialTheme.typography.bodyMedium)
            if (running) LinearProgressIndicator(Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { scope.launch(Dispatchers.IO) { Updates.check(app,true) } }, enabled = !running) {
                    Text("Sprawdź teraz")
                }
                if (!allowed) OutlinedButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:" + app.packageName))) }
                        .onFailure { Updates.status("Otwórz ustawienia instalowania aplikacji w Androidzie.") }
                }) { Text("Zezwól na aktualizacje aplikacji") }
                if (approval != null) OutlinedButton(onClick = {
                    val request = Updates.approval.value
                    Updates.approval.value = null
                    if (request != null) runCatching { context.startActivity(request) }
                        .onFailure { Updates.status("Ponownie sprawdź aktualizacje") }
                }) { Text("Potwierdź instalację") }
            }
            prefs.getString("note",null)?.let { Text("Wydanie " + prefs.getString("available","") + " · " + it,style=MaterialTheme.typography.bodyMedium) }
            val catalogDate = prefs.getLong("catalogDate",0)
            val formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT)
            val installed = app.appInfo().lastUpdateTime
            Text("Instalacja aplikacji · " + formatter.format(java.util.Date(installed)) +
                if (catalogDate > installed) "\nAktualizacja przepisów · " + formatter.format(java.util.Date(catalogDate)) else "",
                style = MaterialTheme.typography.bodyMedium)
            Text("Twoje przepisy, zakupy i spiżarnia pozostają na tym urządzeniu.", style = MaterialTheme.typography.bodyMedium)
            Text("GitHub · " + REPO,style=MaterialTheme.typography.bodySmall)
        }
    }
}
