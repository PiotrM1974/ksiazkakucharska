package pl.ksiazkakucharska.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.variantFor
import pl.ksiazkakucharska.domain.matching.canonicalIngredientName
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.data.UserDataRepository
import pl.ksiazkakucharska.data.RecipeRepository
import pl.ksiazkakucharska.data.CookbookCoordinator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.data.local.ShoppingItemEntity

@Composable
internal fun windowSizeDp(): androidx.compose.ui.unit.DpSize {
    val size = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    return with(androidx.compose.ui.platform.LocalDensity.current) {
        androidx.compose.ui.unit.DpSize(size.width.toDp(), size.height.toDp())
    }
}

private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024

private enum class AppScreen(val title: String, val marker: Mark = Mark.Book) {
    HOME("Przepisy", Mark.Book), PANTRY("Spiżarnia", Mark.Jar),
    SHOPPING("Zakupy", Mark.Cart), SETTINGS("Ustawienia", Mark.Settings),
    MATCHES("Dopasuj ze spiżarni", Mark.Search), FAVORITES("Ulubione", Mark.Heart),
    PHOTO("Pomysł ze zdjęcia", Mark.Camera),
    MY_RECIPES("Moje przepisy"), DETAILS("Przepis"), COOKING("Gotowanie", Mark.Pot),
}

private val primaryDestinations = listOf(
    AppScreen.HOME, AppScreen.FAVORITES, AppScreen.PANTRY, AppScreen.SHOPPING,
)

internal data class ShoppingLine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: BigDecimal?,
    val unit: String,
    val checked: Boolean = false,
    val origin: String = "Ręcznie dodane",
    val isManual: Boolean = false,
    val manuallyEdited: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CookbookRoot(recipes: List<Recipe>, userData: UserDataRepository, recipeRepository: RecipeRepository) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val size = windowSizeDp()
    val layout = ScreenLayout(size.width.value, size.height.value, configuration.fontScale)
    val wide = layout.wide
    val scope = rememberCoroutineScope()
    val savedPages = rememberSaveableStateHolder()
    val coordinator = remember(recipeRepository) { CookbookCoordinator(recipeRepository) }
    val photoSession = remember { PhotoSession() }
    var selectedServings by rememberSaveable { mutableIntStateOf(1) }
    var timer by rememberSaveable { mutableStateOf<KitchenTimer?>(null) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    fun writeData(action: suspend () -> Unit) {
        scope.launch {
            try { action() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { message = "Nie udało się zapisać zmiany. Sprawdź wolne miejsce i spróbuj ponownie." }
        }
    }
    message?.let { info ->
        AlertDialog(onDismissRequest = { message = null }, text = { Text(info) },
            confirmButton = { TextButton({ message = null }) { Text("Rozumiem") } })
    }
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    androidx.compose.runtime.SideEffect { pl.ksiazkakucharska.update.Updates.page = screen.name }
    var selectedRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedVariantId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailReturnScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var matchServings by rememberSaveable { mutableIntStateOf(2) }
    var matchReturnScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var settingsReturn by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var backupStatus by remember { mutableStateOf("") }
    var pendingImport by remember { mutableStateOf<Pair<String, String>?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun processBackup(task: suspend () -> String) {
        if (busy) return
        busy = true
        scope.launch {
            try { backupStatus = task() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: IllegalArgumentException) { backupStatus = "Przerwano. " + (e.message ?: "Nieprawidłowa kopia.").take(240) }
            catch (_: Exception) { backupStatus = "Nie udało się odczytać lub zapisać kopii. Sprawdź plik i wolne miejsce." }
            finally { busy = false }
        }
    }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) processBackup {
            withContext(Dispatchers.IO) {
                val json = coordinator.exportBackup().toByteArray(Charsets.UTF_8)
                require(json.size <= MAX_BACKUP_BYTES) { "Kopia przekracza 10 MB." }
                checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(json) }
            }
            "Kopia została zapisana."
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) processBackup {
            pendingImport = withContext(Dispatchers.IO) {
                val json = checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                    val bytes = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        require(bytes.size() + count <= MAX_BACKUP_BYTES) { "Kopia przekracza 10 MB." }
                        bytes.write(buffer, 0, count)
                    }
                    bytes.toString("UTF-8")
                }
                json to coordinator.previewBackup(json)
            }
            ""
        }
    }
    if (busy) AlertDialog(onDismissRequest = {}, text = { Text("Przetwarzanie kopii…") }, confirmButton = {})
    pendingImport?.let { (json, summary) ->
        AlertDialog(onDismissRequest = { pendingImport = null },
            title = { Text("Połączyć dane z kopią?") }, text = { Text(summary) },
            dismissButton = { TextButton({ pendingImport = null }) { Text("Anuluj") } },
            confirmButton = { Button({
                pendingImport = null
                processBackup {
                    val count = withContext(Dispatchers.IO) { coordinator.importBackup(json) }
                    "Połączono dane. Liczba wczytanych własnych przepisów: $count."
                }
            }) { Text("Importuj") } })
    }
    val favorites by remember(userData) { userData.observeFavoriteIds() }.collectAsState(initial = emptySet())
    val pantryState = remember(userData) { userData.observePantry() }.collectAsState(initial = null)
    val pantry = pantryState.value.orEmpty()
    var pantryDraft by rememberSaveable { mutableStateOf(PantryDraft()) }
    var pantryBusy by remember { mutableStateOf(false) }
    val undoHost = remember { SnackbarHostState() }

    fun showMatches() {
        if (screen != AppScreen.PANTRY) return
        savedPages.removeState("matches")
        matchReturnScreen = AppScreen.PANTRY
        screen = AppScreen.MATCHES
    }

    suspend fun awaitPantry(ready: (List<PantryStock>) -> Boolean) {
        checkNotNull(withTimeoutOrNull(5_000) {
            snapshotFlow { pantryState.value }.first { rows -> rows != null && ready(rows) }
        })
    }

    fun saveStock(item: PantryStock, matchAfterSave: Boolean) {
        val current = pantryState.value ?: return
        if (pantryBusy || item.existingSupply(current) != null || item != pantryDraft.stock()) return
        pantryBusy = true
        val saved = item.copy(id = item.id ?: UUID.randomUUID().toString())
        writeData {
            try {
                userData.savePantry(saved)
                // Room publishes the new list after committing the transaction.
                awaitPantry { saved in it }
                pantryDraft = PantryDraft()
                if (matchAfterSave) showMatches()
            } finally {
                pantryBusy = false
            }
        }
    }

    fun removeStock(item: PantryStock) {
        val id = item.id ?: return
        if (pantryBusy) return
        val originalIds = pantryState.value.orEmpty().mapTo(mutableSetOf()) { it.id }
        pantryBusy = true
        writeData {
            try {
                userData.removePantry(id)
                awaitPantry { rows -> rows.none { it.id == id } }
            } finally {
                pantryBusy = false
            }
            if (screen != AppScreen.PANTRY) return@writeData
            val result = undoHost.showSnackbar("Usunięto ze spiżarni: ${item.name}", "Cofnij",
                withDismissAction = true, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                snapshotFlow { pantryBusy }.first { !it }
                val current = pantryState.value.orEmpty()
                if (current.any { it.id == id } || item.existingSupply(current.filterNot { it.id in originalIds }) != null) {
                    message = "Ten produkt jest już w spiżarni. Sprawdź jego ilość."
                } else {
                    pantryBusy = true
                    try {
                        userData.savePantry(item)
                        awaitPantry { item in it }
                    } finally {
                        pantryBusy = false
                    }
                }
            }
        }
    }
    val storedShopping by remember(userData) { userData.observeShoppingItems() }.collectAsState(initial = emptyList())
    val selectedRecipeRows by remember(userData) { userData.observeShoppingRecipeSelections() }.collectAsState(initial = emptyList())
    val shopping = storedShopping.mapNotNull { item ->
        ShoppingLine(
            id = item.id,
            name = item.displayName,
            quantity = item.quantity?.toBigDecimalOrNull(),
            unit = item.unit,
            checked = item.checked,
            origin = item.origin,
            isManual = item.isManual,
            manuallyEdited = item.manuallyEdited,
        )
    }

    fun persistShopping(items: List<ShoppingLine>) {
        val before = storedShopping
        writeData {
            val rows = items.mapIndexed { index, item ->
                ShoppingItemEntity(
                    id = item.id,
                    displayName = item.name,
                    canonicalName = canonicalIngredientName(item.name),
                    quantity = item.quantity?.toPlainString(),
                    unit = item.unit,
                    checked = item.checked,
                    isManual = item.isManual,
                    manuallyEdited = item.manuallyEdited,
                    origin = item.origin,
                    displayOrder = index,
                )
            }
            coordinator.updateShoppingItems(before, rows)
        }
    }

    fun toggleFavorite(recipeId: String) {
        writeData {
            if (recipeId in favorites) userData.removeFavorite(recipeId) else userData.addFavorite(recipeId)
        }
    }
    val selectedRecipe = recipes.firstOrNull { it.id == selectedRecipeId }
    val selectedVariant = selectedRecipe?.preparationVariants?.firstOrNull { it.id == selectedVariantId }
        ?: selectedRecipe?.preparationVariants?.firstOrNull()

    fun navigateBack() {
        when (screen) {
            AppScreen.COOKING -> if (timer != null) confirmExit = true else screen = AppScreen.DETAILS
            AppScreen.DETAILS -> {
                savedPages.removeState("detail-${selectedRecipeId}")
                screen = detailReturnScreen
                selectedRecipeId = null
                selectedVariantId = null
            }
            AppScreen.MY_RECIPES -> screen = AppScreen.SETTINGS
            AppScreen.MATCHES -> screen = matchReturnScreen
            AppScreen.SETTINGS -> screen = settingsReturn
            AppScreen.PHOTO -> {
                photoSession.clear()
                savedPages.removeState("photo")
                screen = AppScreen.HOME
            }
            else -> screen = AppScreen.HOME
        }
    }

    BackHandler(enabled = screen != AppScreen.HOME) {
        navigateBack()
    }

    fun openRecipe(recipe: Recipe, device: PreparationDevice? = null) {
        selectedServings = if (screen == AppScreen.MATCHES) matchServings else recipe.servings
        detailReturnScreen = screen
        selectedRecipeId = recipe.id
        selectedVariantId = recipe.variantFor(device).id
        screen = AppScreen.DETAILS
    }

    fun addRecipeToShopping(recipe: Recipe, targetServings: Int) {
        writeData {
            coordinator.addRecipeToShopping(recipe.id, targetServings)
            if (screen == AppScreen.DETAILS && selectedRecipeId == recipe.id) {
                if (detailReturnScreen == AppScreen.PHOTO) {
                    photoSession.clear()
                    savedPages.removeState("photo")
                }
                savedPages.removeState("detail-${recipe.id}")
                screen = AppScreen.SHOPPING
            }
        }
    }
    if (confirmExit && timer != null) AlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text("Zatrzymać minutnik i wyjść?") },
        text = { Text("Po wyjściu odliczanie się zakończy.") },
        confirmButton = { Button({ confirmExit = false }) { Text("Gotuj dalej") } },
        dismissButton = { TextButton({ confirmExit = false; timer = null; screen = AppScreen.DETAILS }) { Text("Zatrzymaj i wyjdź") } },
    )

    LaunchedEffect(screen) {
        if (screen != AppScreen.PANTRY) undoHost.currentSnackbarData?.dismiss()
    }
    val mainPage = screen in primaryDestinations
    val title = when {
        screen == AppScreen.HOME && layout.readingWidth < 310 -> "Przepisy"
        screen == AppScreen.HOME || (mainPage && wide) -> "Książka Kucharska"
        else -> screen.title
    }
    Scaffold(
        snackbarHost = { if (screen == AppScreen.PANTRY) SnackbarHost(undoHost) },
        topBar = {
            if (screen != AppScreen.COOKING) TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (mainPage) Glyph(Mark.Pot, Modifier.size(30.dp), MaterialTheme.colorScheme.primary)
                        Text(title, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Serif,
                            fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (wide && mainPage) {
                        primaryDestinations.forEach { destination ->
                            val current = screen == destination
                            Surface(
                                onClick = { screen = destination },
                                shape = RoundedCornerShape(28.dp),
                                color = if (current) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                contentColor = if (current) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            ) {
                                Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Glyph(destination.marker, Modifier.size(21.dp))
                                    Text(destination.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    if (layout.topIcons && mainPage) {
                        primaryDestinations.forEach { destination ->
                            IconButton({ screen = destination }, Modifier.semantics {
                                contentDescription = destination.title
                            }) { Glyph(destination.marker, color = if (screen == destination) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                    if (mainPage && layout.readingWidth >= 975) {
                        TextButton({ settingsReturn = screen; screen = AppScreen.SETTINGS }) {
                            Glyph(Mark.Settings, Modifier.size(22.dp))
                            Text(" Ustawienia")
                        }
                    } else if (mainPage) IconButton({ settingsReturn = screen; screen = AppScreen.SETTINGS }, Modifier.semantics { contentDescription = "Ustawienia" }) { Glyph(Mark.Settings) }
                },
                navigationIcon = {
                    if (!mainPage) IconButton(onClick = { navigateBack() }) {
                        Glyph(Mark.Back, Modifier.semantics { contentDescription = "Wróć" })
                    }
                },
            )
        },
        bottomBar = {
            if (!wide && !layout.topIcons && screen in primaryDestinations) {
                NavigationBar {
                    primaryDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = screen == destination,
                            onClick = { screen = destination },
                            icon = { Glyph(destination.marker) },
                            label = { Text(destination.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            alwaysShowLabel = layout.readingWidth >= 340f,
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { insets ->
        Row(Modifier.fillMaxSize().padding(insets).imePadding()) {
            when (screen) {
                AppScreen.HOME, AppScreen.FAVORITES -> savedPages.SaveableStateProvider(screen.name) {
                    CatalogScreen(
                        recipes = recipes,
                        showFavoritesOnly = screen == AppScreen.FAVORITES,
                        favorites = favorites,
                        onOpen = ::openRecipe,
                        onFavorite = ::toggleFavorite,
                        onMatches = { matchReturnScreen = screen; screen = AppScreen.MATCHES },
                        onPhoto = { screen = AppScreen.PHOTO },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                AppScreen.PANTRY -> PantryScreen(
                    pantry = pantry,
                    draft = pantryDraft,
                    onDraft = { pantryDraft = it },
                    busy = pantryBusy || pantryState.value == null,
                    onSave = ::saveStock,
                    onRemove = ::removeStock,
                    onMatches = ::showMatches,
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                )
                AppScreen.MATCHES -> savedPages.SaveableStateProvider("matches") {
                    MatchScreen(
                        recipes = recipes,
                        pantry = pantry,
                        targetServings = matchServings,
                        onServings = { matchServings = it },
                        onPantry = { screen = AppScreen.PANTRY },
                        onOpen = { openRecipe(it) },
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                    )
                }
                AppScreen.SHOPPING -> ShoppingScreen(
                    items = shopping,
                    hasSelections = selectedRecipeRows.isNotEmpty(),
                    onClear = { writeData { userData.clearShoppingList() } },
                    onItemsChange = { updated -> persistShopping(updated) },
                    onCopy = { copyToClipboard(context, shoppingText(shopping)) },
                    onEmail = { sendShoppingEmail(context, shoppingText(shopping)) },
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                )
                AppScreen.PHOTO -> savedPages.SaveableStateProvider("photo") {
                    PhotoIdeaScreen(
                        session = photoSession,
                        recipes = recipes,
                        onOpen = { openRecipe(it) },
                        onSettings = { settingsReturn = AppScreen.PHOTO; screen = AppScreen.SETTINGS },
                        modifier = Modifier.fillMaxSize().padding(horizontal = if (wide) 72.dp else 18.dp, vertical = 12.dp),
                    )
                }
                AppScreen.SETTINGS -> SettingsScreen(
                    onMyRecipes = { screen = AppScreen.MY_RECIPES },
                    onExportBackup = { exportBackup.launch("ksiazkakucharska-kopia.json") },
                    onImportBackup = { importBackup.launch(arrayOf("application/json", "text/json")) },
                    backupStatus = backupStatus,
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                )
                AppScreen.MY_RECIPES -> MyRecipesScreen(
                    recipes = recipes.filter { it.isUserCreated },
                    onBack = { screen = AppScreen.SETTINGS },
                    onSave = { recipe -> recipeRepository.save(recipe) },
                    onDelete = { id -> writeData { recipeRepository.delete(id) } },
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(20.dp),
                )
                AppScreen.DETAILS -> selectedRecipe?.let { recipe -> savedPages.SaveableStateProvider("detail-${recipe.id}") {
                    RecipeDetailsScreen(
                        recipe = recipe,
                        servingCount = selectedServings,
                        onServings = { selectedServings = it },
                        selectedVariant = selectedVariant,
                        onSelectVariant = { selectedVariantId = it },
                        favorite = recipe.id in favorites,
                        onFavorite = { toggleFavorite(recipe.id) },
                        onCook = { screen = AppScreen.COOKING },
                        onAddShopping = { servings -> addRecipeToShopping(recipe, servings) },
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 24.dp else 18.dp, vertical = if (wide) 8.dp else 12.dp),
                    )
                } }
                AppScreen.COOKING -> if (selectedRecipe != null && selectedVariant != null) {
                    CookingScreen(
                        recipe = selectedRecipe,
                        variant = selectedVariant,
                        servings = selectedServings,
                        timer = timer,
                        setTimer = { timer = it; confirmExit = false },
                        onExit = ::navigateBack,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private fun shoppingText(items: List<ShoppingLine>): String = buildString {
    val dishes = items.flatMap { it.origin.split(",").map { title -> title.trim() } }
        .filter { it.isNotBlank() && it != "Ręcznie dodane" }.distinct()
    appendLine(if (dishes.isEmpty()) "Lista zakupów" else "Zakupy na: ${dishes.joinToString(", ")}")
    items.forEach { item ->
        val amount = item.quantity?.stripTrailingZeros()?.toPlainString()?.let { "$it ${unitLabel(item.unit)}" } ?: ""
        appendLine("[${if (item.checked) "x" else " "}] ${item.name}${if (amount.isBlank()) "" else " — $amount"}")
    }
}

internal fun unitLabel(unitName: String): String =
    IngredientUnit.entries.firstOrNull { it.name == unitName }?.label ?: unitName

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Lista zakupów", text))
}

private fun sendShoppingEmail(context: Context, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
        putExtra(Intent.EXTRA_SUBJECT, "Lista zakupów")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Wybierz aplikację pocztową"))
    } catch (_: ActivityNotFoundException) {
        copyToClipboard(context, body)
    }
}
