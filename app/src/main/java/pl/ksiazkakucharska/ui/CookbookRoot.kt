package pl.ksiazkakucharska.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.launch
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeCatalogFilters
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.matching.canonicalIngredientName
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.data.UserDataRepository
import pl.ksiazkakucharska.data.RecipeRepository
import pl.ksiazkakucharska.data.CookbookBackupCodec
import pl.ksiazkakucharska.data.local.ShoppingItemEntity
import pl.ksiazkakucharska.data.local.ShoppingRecipeSelectionEntity
import pl.ksiazkakucharska.domain.shopping.RecipePortion
import pl.ksiazkakucharska.domain.shopping.calculateShoppingNeeds

private enum class AppScreen(val title: String, val marker: String) {
    HOME("Start", "⌂"), CATALOG("Katalog", "≡"), PANTRY("Spiżarnia", "◉"),
    SHOPPING("Zakupy", "✓"), SETTINGS("Ustawienia", "⚙"),
    MATCHES("Gotuj ze składników", "＋"), FAVORITES("Ulubione", "♥"),
    MY_RECIPES("Moje przepisy", "✎"), DETAILS("Przepis", ""), COOKING("Gotowanie", ""),
}

private val primaryDestinations = listOf(
    AppScreen.HOME, AppScreen.CATALOG, AppScreen.PANTRY, AppScreen.SHOPPING, AppScreen.SETTINGS,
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
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    var catalogFilters by remember { mutableStateOf(RecipeCatalogFilters()) }
    var selectedRecipeId by remember { mutableStateOf<String?>(null) }
    var selectedVariantId by remember { mutableStateOf<String?>(null) }
    var backupStatus by remember { mutableStateOf("") }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            backupStatus = runCatching {
                val json = CookbookBackupCodec.encode(recipeRepository.snapshotRecipes(), userData.backupSnapshot())
                requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                "Kopia JSON została zapisana."
            }.getOrElse { "Nie udało się zapisać kopii: ${it.message ?: "błąd pliku"}" }
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            backupStatus = runCatching {
                val json = requireNotNull(context.contentResolver.openInputStream(uri)).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val decoded = CookbookBackupCodec.decode(json)
                decoded.recipes.forEach { recipeRepository.save(it) }
                userData.mergeBackup(decoded.userData)
                "Wczytano ${decoded.recipes.size} przepisów. Dane połączono z obecną bazą."
            }.getOrElse { "Nie udało się wczytać kopii: ${it.message ?: "plik jest nieprawidłowy"}" }
        }
    }
    val favorites by userData.observeFavoriteIds().collectAsState(initial = emptySet())
    val pantry by userData.observePantry().collectAsState(initial = emptyList())
    val storedShopping by userData.observeShoppingItems().collectAsState(initial = emptyList())
    val selectedRecipeRows by userData.observeShoppingRecipeSelections().collectAsState(initial = emptyList())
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
        scope.launch {
            userData.replaceShoppingItems(items.mapIndexed { index, item ->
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
            })
        }
    }

    fun toggleFavorite(recipeId: String) {
        scope.launch {
            if (recipeId in favorites) userData.removeFavorite(recipeId) else userData.addFavorite(recipeId)
        }
    }
    val selectedRecipe = recipes.firstOrNull { it.id == selectedRecipeId }
    val selectedVariant = selectedRecipe?.preparationVariants?.firstOrNull { it.id == selectedVariantId }
        ?: selectedRecipe?.preparationVariants?.firstOrNull()

    fun openRecipe(recipe: Recipe) {
        selectedRecipeId = recipe.id
        selectedVariantId = recipe.preparationVariants.firstOrNull()?.id
        screen = if (wide) AppScreen.CATALOG else AppScreen.DETAILS
    }

    fun addRecipeToShopping(recipe: Recipe, targetServings: Int) {
        val portions = (selectedRecipeRows.filterNot { it.recipeId == recipe.id }
            .mapNotNull { row -> recipes.firstOrNull { it.id == row.recipeId }?.let { RecipePortion(it, row.servings) } } +
            RecipePortion(recipe, targetServings))
        val needs = calculateShoppingNeeds(portions, pantry)
        val preserved = shopping.filter { it.isManual || it.manuallyEdited }
        val generated = needs.map { need ->
            ShoppingLine(
                id = "recipe-${need.canonicalName}-${need.unit.name}",
                name = need.displayName,
                quantity = need.quantity,
                unit = need.unit.name,
                origin = need.recipeTitles.joinToString(", "),
            )
        }
        persistShopping(preserved + generated)
        scope.launch {
            userData.replaceShoppingRecipeSelections(portions.mapIndexed { index, portion ->
                ShoppingRecipeSelectionEntity(portion.recipe.id, portion.servings, index)
            })
        }
        screen = AppScreen.SHOPPING
    }

    val title = when (screen) {
        AppScreen.DETAILS, AppScreen.COOKING -> screen.title
        else -> screen.title
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (screen !in primaryDestinations) IconButton(onClick = { screen = when (screen) {
                        AppScreen.COOKING -> if (wide) AppScreen.CATALOG else AppScreen.DETAILS
                        AppScreen.DETAILS -> AppScreen.CATALOG
                        AppScreen.MY_RECIPES -> AppScreen.SETTINGS
                        else -> AppScreen.HOME
                    } }) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
                },
            )
        },
        bottomBar = {
            if (!wide && screen in primaryDestinations) {
                NavigationBar {
                    primaryDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = screen == destination,
                            onClick = { screen = destination },
                            icon = { Text(destination.marker) },
                            label = { Text(destination.title) },
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Start) {
                if (wide && screen !in setOf(AppScreen.DETAILS, AppScreen.COOKING, AppScreen.MY_RECIPES)) {
                    NavigationRail {
                        primaryDestinations.forEach { destination ->
                            NavigationRailItem(
                                selected = screen == destination,
                                onClick = { screen = destination },
                                icon = { Text(destination.marker) },
                                label = { Text(destination.title) },
                            )
                        }
                        NavigationRailItem(
                            selected = screen == AppScreen.MATCHES,
                            onClick = { screen = AppScreen.MATCHES },
                            icon = { Text(AppScreen.MATCHES.marker) },
                            label = { Text("Dopasuj") },
                        )
                    }
                }

                if (wide && screen in setOf(AppScreen.CATALOG, AppScreen.FAVORITES)) {
                    CatalogScreen(
                        recipes = recipes,
                        filters = catalogFilters,
                        onFiltersChange = { catalogFilters = it },
                        showFavoritesOnly = screen == AppScreen.FAVORITES,
                        favorites = favorites,
                        selectedId = selectedRecipeId,
                        onOpen = ::openRecipe,
                        onFavorite = { id -> toggleFavorite(id) },
                        modifier = Modifier.width(400.dp).fillMaxHeight().padding(16.dp),
                    )
                    selectedRecipe?.let { recipe ->
                        RecipeDetailsScreen(
                            recipe = recipe,
                            selectedVariant = selectedVariant,
                            onSelectVariant = { selectedVariantId = it },
                            favorite = recipe.id in favorites,
                            onFavorite = { toggleFavorite(recipe.id) },
                            onCook = { screen = AppScreen.COOKING },
                            onAddShopping = { servings -> addRecipeToShopping(recipe, servings) },
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 24.dp, vertical = 16.dp),
                        )
                    } ?: EmptyDetailPane(Modifier.weight(1f).fillMaxHeight())
                } else {
                    when (screen) {
                        AppScreen.HOME -> HomeScreen(
                            recipeCount = recipes.size,
                            onBrowse = { screen = AppScreen.CATALOG },
                            onCategory = { category -> catalogFilters = catalogFilters.copy(category = category); screen = AppScreen.CATALOG },
                            onMatches = { screen = AppScreen.MATCHES },
                            onFavorites = { screen = AppScreen.FAVORITES },
                        )
                        AppScreen.CATALOG, AppScreen.FAVORITES -> CatalogScreen(
                            recipes = recipes,
                            filters = catalogFilters,
                            onFiltersChange = { catalogFilters = it },
                            showFavoritesOnly = screen == AppScreen.FAVORITES,
                            favorites = favorites,
                            selectedId = selectedRecipeId,
                            onOpen = ::openRecipe,
                            onFavorite = { id -> toggleFavorite(id) },
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 48.dp else 16.dp, vertical = 12.dp),
                        )
                        AppScreen.PANTRY -> PantryScreen(
                            pantry = pantry,
                            onAdd = { scope.launch { userData.savePantry(it) } },
                            onRemove = { id -> scope.launch { userData.removePantry(id) } },
                            onMatches = { screen = AppScreen.MATCHES },
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                        )
                        AppScreen.MATCHES -> MatchScreen(
                            recipes = recipes,
                            pantry = pantry,
                            onOpen = ::openRecipe,
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                        )
                        AppScreen.SHOPPING -> ShoppingScreen(
                            items = shopping,
                            onItemsChange = { updated -> persistShopping(updated) },
                            onCopy = { copyToClipboard(context, shoppingText(shopping)) },
                            onEmail = { sendShoppingEmail(context, shoppingText(shopping)) },
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 16.dp),
                        )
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
                            onSave = { recipe -> scope.launch { recipeRepository.save(recipe) } },
                            onDelete = { id -> scope.launch { recipeRepository.delete(id) } },
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(20.dp),
                        )
                        AppScreen.DETAILS -> selectedRecipe?.let { recipe ->
                            RecipeDetailsScreen(
                                recipe = recipe,
                                selectedVariant = selectedVariant,
                                onSelectVariant = { selectedVariantId = it },
                                favorite = recipe.id in favorites,
                                onFavorite = { toggleFavorite(recipe.id) },
                                onCook = { screen = AppScreen.COOKING },
                                onAddShopping = { servings -> addRecipeToShopping(recipe, servings) },
                                modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 12.dp),
                            )
                        }
                        AppScreen.COOKING -> if (selectedRecipe != null && selectedVariant != null) {
                            CookingScreen(
                                recipe = selectedRecipe,
                                variant = selectedVariant,
                                onExit = { screen = if (wide) AppScreen.CATALOG else AppScreen.DETAILS },
                                modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) 64.dp else 18.dp, vertical = 12.dp),
                            )
                        }
                    }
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

private fun unitLabel(unitName: String): String = when (unitName) {
    "GRAM" -> "g"; "KILOGRAM" -> "kg"; "MILLILITER" -> "ml"; "LITER" -> "l"
    "TEASPOON" -> "łyżeczka"; "TABLESPOON" -> "łyżka"; "PIECE" -> "szt."; "PINCH" -> "szczypta"
    else -> unitName.lowercase()
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Lista zakupów", text))
}

private fun sendShoppingEmail(context: Context, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_SUBJECT, "Lista zakupów")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Wybierz aplikację pocztową"))
    } catch (_: ActivityNotFoundException) {
        copyToClipboard(context, body)
    }
}
