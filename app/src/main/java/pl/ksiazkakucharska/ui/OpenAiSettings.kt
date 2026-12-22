package pl.ksiazkakucharska.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.ksiazkakucharska.data.photo.PrivatePhotoApi
import pl.ksiazkakucharska.domain.photo.PhotoAction

@Composable
internal fun rememberOwnerCheck(api: PrivatePhotoApi, denied: () -> Unit): (PhotoAction, () -> Unit) -> Unit {
    var pending by remember(api) { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val proceed = pending
        pending = null
        if (api.finish(it.resultCode) && proceed != null) proceed() else denied()
    }
    return { action, proceed ->
        if (pending == null) {
            try {
                val intent = requireNotNull(api.request(action))
                pending = proceed
                launcher.launch(intent)
            } catch (_: Exception) {
                pending = null
                api.finish(0)
                denied()
            }
        }
    }
}

@Composable
internal fun OpenAiSettings() {
    val context = LocalContext.current
    val api = remember(context) { PrivatePhotoApi(context) }
    val scope = rememberCoroutineScope()
    var configured by remember { mutableStateOf(api.configured()) }
    var editing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    val authorize = rememberOwnerCheck(api) { result = "Brak zgody dorosłego. Nie zmieniono klucza." }

    fun submit(key: String?) {
        busy = true
        result = ""
        scope.launch {
            try {
                withContext(Dispatchers.IO) { if (key == null) api.clear() else api.save(key) }
                result = if (key == null) "Klucz usunięty z urządzenia." else "Klucz zapisany. Sprawdzimy go przy pierwszej analizie."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                result = "Nie udało się zmienić klucza. Spróbuj ponownie."
            } finally {
                configured = api.configured()
                busy = false
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Pomysł ze zdjęcia", style = MaterialTheme.typography.titleLarge)
            Text(if (configured) "Klucz OpenAI jest zapisany na tym urządzeniu." else "Bez klucza możesz wpisać składniki i znaleźć danie offline.")
            Text(api.restriction ?: "Dla dorosłych. Każda płatna analiza wymaga potwierdzenia blokady ekranu. Włącz tylko wtedy, gdy dziecko nie zna kodu i nie może odblokować urządzenia. Limit to 5 prób w ciągu 24 godzin.",
                style = MaterialTheme.typography.bodyMedium)
            if (result.isNotEmpty()) Text(result, color = MaterialTheme.colorScheme.primary)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (api.restriction == null) Button({ editing = true }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (configured) "Zmień klucz OpenAI" else "Dodaj klucz API OpenAI")
            }
            if (configured) TextButton({ removing = true }, enabled = !busy) {
                Text("Usuń klucz", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (editing) {
        // Never put this value in saved instance state or display a stored key.
        var value by remember { mutableStateOf("") }
        val clean = value.trim()
        val valid = clean.length in 12..1024 && clean.startsWith("sk-") && clean.all { it.code in 33..126 }
        AlertDialog(
            onDismissRequest = { editing = false },
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            title = { Text("Prywatny klucz OpenAI") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Użyj osobnego klucza projektu tylko na zaufanym urządzeniu. Zapiszemy go w postaci zaszyfrowanej poza kopią zapasową.")
                    OutlinedTextField(
                        value, { value = it.take(1026) }, Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text("Klucz API") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = value.isNotBlank() && !valid,
                    )
                    if (value.isNotBlank() && !valid) Text("Wklej cały klucz zaczynający się od sk-.", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = { Button({ editing = false; authorize(PhotoAction.SAVE) { submit(clean) } }, enabled = valid) { Text("Zapisz") } },
            dismissButton = { TextButton({ editing = false }) { Text("Anuluj") } },
        )
    }
    if (removing) AlertDialog(
        onDismissRequest = { removing = false },
        title = { Text("Usunąć klucz z tabletu?") },
        text = { Text("Nie wyłączy to klucza na koncie OpenAI.") },
        confirmButton = { Button({ removing = false; authorize(PhotoAction.REMOVE) { submit(null) } }) { Text("Usuń") } },
        dismissButton = { TextButton({ removing = false }) { Text("Anuluj") } },
    )
}
