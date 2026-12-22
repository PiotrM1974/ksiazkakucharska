package pl.ksiazkakucharska.ui

import android.net.Uri
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.ksiazkakucharska.data.photo.MealPhoto
import pl.ksiazkakucharska.data.photo.PrivatePhotoApi
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.photo.FoodLabels
import pl.ksiazkakucharska.domain.photo.MealIdea
import pl.ksiazkakucharska.domain.photo.MealIndex

import pl.ksiazkakucharska.domain.photo.PhotoAction

internal class PhotoSession {
    val preview = mutableStateOf<MealPhoto?>(null)
    fun clear() { preview.value = null }
}

private enum class PhotoSection { PREVIEW, NOTICE, RESULTS }

@Composable
internal fun PhotoIdeaScreen(
    recipes: List<Recipe>,
    session: PhotoSession,
    onOpen: (Recipe) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val api = remember(context) { PrivatePhotoApi(context) }
    val configured = remember(api) { api.restriction == null && api.configured() }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    var capture by rememberSaveable { mutableStateOf<String?>(null) }
    var image by session.preview
    var dish by rememberSaveable { mutableStateOf("") }
    var products by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf<PhotoSection?>(null) }

    fun Modifier.anchor(section: PhotoSection): Modifier {
        if (reveal != section) return this
        return onGloballyPositioned { position ->
            if (reveal == section) {
                reveal = null
                val target = position.positionInParent().y.toInt()
                scope.launch { scroll.animateScrollTo(target) }
            }
        }
    }

    fun reset() {
        image = null
        dish = ""
        products = ""
        search = false
        message = ""
        reveal = null
    }

    fun load(uri: Uri, camera: Boolean) {
        busy = true
        message = ""
        scope.launch {
            try {
                val photo = withContext(Dispatchers.IO) { MealPhoto.read(context, uri) }
                if (configured) reset()
                image = photo
                reveal = PhotoSection.PREVIEW
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Nie można otworzyć tego zdjęcia. Wybierz inne."
                reveal = PhotoSection.NOTICE
            } finally {
                if (camera) MealPhoto.discardCameraFile(context, uri)
                busy = false
            }
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = capture?.let { it.toUri() }
        capture = null
        if (uri != null) {
            if (success) load(uri, true) else MealPhoto.discardCameraFile(context, uri)
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) load(uri, false)
    }

    fun analyze(photo: MealPhoto) {
        sending = true
        message = ""
        scope.launch {
            try {
                val labels = withContext(Dispatchers.IO) { api.recognize(photo.jpeg()) }
                dish = labels.dish
                products = labels.ingredients.joinToString()
                search = dish.isNotBlank() || products.isNotBlank()
                message = if (search) "Sprawdź, co udało się rozpoznać. Możesz poprawić nazwy." else
                    "Nie rozpoznaję jedzenia. Spróbuj z innym zdjęciem albo wpisz składniki."
            } catch (e: CancellationException) {
                throw e
            } catch (e: PrivatePhotoApi.Problem) {
                message = e.explanation
            } catch (_: Exception) {
                message = "Nie udało się odczytać zdjęcia. Spróbuj ponownie."
            } finally {
                sending = false
                if (message.isNotBlank()) reveal = PhotoSection.NOTICE
            }
        }
    }
    val locked = busy || sending
    val authorize = rememberOwnerCheck(api) {
        message = "Brak zgody dorosłego. Zdjęcie zostało na urządzeniu."
        reveal = PhotoSection.NOTICE
    }
    Column(modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pokaż tylko jedzenie, bez osób i prywatnych informacji.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val action = Modifier.widthIn(min = 190.dp).heightIn(min = 52.dp)
            Button(onClick = {
                focus.clearFocus()
                try {
                    val uri = MealPhoto.prepareCamera(context)
                    capture = uri.toString()
                    camera.launch(uri)
                } catch (_: Exception) {
                    capture?.let { MealPhoto.discardCameraFile(context, it.toUri()) }
                    capture = null
                    message = "Aparat jest niedostępny. Wybierz zdjęcie z galerii."
                    reveal = PhotoSection.NOTICE
                }
            }, enabled = !locked, modifier = action) {
                Glyph(Mark.Camera)
                Spacer(Modifier.width(10.dp))
                Text(if (image == null) "Zrób zdjęcie" else "Zrób nowe zdjęcie")
            }
            OutlinedButton(onClick = {
                focus.clearFocus()
                try {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: Exception) {
                    message = "Nie udało się otworzyć galerii. Spróbuj zrobić zdjęcie."
                    reveal = PhotoSection.NOTICE
                }
            }, enabled = !locked, modifier = action) { Text("Wybierz z galerii") }
        }
        Text(
            if (configured) "Płatna analiza w OpenAI jest opcjonalna. Zdjęcie wyślemy tylko za zgodą dorosłego."
            else "Tryb lokalny. Zdjęcie służy tylko do podglądu. Nie wysyłamy go do OpenAI.",
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
        )
        image?.let { photo ->
            Image(photo.preview.asImageBitmap(), "Podgląd zdjęcia",
                Modifier.anchor(PhotoSection.PREVIEW).fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp)))
            if (configured) Button(onClick = { confirmation = true }, enabled = !locked,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Rozpoznaj jedzenie") }
            TextButton(onClick = { if (configured) reset() else session.clear() }, enabled = !locked) { Text(if (configured) "Usuń zdjęcie i wynik" else "Usuń zdjęcie") }
            if (confirmation) AlertDialog(
                onDismissRequest = { confirmation = false },
                title = { Text("Wysłać zdjęcie do OpenAI?") },
                text = { Text("Wyślemy tylko pomniejszone zdjęcie bez metadanych i polecenie rozpoznania jedzenia. Analiza może obciążyć konto API. Dorosły potwierdzi wysyłkę blokadą ekranu. Limit to 5 prób w ciągu 24 godzin.") },
                confirmButton = { Button({ confirmation = false; authorize(PhotoAction.SEND) { if (image === photo) analyze(photo) } }) { Text("Potwierdź i wyślij") } },
                dismissButton = { TextButton({ confirmation = false }) { Text("Anuluj") } },
            )
        }
        if (locked) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(if (sending) "Rozpoznaję jedzenie…" else "Przygotowuję zdjęcie…")
        }
        if (message.isNotBlank()) Text(message, Modifier.anchor(PhotoSection.NOTICE),
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        HorizontalDivider()
        Text("Znajdź w książce", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Wpisz nazwę dania lub składniki po przecinku. Wyszukiwanie działa bez internetu i klucza API.")
        OutlinedTextField(dish, { dish = it.take(100); search = false }, Modifier.fillMaxWidth(),
            label = { Text("Danie") }, singleLine = true, enabled = !locked)
        OutlinedTextField(products, { products = it.take(1000); search = false }, Modifier.fillMaxWidth(),
            label = { Text("Składniki") }, placeholder = { Text("np. jajka, masło, szczypiorek") }, maxLines = 5, enabled = !locked)
        Button(onClick = { focus.clearFocus(); search = true; reveal = PhotoSection.RESULTS },
            enabled = !locked && (dish.isNotBlank() || products.isNotBlank()),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Pokaż przepisy") }
        if (search && !locked) {
            val labels = FoodLabels(dish, products.split(',', ';', '\n'))
            val ideas by produceState<List<MealIdea>?>(null, recipes, labels) {
                value = withContext(Dispatchers.Default) { MealIndex(recipes).suggest(labels) }
            }
            val results = ideas
            Text("Propozycje z książki", if (results == null) Modifier else Modifier.anchor(PhotoSection.RESULTS),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (results == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else if (results.isEmpty()) Text("Podaj główny składnik lub nazwę dania. Same przyprawy nie wystarczą.")
            else {
                if (image != null) Text("Zdjęcie może nie pokazać wszystkich składników. Sprawdź przepis i alergeny z dorosłym.")
                results.forEach { idea ->
                    val recipe = idea.recipe
                    Card(onClick = { onOpen(recipe) }, modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            AssetPhoto(recipe.photo(), recipe.title, Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), 256)
                            Column(Modifier.weight(1f)) {
                                Text(recipe.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${recipe.preparationMinutes + recipe.cookingMinutes} min", color = MaterialTheme.colorScheme.primary)
                                if (idea.matched.isNotEmpty()) Text(idea.matched.joinToString(), style = MaterialTheme.typography.bodyMedium)
                            }
                            Glyph(Mark.Next)
                        }
                    }
                }
            }
        }
        if (!configured) {
            TextButton(onClick = onSettings, enabled = !locked) { Text("Ustawienia OpenAI dla dorosłych") }
        }
        Spacer(Modifier.height(24.dp))
    }
}
