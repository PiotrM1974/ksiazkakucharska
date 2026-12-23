package pl.ksiazkakucharska.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import pl.ksiazkakucharska.domain.catalog.parseIngredientUnit
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import java.util.UUID
import pl.ksiazkakucharska.domain.catalog.MediaUsageStatus
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.Recipe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import pl.ksiazkakucharska.domain.nutrition.proteinPerServing
import pl.ksiazkakucharska.domain.nutrition.macrosPerServing
import pl.ksiazkakucharska.domain.nutrition.weightedEnergy
import pl.ksiazkakucharska.domain.nutrition.ServingMacros
import pl.ksiazkakucharska.domain.catalog.DailyGoal
import pl.ksiazkakucharska.domain.catalog.EnergyFilter
import pl.ksiazkakucharska.domain.catalog.ProteinFilter
import pl.ksiazkakucharska.domain.catalog.RecipeCatalogFilters
import pl.ksiazkakucharska.domain.catalog.RecipeCategory
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.catalog.CatalogIndex
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import pl.ksiazkakucharska.domain.matching.MatchTier
import pl.ksiazkakucharska.domain.matching.MissingReason
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.RecipeMatch
import pl.ksiazkakucharska.domain.matching.rankedMatches
import pl.ksiazkakucharska.domain.nutrition.estimateCalories
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
internal fun CatalogScreen(
    recipes: List<Recipe>,
    showFavoritesOnly: Boolean,
    favorites: Set<String>,
    onOpen: (Recipe, PreparationDevice?) -> Unit,
    onFavorite: (String) -> Unit,
    onMatches: () -> Unit,
    onPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable { mutableStateOf(RecipeCatalogFilters()) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val state = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val collection = remember(recipes, favorites, showFavoritesOnly) {
        val picks = listOf("japanese-souffle-pancakes-01", "italian-spaghetti-carbonara-01", "greek-salad",
            "japanese-cheats-ramen-01", "italian-tiramisu-classic-01", "italian-tomato-bruschetta-01",
            "bbc-real-tomato-soup", "italian-pizza-margherita-01")
        recipes.filter { !showFavoritesOnly || it.id in favorites }.sortedBy { recipe ->
            picks.indexOf(recipe.id).takeIf { it >= 0 } ?: picks.size
        }
    }
    val index = remember(collection) { CatalogIndex(collection) }
    LaunchedEffect(index) { withContext(Dispatchers.Default) { index.prepareNutrition() } }
    val results = remember(index, filters, search) { index.find(filters, search) }
    val active = filters != RecipeCatalogFilters() || search.isNotBlank()
    fun update(next: RecipeCatalogFilters) {
        filters = next
        scope.launch { state.scrollToItem(0) }
    }
    if (showFilters) {
        FilterDialog(index, filters, search, { showFilters = false }) {
            update(it)
            showFilters = false
        }
    }
    BoxWithConstraints(modifier) {
        val layout = ScreenLayout(maxWidth.value, maxHeight.value, LocalConfiguration.current.fontScale)
        val compact = layout.readingWidth < 560
        val roomy = layout.readingWidth >= 875
        val columns = layout.columns
        LazyVerticalGrid(GridCells.Fixed(columns), state = state, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (compact) 16.dp else 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item(key = "catalog-controls", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(if (roomy) 7.dp else 12.dp)) {
                    if (!showFavoritesOnly && !active && !focused && layout.height >= 360f && layout.readingWidth >= 270) {
                        Feature(recipes) { onOpen(it, null) }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = search, onValueChange = { search = it; update(filters) },
                            modifier = Modifier.weight(1f).onFocusChanged { focused = it.hasFocus },
                            placeholder = { Text(if (compact) "Szukaj" else "Szukaj dania lub składnika") },
                            leadingIcon = { Glyph(Mark.Search, color = MaterialTheme.colorScheme.primary) },
                            trailingIcon = if (search.isEmpty()) null else ({
                                IconButton({ search = ""; update(filters) }) { Glyph(Mark.Close, Modifier.semantics { contentDescription = "Wyczyść wyszukiwanie" }) }
                            }),
                            singleLine = true, shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
                        )
                        if (layout.readingWidth < 340) {
                            FilledIconButton({ focus.clearFocus(); showFilters = true },
                                Modifier.size(52.dp).semantics { contentDescription = "Filtry" }) { Glyph(Mark.Filter) }
                        } else Button({ focus.clearFocus(); showFilters = true }, Modifier.heightIn(min = 54.dp),
                            shape = RoundedCornerShape(18.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                            Glyph(Mark.Filter, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Filtry", fontWeight = FontWeight.Bold)
                        }
                        if (roomy && !showFavoritesOnly) {
                            FilledTonalButton(onPhoto, Modifier.heightIn(min = 54.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFFFFE9AE), contentColor = Color(0xFF492F0D))) {
                                Glyph(Mark.Camera); Spacer(Modifier.width(8.dp)); Text("Ze zdjęcia")
                            }
                            FilledTonalButton(onMatches, Modifier.heightIn(min = 54.dp)) {
                                Glyph(Mark.Jar); Spacer(Modifier.width(8.dp)); Text("Dopasuj")
                            }
                        }
                    }
                    if (!showFavoritesOnly && !roomy && !focused) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = if (layout.readingWidth < 320) 1 else 2) {
                            FilledTonalButton(onPhoto, Modifier.weight(1f).heightIn(min = 50.dp), contentPadding = PaddingValues(8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFFFFE9AE), contentColor = Color(0xFF492F0D))) {
                                Glyph(Mark.Camera)
                                Spacer(Modifier.width(8.dp))
                                Text(if (compact) "Ze zdjęcia" else "Pomysł ze zdjęcia", fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(onMatches, Modifier.weight(1f).heightIn(min = 50.dp), contentPadding = PaddingValues(8.dp)) {
                                Glyph(Mark.Jar)
                                Spacer(Modifier.width(8.dp))
                                Text(if (compact) "Dopasuj" else "Dopasuj ze spiżarni", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val categoryScroll = rememberScrollState()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                      Row(Modifier.weight(1f).horizontalScroll(categoryScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val categories = listOf(null) + index.categories
                        categories.forEach { category ->
                            val current = filters.category == category
                            val icon = when (category) {
                                RecipeCategory.BREAKFAST -> Mark.Sun
                                RecipeCategory.SUPPER -> Mark.Moon
                                RecipeCategory.SNACK -> Mark.Skewer
                                RecipeCategory.SOUP -> Mark.Bowl
                                RecipeCategory.DESSERT, RecipeCategory.BAKING -> Mark.Cake
                                RecipeCategory.SALAD -> Mark.Leaf
                                RecipeCategory.MAIN -> Mark.Pot
                                else -> null
                            }
                            Surface(onClick = { focus.clearFocus(); update(filters.copy(category = category)) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (current) Color.White else MaterialTheme.colorScheme.onSurface) {
                                Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    if (icon != null) Glyph(icon, Modifier.size(21.dp), if (current) Color.White else MaterialTheme.colorScheme.primary)
                                    Text(category?.label ?: "Wszystkie", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                      }
                      if (categoryScroll.canScrollForward || categoryScroll.canScrollBackward) {
                        val forward = categoryScroll.canScrollForward
                        IconButton({ scope.launch { categoryScroll.animateScrollTo(if (forward) categoryScroll.maxValue else 0) } },
                            Modifier.semantics { contentDescription = if (forward) "Więcej kategorii" else "Pierwsze kategorie" }) {
                            Glyph(if (forward) Mark.Next else Mark.Back)
                        }
                      }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val summary = (filters.cuisines.map { it.label } + listOfNotNull(filters.category?.label, filters.device?.label, filters.maximumMinutes?.let { "do $it min" }, filters.protein?.label, filters.energy?.label, filters.dailyGoal?.let { "${it.kcal} kcal dziennie · do ${it.mealLimit} kcal na posiłek" })).joinToString(" · ")
                        Text((summary.ifEmpty { if (showFavoritesOnly) "Ulubione" else if (active) "Wyniki" else "Co dziś gotujemy?" }) + " (${results.size})",
                            Modifier.weight(1f), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        if (active) TextButton({ focus.clearFocus(); search = ""; update(RecipeCatalogFilters()) }) { Text("Wyczyść") }
                    }
                }
            }
            if (results.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyCard(if (showFavoritesOnly && favorites.isEmpty()) "Nie masz jeszcze ulubionych" else "Nie znaleziono dań",
                    if (showFavoritesOnly && favorites.isEmpty()) "Dotknij serca przy przepisie, żeby go tu zapisać." else "Zmień filtry lub wpisz inną nazwę.")
            }
            items(results, key = { it.id }) { recipe ->
                RecipeCard(recipe, recipe.id in favorites, filters.protein != null, { focus.clearFocus(); onOpen(recipe, filters.device) }, { onFavorite(recipe.id) })
            }
        }
        val scrolled by remember(state) { androidx.compose.runtime.derivedStateOf { state.firstVisibleItemIndex > 0 } }
        if (scrolled) {
            SmallFloatingActionButton(onClick = { scope.launch { state.animateScrollToItem(0) } },
                modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp).size(52.dp),
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White) {
                Glyph(Mark.Search, Modifier.semantics { contentDescription = "Wróć do wyszukiwania i filtrów" })
            }
        }
    }
}

@Composable
private fun FilterDialog(index: CatalogIndex, current: RecipeCatalogFilters, search: String, onClose: () -> Unit, onApply: (RecipeCatalogFilters) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(current) }
    val total = remember(index, draft, search) { index.find(draft, search).size }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(8.dp).widthIn(max = 920.dp).fillMaxWidth().heightIn(max = 740.dp),
            color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Filtry", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                    IconButton(onClose) { Glyph(Mark.Close, Modifier.semantics { contentDescription = "Anuluj zmiany" }) }
                }
                val scroll = rememberScrollState()
                val scope = rememberCoroutineScope()
                Column(Modifier.weight(1f, fill = false).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val count = remember(draft, search, index) {
                        { filter: RecipeCatalogFilters -> index.find(filter, search).size }
                    }
                    FilterGroup("Ile masz czasu?", listOf(15, 30, 45, 60).map { Triple(it, "$it min", count(draft.copy(maximumMinutes = it))) }, setOfNotNull(draft.maximumMinutes)) { minutes ->
                        draft = draft.copy(maximumMinutes = minutes.takeUnless { draft.maximumMinutes == it })
                    }
                    FilterGroup("Białko w porcji", ProteinFilter.entries.map { Triple(it, it.label, count(draft.copy(protein = it))) }, setOfNotNull(draft.protein)) { protein ->
                        draft = draft.copy(protein = protein.takeUnless { draft.protein == it })
                    }
                    Text("W daniach wysokobiałkowych co najmniej 20% energii pochodzi z białka. Dla „Źródła białka” próg wynosi 12%. Szacunki obejmują rozpoznane składniki.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterGroup("Cel dzienny · 3 posiłki", DailyGoal.entries.map {
                        Triple(it, "${it.kcal} kcal", count(draft.copy(dailyGoal = it)))
                    }, setOfNotNull(draft.dailyGoal)) { goal ->
                        draft = draft.copy(dailyGoal = goal.takeUnless { draft.dailyGoal == it })
                    }
                    Text(draft.dailyGoal?.let { "Do ${it.mealLimit} kcal na posiłek. Najbliższe limitowi dania są na początku listy." }
                        ?: "Każdy posiłek ma do jednej trzeciej dziennego limitu.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterGroup("Kalorie na porcję", EnergyFilter.entries.map { Triple(it, it.label, count(draft.copy(energy = it))) }, setOfNotNull(draft.energy)) { energy ->
                        draft = draft.copy(energy = energy.takeUnless { draft.energy == it })
                    }
                    FilterGroup("Urządzenie", index.devices.map { Triple(it, it.label, count(draft.copy(device = it))) }, setOfNotNull(draft.device)) { device ->
                        draft = draft.copy(device = device.takeUnless { draft.device == it })
                    }
                    FilterGroup("Kuchnia", index.cuisines.map { Triple(it, it.label, count(draft.copy(cuisines = setOf(it)))) }, draft.cuisines) { cuisine ->
                        draft = draft.copy(cuisines = if (cuisine in draft.cuisines) draft.cuisines - cuisine else draft.cuisines + cuisine)
                    }
                    FilterGroup("Rodzaj dania", index.categories.map { Triple(it, it.label, count(draft.copy(category = it))) }, setOfNotNull(draft.category)) { category ->
                        draft = draft.copy(category = category.takeUnless { draft.category == it })
                    }
                }
                HorizontalDivider()
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton({ draft = RecipeCatalogFilters() }) { Text("Wyczyść") }
                    if (scroll.canScrollForward) TextButton({
                        scope.launch { scroll.animateScrollTo((scroll.value + scroll.viewportSize * 4 / 5).coerceAtMost(scroll.maxValue)) }
                    }, Modifier.semantics { contentDescription = "Pokaż dalsze filtry" }) {
                        Text(if (windowSizeDp().width < 490.dp) "↓" else "Więcej ↓")
                    }
                    val small = windowSizeDp().width.value < 460 * LocalConfiguration.current.fontScale
                    Button({ onApply(draft) }, Modifier.weight(1f).heightIn(min = 50.dp), enabled = total > 0,
                        contentPadding = PaddingValues(horizontal = 8.dp)) { Text(if (small) "Pokaż ($total)" else "Pokaż wyniki ($total)") }
                }
            }
        }
    }
}

@Composable
private fun <T> FilterGroup(title: String, entries: List<Triple<T, String, Int>>, selected: Set<T>, onToggle: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEach { (value, label, count) ->
                FilterChip(selected = value in selected, onClick = { onToggle(value) }, enabled = count > 0 || value in selected, label = { Text("$label ($count)", fontSize = 15.sp) },
                    modifier = Modifier.heightIn(min = 48.dp), leadingIcon = if (value in selected) ({ Glyph(Mark.Check, Modifier.size(16.dp)) }) else null)
            }
        }
    }
}

@Composable
private fun RecipeCard(recipe: Recipe, favorite: Boolean, showProtein: Boolean, onOpen: () -> Unit, onFavorite: () -> Unit) {
    Card(
        onClick = onOpen, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
    ) {
        Box {
            AssetPhoto(recipe.photo(), recipe.title, Modifier.fillMaxWidth().height(if (windowSizeDp().width >= 840.dp) 129.dp else 164.dp))
            FavoriteToggle(favorite, onFavorite, Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(recipe.cuisines.joinToString { it.label } + " · " + recipe.category.label,
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(recipe.title, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Glyph(Mark.Clock, Modifier.size(16.dp))
                Text(recipe.timeLabel(), style = MaterialTheme.typography.bodyMedium)
                Text("· " + recipe.preparationVariants.map { it.device.label }.distinct().joinToString(), style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(remember(recipe, showProtein) {
                val protein = if (showProtein) recipe.proteinLabel() else null
                listOfNotNull(calorieLabel(recipe), protein).joinToString(" · ")
            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            if (recipe.photo() == null) Text("Brak zdjęcia", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun Recipe.proteinLabel(): String? = proteinPerServing()?.takeIf { it >= 0.5 }?.let {
    "≈ ${it.roundToInt()} g białka"
}

@Composable
private fun MacroPanel(macros: ServingMacros, kcal: Int?) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Makroskładniki na porcję", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Białko" to macros.protein, "Tłuszcz" to macros.fat, "Węglowodany" to macros.carbs).forEach { (name, grams) ->
                    Column {
                        Text(name, style = MaterialTheme.typography.bodySmall)
                        val value = (grams * 10).roundToInt() / 10.0
                        Text("${value.toString().replace('.', ',')} g", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            val note = buildString {
                append("Szacunek bez błonnika i opcjonalnych dodatków.")
                if (macros.sourceProtein) append(" Białko według źródła.")
                if (macros.missing > 0) append(" Pominięte składniki z podaną ilością – ${macros.missing}.")
                if (kcal != null && kotlin.math.abs(macros.energy - kcal) > kcal * 0.2) {
                    append(" Z makroskładników wynika ok. ${macros.energy} kcal. Katalog przyjmuje inne wartości dla porcji.")
                }
            }
            Text(note, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val sourceEnergy = Regex("""(\d+)\s*kcal\s*/\s*100\s*g\b""", RegexOption.IGNORE_CASE)

internal fun energyPer100g(basis: String?): String? =
    sourceEnergy.find(basis.orEmpty())?.groupValues?.get(1)?.let { "$it kcal / 100 g" }

internal fun yolkHint(name: String, scaled: BigDecimal?): String =
    when {
        scaled?.remainder(BigDecimal.ONE)?.compareTo(BigDecimal("0.5")) != 0 -> ""
        name.contains("żółtk", ignoreCase = true) -> " Roztrzep ostatnie żółtko i odmierz połowę."
        name.lowercase() in setOf("jajka", "jaja", "jajko") -> " Roztrzep ostatnie jajko i odmierz połowę."
        else -> ""
    }

internal fun Recipe.timeLabel(): String {
    val total = preparationMinutes + cookingMinutes
    val batch = preparationVariants.any { v -> v.settings.any { it.name == "Kolejna partia" } }
    return if (batch) "$total min · 1 partia" else "$total min"
}

internal fun Recipe.methodLabel(v: PreparationVariant): String =
    if (id != "bonus-airfryer-lemon-drizzle-cake") v.title
    else if (v.temperatureCelsius == 150) "Airfryer · 150°C · 2 partie po 35 min"
    else "Airfryer · 160°C · 1 forma · 60–70 min"

private fun Recipe.cookTime(v: PreparationVariant?): String = when {
    id == "pl50-42" -> "2 × 25 min pieczenia, po jednym blacie"
    id == "bonus-airfryer-lemon-drizzle-cake" && v?.temperatureCelsius == 150 -> "2 × 35 min"
    v?.minimumMinutes == null -> "${v?.totalMinutes ?: cookingMinutes} min"
    v.maximumMinutes == null || v.minimumMinutes == v.maximumMinutes -> "${v.minimumMinutes} min"
    else -> "${v.minimumMinutes}–${v.maximumMinutes} min"
}

@Composable
internal fun RecipeDetailsScreen(
    recipe: Recipe,
    selectedVariant: PreparationVariant?,
    onSelectVariant: (String) -> Unit,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onCook: () -> Unit,
    onAddShopping: (Int) -> Unit,
    servingCount: Int,
    onServings: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var ingredientWeights by rememberSaveable(recipe.id) { mutableStateOf<Map<Int, String>>(hashMapOf()) }
    var ready by rememberSaveable(recipe.id) { mutableStateOf<List<Int>>(arrayListOf()) }
    var weighing by rememberSaveable(recipe.id) { mutableStateOf(false) }
    var more by rememberSaveable(recipe.id) { mutableStateOf(false) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))) {
            AssetPhoto(recipe.photo(), recipe.title, Modifier.fillMaxWidth().height(if (windowSizeDp().width >= 800.dp) 136.dp else 196.dp), 1152)
            FavoriteToggle(favorite, onFavorite, Modifier.align(Alignment.TopEnd).padding(10.dp))
        }
        Text(recipe.title, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text(if (recipe.id == "pl50-42") "Około 190 min łącznie · pieczenie 2 × 25 min · studzenie budyniu 60 min · chłodzenie ciasta 30 min"
            else if (selectedVariant?.settings?.any { it.name == "Kolejna partia" } == true)
                "${recipe.preparationMinutes} min przygotowania · ${recipe.cookTime(selectedVariant)} na partię"
            else "${recipe.preparationMinutes} min przygotowania · ${recipe.cookTime(selectedVariant)} gotowania", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        val calorieRecipe = recipe.copy(
            servings = servingCount,
            ingredients = recipe.ingredients.mapIndexed { index, ingredient ->
                val enteredWeight = ingredientWeights[index]?.replace(',', '.')?.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
                val scaledAmount = scaleIngredientQuantity(ingredient.quantity, servingCount, recipe.servings)
                ingredient.copy(
                    quantity = if (enteredWeight != null && ingredient.unit == IngredientUnit.PIECE) enteredWeight.multiply(scaledAmount ?: BigDecimal.ONE) else enteredWeight ?: scaledAmount,
                    unit = if (enteredWeight != null) IngredientUnit.GRAM else ingredient.unit,
                )
            },
        )
        val calorieEstimate = estimateCalories(calorieRecipe)
        val hasManualWeight = ingredientWeights.values.any { it.replace(',', '.').toBigDecimalOrNull()?.let { value -> value > BigDecimal.ZERO } == true }
        val sourceKcalFallback = recipe.sourceKcalPerServing.takeIf { !hasManualWeight }
        val macros = remember(recipe, servingCount, ingredientWeights) {
            val weights = ingredientWeights.mapNotNull { (index, value) ->
                value.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }?.let { index to it }
            }.toMap()
            recipe.macrosPerServing(servingCount, weights)
        }
        val manualEnergy = if (hasManualWeight) recipe.weightedEnergy(macros) else null
        val displayedKcalPerServing = calorieEstimate.kcalPerServing ?: manualEnergy ?: sourceKcalFallback
        val hasPieceWeight = recipe.ingredients.mapIndexed { index, ingredient ->
            ingredient.unit == IngredientUnit.PIECE && ingredientWeights[index]?.replace(',', '.')?.toBigDecimalOrNull()?.let { it > BigDecimal.ZERO } == true
        }.any { it }
        val containsPoultry = recipe.ingredients.any { it.name.contains("kurczak", true) || it.name.contains("drób", true) }
        Text(
            displayedKcalPerServing?.let { "≈ $it kcal / porcję · ≈ ${it * servingCount} kcal łącznie" } ?: energyPer100g(recipe.calorieBasis)?.let { "$it · Zważ gotową porcję, aby obliczyć jej wartość." } ?: "Brak danych do oszacowania kalorii",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        if (hasManualWeight && calorieEstimate.kcalPerServing == null) {
            val explanation = when {
                manualEnergy != null -> "Szacunek z makroskładników po zmianie masy."
                recipe.ingredients.any { it.preparation == "do głębokiego smażenia" } ->
                    "Ilość oleju wchłoniętego podczas smażenia jest nieznana."
                else -> (macros?.let { "Suma częściowa na porcję ≈ ${it.energy} kcal. " } ?: "") + "Brak danych do obliczeń dla " +
                    (macros?.missingNames ?: calorieEstimate.omittedIngredients).distinct().joinToString()
            }
            Text(explanation, style = MaterialTheme.typography.bodySmall)
        }
        if (macros != null) MacroPanel(macros, displayedKcalPerServing)
        else Text("Brak danych do obliczenia makroskładników.", style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Liczba osób", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { onServings(servingCount - 1); ready = arrayListOf() }, enabled = servingCount > 1,
                modifier = Modifier.semantics { contentDescription = "Mniej porcji" }.heightIn(min = 48.dp)) { Text("−") }
            Text(servingCount.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { onServings(servingCount + 1); ready = arrayListOf() }, enabled = servingCount < 99,
                modifier = Modifier.semantics { contentDescription = "Więcej porcji" }.heightIn(min = 48.dp)) { Text("+") }
        }

        if (recipe.preparationVariants.size > 1) Text("Jak chcesz gotować?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (recipe.preparationVariants.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            recipe.preparationVariants.forEach { variant ->
                FilterChip(selected = selectedVariant?.id == variant.id, onClick = { onSelectVariant(variant.id) }, modifier = Modifier.heightIn(min = 48.dp), label = { Text(recipe.methodLabel(variant)) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onCook, modifier = Modifier.weight(1f).heightIn(min = 50.dp)) { Text("Zacznij gotować") }
            OutlinedButton(onClick = { onAddShopping(servingCount) }, modifier = Modifier.weight(1f).heightIn(min = 50.dp)) { Text("Dodaj do zakupów") }
        }

        selectedVariant?.let { variant ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(recipe.methodLabel(variant), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    variant.deviceModel?.let { Text("Urządzenie: $it", style = MaterialTheme.typography.bodyLarge) }
                    Text("Weryfikacja: ${variant.verification.label}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    if (variant.settings.none { it.name == "Etapy pieczenia" }) {
                        variant.temperatureCelsius?.let { Text("Ustaw $it°C", style = MaterialTheme.typography.bodyLarge) }
                    }
                    val batch = variant.settings.any { it.name == "Kolejna partia" }
                    val timeLabel = if (batch) "Czas jednej partii" else "Czas"
                    Text("$timeLabel · ${recipe.cookTime(variant)}", style = MaterialTheme.typography.bodyLarge)
                    Text("Czas podano dla wariantu i gramatury opisanej w przepisie. Przy innej masie lub grubości sprawdź stopień wypieczenia i dostosuj czas do wskazówek urządzenia.", style = MaterialTheme.typography.bodySmall)
                    variant.settings.forEach { Text("${it.name}: ${it.value}", style = MaterialTheme.typography.bodyMedium) }
                    if (variant.device == PreparationDevice.AIR_FRYER) {
                        Text("Nazwy programów i czas pieczenia zależą od modelu. Sprawdź potrawę przed końcem podanego czasu." +
                            (if (hasPieceWeight) " Waga sztuki nie zmienia czasu automatycznie." else "") +
                            (if (containsPoultry) " Drób sprawdź termometrem – co najmniej 74°C." else ""), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Składniki", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${ready.size} / ${recipe.ingredients.size}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Text("Zaznacz przygotowane składniki. Zakupy uwzględniają zapasy ze spiżarni, niezależnie od tych zaznaczeń.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            recipe.ingredients.forEachIndexed { index, ingredient ->
                val scaled = scaleIngredientQuantity(ingredient.quantity, servingCount, recipe.servings)
                val measure = listOfNotNull(scaled?.toPlainString()?.replace('.', ','), ingredient.unit.label.ifBlank { null }).joinToString(" ")
                val done = index in ready
                Row(Modifier.fillMaxWidth().toggleable(value = done, role = androidx.compose.ui.semantics.Role.Checkbox) {
                    ready = ArrayList(if (done) ready - index else ready + index)
                }.heightIn(min = 56.dp).background(if (done) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Checkbox(checked = done, onCheckedChange = null)
                    Text(ingredient.name + (ingredient.preparation?.let { ", " + portionText(recipe.id, it, servingCount, recipe.servings) } ?: "") + (if (ingredient.optional) " (opcjonalnie)" else "") + yolkHint(ingredient.name, scaled),
                        Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(measure, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                if (index != recipe.ingredients.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        if (ready.isNotEmpty()) TextButton({ ready = arrayListOf() }) { Text("Odznacz składniki") }
        TextButton({ weighing = !weighing }) { Text(if (weighing) "Ukryj masy składników" else "Dostosuj masy do obliczenia kalorii") }
        if (weighing) {
            Text("Dla produktów na sztuki podaj masę jadalnej części jednej sztuki. Dla pozostałych podaj łączną masę jadalną w gramach, bez kości i opakowania.")
            if (recipe.ingredients.any { it.preparation?.contains("smażenia") == true }) {
                Text("Dla oleju do smażenia wpisz tylko ilość wchłoniętą przez potrawę.")
            }
            recipe.ingredients.forEachIndexed { index, ingredient ->
                OutlinedTextField(
                    value = ingredientWeights[index].orEmpty(),
                    onValueChange = { value ->
                        if (value.matches(Regex("^\\d{0,6}([.,]\\d{0,2})?$"))) ingredientWeights = HashMap(ingredientWeights).apply { put(index, value) }
                    },
                    label = { Text(ingredient.name + if (ingredient.unit == IngredientUnit.PIECE) " (g / szt.)" else " (g)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        selectedVariant?.let { variant ->
            Button(onCook, Modifier.fillMaxWidth().heightIn(min = 54.dp)) { Glyph(Mark.Pot); Spacer(Modifier.width(10.dp)); Text("Gotuj krok po kroku") }
            Text("Przygotowanie", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            variant.steps.forEach { step ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(step.order.toString(), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(portionText(recipe.id, step.instruction, servingCount, recipe.servings), style = MaterialTheme.typography.bodyLarge)
                            val times = remember(step) { timerOptions(step.instruction, step.durationMinutes) }
                            if (times.isNotEmpty()) Text(times.joinToString("  ·  ") { "${it.action} ${it.label}" },
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            step.tip?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
        }

        OutlinedButton({ more = !more }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (more) "Zwiń szczegóły" else "Uwagi, kalorie i źródła")
        }
        if (more) {
            val dishPhoto = recipe.mediaSources.firstOrNull { it.localPath?.startsWith("recipes/") == true }
            dishPhoto
                ?.usageNote?.takeIf { it.contains("pogląd", ignoreCase = true) || it.contains("dodatk", ignoreCase = true) || it.contains("nie ilustruje", ignoreCase = true) }
                ?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            dishPhoto?.let { media ->
                val attribution = listOfNotNull(media.publisher, media.license).joinToString(" · ")
                if (attribution.isNotBlank()) {
                    Text(
                        text = "Autor / licencja: $attribution${if (media.url != null) " · Źródło zdjęcia ↗" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (media.url != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(enabled = media.url != null) { media.url?.let(uriHandler::openUri) },
                    )
                }
            }
            Text(recipe.description, style = MaterialTheme.typography.bodyLarge)
            recipe.notes.lineSequence().filter { it.isNotBlank() }.forEach { note ->
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                when {
                    manualEnergy != null && !calorieEstimate.isComplete ->
                        "Szacunek dla podanych mas. Przyjęto 4 kcal na gram białka i węglowodanów oraz 9 kcal na gram tłuszczu."
                    calorieEstimate.isComplete -> "Orientacyjna wartość obliczona ze składników. Źródło danych referencyjnych: USDA FoodData Central."
                    displayedKcalPerServing == null && energyPer100g(recipe.calorieBasis) != null -> recipe.calorieBasis.orEmpty()
                    sourceKcalFallback != null -> "Orientacyjna wartość źródłowa${recipe.calorieBasis?.let { ": $it" }.orEmpty()}"
                    calorieEstimate.includedIngredients == 0 -> "Brak zgodnych danych kalorycznych dla składników tego przepisu."
                    else -> "Szacunek częściowy (uwzględniono ${calorieEstimate.includedIngredients} składników); brak danych dla: ${calorieEstimate.omittedIngredients.joinToString()}."
                },
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Źródła", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            recipe.sources.forEach { source ->
                Column(Modifier.fillMaxWidth().clickable(enabled = source.url != null) { source.url?.let(uriHandler::openUri) }.padding(vertical = 4.dp)) {
                    Text(source.title, style = MaterialTheme.typography.bodyLarge, color = if (source.url != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    source.verificationNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            recipe.mediaSources.filter { it.permissionStatus != MediaUsageStatus.OWNED && it.permissionStatus != MediaUsageStatus.PERMISSION_CONFIRMED }.forEach { media ->
                Text(media.usageNote ?: "Zdjęcie nie zostało dodane; pokazujemy oznaczoną grafikę zastępczą.", style = MaterialTheme.typography.bodySmall)
            }

        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun PantryScreen(
    pantry: List<PantryStock>, draft: PantryDraft, onDraft: (PantryDraft) -> Unit, busy: Boolean,
    onSave: (PantryStock, Boolean) -> Unit, onRemove: (PantryStock) -> Unit, onMatches: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val editing = draft.editingId
    val stock = remember(draft) { draft.stock() }
    val existing = remember(stock, pantry) { stock?.existingSupply(pantry) }
    val reuse = existing != null && stock?.canReuseSupply(existing) == true
    val valid = stock != null && existing == null
    var unitMenu by remember { mutableStateOf(false) }
    fun edit(item: PantryStock) {
        onDraft(PantryDraft(item.name, item.quantity?.stripTrailingZeros()?.toPlainString()?.replace('.', ',').orEmpty(), item.unit, item.id))
        scope.launch { scroll.animateScrollTo(0) }
    }
    Column(modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Co masz w domu?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        Text(if (editing == null) "Wpisz jeden produkt. Podaj ilość, żeby odliczyć zapas od zakupów." else "Popraw nazwę lub ilość i zapisz zmiany.", style = MaterialTheme.typography.bodyLarge)
        OutlinedTextField(draft.name, { onDraft(draft.copy(name = it)) }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Produkt") }, singleLine = true, enabled = !busy)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(draft.amount, { onDraft(draft.copy(amount = it)) },
                modifier = Modifier.weight(1f), label = { Text("Ilość (opcjonalnie)") }, singleLine = true,
                enabled = !busy, isError = !draft.amountValid,
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
            Box {
                OutlinedButton({ unitMenu = true }, Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Jednostka" }, enabled = !busy) {
                    Text(draft.unit.label.ifBlank { "Bez miary" } + " ▾", style = MaterialTheme.typography.bodyLarge)
                }
                DropdownMenu(unitMenu, { unitMenu = false }) {
                    IngredientUnit.entries.forEach { unit ->
                        DropdownMenuItem(text = { Text(unit.label.ifBlank { "Bez miary" }, style = MaterialTheme.typography.bodyLarge) },
                            onClick = { onDraft(draft.copy(unit = unit)); unitMenu = false })
                    }
                }
            }
        }
        if (!draft.amountValid) Text("Podaj liczbę większą od zera lub zostaw ilość pustą.", color = MaterialTheme.colorScheme.error)
        if (draft.started && draft.name.isBlank()) Text("Wpisz nazwę produktu.", color = MaterialTheme.colorScheme.error)
        if (existing != null) {
            Text("Masz już w spiżarni: ${existing.stockLabel()}.", style = MaterialTheme.typography.bodyLarge)
            if (editing == null) TextButton({ edit(existing) }, enabled = !busy) { Text("Edytuj zapas") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { focus.clearFocus(); stock?.let { onSave(it, false) } },
                enabled = !busy && valid, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(if (editing == null) "Dodaj produkt" else "Zapisz zmiany")
            }
            FilledTonalButton(onClick = {
                focus.clearFocus()
                when {
                    editing != null -> onDraft(PantryDraft())
                    !draft.started || reuse -> onMatches()
                    valid -> stock?.let { onSave(it, true) }
                }
            }, enabled = !busy && (editing != null || valid || reuse || (!draft.started && pantry.isNotEmpty())),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(when {
                    editing != null -> "Anuluj"
                    draft.started && !reuse -> "Dodaj i dopasuj"
                    else -> "Dopasuj"
                })
            }
        }
        Text("Moje składniki (${pantry.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        pantry.forEach { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.stockLabel(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { edit(item) }, modifier = Modifier.semantics { contentDescription = "Edytuj ${item.name}" },
                        enabled = !busy && !draft.started && editing == null && item.id != null) { Text("Edytuj", style = MaterialTheme.typography.titleMedium) }
                    TextButton(onClick = { onRemove(item) }, modifier = Modifier.semantics { contentDescription = "Usuń ${item.name}" },
                        enabled = !busy && item.id != null && item.id != editing,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                        Text("Usuń", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

private fun PantryStock.stockLabel(): String {
    val amount = quantity?.stripTrailingZeros()?.toPlainString()?.replace('.', ',') ?: return name
    return "$name — $amount ${unit.label}".trimEnd()
}

@Composable
internal fun MatchScreen(
    recipes: List<Recipe>, pantry: List<PantryStock>, targetServings: Int, onServings: (Int) -> Unit,
    onPantry: () -> Unit, onOpen: (Recipe) -> Unit, modifier: Modifier = Modifier,
) {
    val scored = remember(recipes, pantry, targetServings) { rankedMatches(recipes, pantry, targetServings) }
    val groups = remember(scored) { scored.groupBy { it.second.tier } }
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    fun changePortions(n: Int) {
        onServings(n)
        scope.launch { state.scrollToItem(0) }
    }
    LazyColumn(modifier, state = state, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pantry.isEmpty()) {
            item {
                EmptyCard("Spiżarnia jest pusta", "Dodaj choć jeden produkt, żeby zobaczyć pasujące dania. Na początek wystarczy nazwa.")
                Button(onPantry, Modifier.padding(top = 12.dp)) { Text("Dodaj produkty") }
            }
        } else {
            item {
                val ready = groups[MatchTier.HAS_EVERYTHING].orEmpty().size
                val check = groups[MatchTier.CHECK_STOCK].orEmpty().size
                val buy = scored.size - ready - check
                Text("Możesz zrobić teraz · $ready", style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                if (buy + check > 0) Text(listOfNotNull(
                    "Sprawdź ilości · $check".takeIf { check > 0 },
                    "Po zakupach · $buy".takeIf { buy > 0 }
                ).joinToString("     "), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(pantry.joinToString { it.stockLabel() }, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Porcje", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { changePortions(targetServings - 1) }, enabled = targetServings > 1,
                        modifier = Modifier.semantics { contentDescription = "Mniej porcji" }) { Text("−", fontSize = 24.sp) }
                    Text(targetServings.toString(), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { changePortions(targetServings + 1) }, enabled = targetServings < 99,
                        modifier = Modifier.semantics { contentDescription = "Więcej porcji" }) { Text("+", fontSize = 24.sp) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onPantry) { Text("Spiżarnia") }
                }
            }
            if (scored.isEmpty()) item {
                EmptyCard("Brak pasujących dań", "Sprawdź nazwy produktów lub dodaj kolejny składnik. Wpisuj każdy produkt osobno.")
            }
            groups.forEach { (tier, matches) ->
                val title = when (tier) {
                    MatchTier.HAS_EVERYTHING -> "Masz wszystko"
                    MatchTier.CHECK_STOCK -> "Sprawdź zapasy"
                    MatchTier.MISSING_ONE_OR_TWO -> "Brakuje 1–2 składników"
                    MatchTier.OTHER -> "Brakuje co najmniej 3 składników"
                }
                item { Text("$title (${matches.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                items(matches, key = { it.first.id }) { (recipe, result) ->
                    MatchCard(recipe, result, onOpen)
                }
            }
        }
    }
}

@Composable
private fun MatchCard(recipe: Recipe, result: RecipeMatch, onOpen: (Recipe) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(recipe) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AssetPhoto(recipe.photo(), recipe.title, Modifier.size(82.dp).clip(RoundedCornerShape(14.dp)), 256)
                Column(Modifier.weight(1f)) {
                    Text(recipe.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${recipe.timeLabel()} · ${recipe.preparationVariants.map { it.device.label }.distinct().joinToString()}", style = MaterialTheme.typography.bodyMedium)
                    Text(remember(recipe) { calorieLabel(recipe) }, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (result.available.isNotEmpty()) Text("Masz (${result.available.size}/${result.requiredCount}): ${result.available.joinToString()}",
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            if (result.checks.isNotEmpty()) Text("Sprawdź: ${result.checks.joinToString { missingText(it) }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (result.shortages.isNotEmpty()) Text("Brakuje: ${result.shortages.joinToString { missingText(it) }}", style = MaterialTheme.typography.bodyLarge)
            if (result.optionalIngredients.isNotEmpty()) Text("Opcjonalnie: ${result.optionalIngredients.joinToString()}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun calorieLabel(recipe: Recipe): String {
    val estimate = estimateCalories(recipe)
    val calories = estimate.kcalPerServing ?: recipe.sourceKcalPerServing ?: return energyPer100g(recipe.calorieBasis) ?: "Kalorie: brak danych do oszacowania"
    val partial = when {
        estimate.isComplete -> ""
        recipe.sourceKcalPerServing != null -> " · wartość źródłowa"
        else -> " · niepełny szacunek"
    }
    return "≈ $calories kcal / porcja$partial"
}

internal fun scaleIngredientQuantity(quantity: BigDecimal?, targetServings: Int, baseServings: Int): BigDecimal? {
    if (quantity == null || targetServings <= 0 || baseServings <= 0) return quantity
    return quantity.multiply(BigDecimal.valueOf(targetServings.toLong()))
        .divide(BigDecimal.valueOf(baseServings.toLong()), 3, RoundingMode.HALF_UP)
        .stripTrailingZeros()
}

private fun missingText(item: pl.ksiazkakucharska.domain.matching.MissingIngredient): String {
    val amount = item.quantity?.setScale(3, RoundingMode.HALF_UP)?.stripTrailingZeros()?.toPlainString()?.replace('.', ',')
    val need = if (amount == null) "" else " (${amount} ${item.unit.label})"
    return when (item.reason) {
        MissingReason.NOT_IN_PANTRY, MissingReason.INSUFFICIENT_QUANTITY -> item.name + need
        MissingReason.PANTRY_QUANTITY_UNKNOWN -> if (amount == null) item.name else "${item.name} – potrzeba $amount ${item.unit.label}"
        MissingReason.UNMATCHED_UNITS -> item.name + need + " – inne jednostki"
        MissingReason.CHECK_PRODUCT -> item.name + " – sprawdź rodzaj"
    }
}

@Composable
internal fun ShoppingScreen(items: List<ShoppingLine>, hasSelections: Boolean, onClear: () -> Unit, onItemsChange: (List<ShoppingLine>) -> Unit, onCopy: () -> Unit, onEmail: () -> Unit, modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("szt.") }
    var editingId by remember { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var removing by remember { mutableStateOf<ShoppingLine?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    fun cancelEdit() {
        editingId = null
        name = ""
        quantity = ""
        unit = "szt."
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Wyczyścić całą listę zakupów?") },
        text = { Text("Liczba pozycji do usunięcia: ${items.size}. Lista obejmuje też produkty kupione i dopisane ręcznie. Wyczyścisz również wybór przepisów do zakupów. Przepisy i spiżarnia pozostaną bez zmian.") },
        dismissButton = { TextButton({ confirmClear = false }) { Text("Anuluj") } },
        confirmButton = {
            Button(onClick = { confirmClear = false; cancelEdit(); onClear() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Wyczyść listę") }
        },
    )
    removing?.let { item ->
        AlertDialog(onDismissRequest = { removing = null }, title = { Text("Usunąć z zakupów?") },
            text = { Text(item.name) },
            dismissButton = { TextButton({ removing = null }) { Text("Anuluj") } },
            confirmButton = { Button({
                if (editingId == item.id) cancelEdit()
                onItemsChange(items.filterNot { it.id == item.id })
                removing = null
            }) { Text("Usuń") } })
    }
    Column(modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Lista zakupów", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        if (items.isNotEmpty() || hasSelections) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Kupione  ${items.count { it.checked }} / ${items.size}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton({ confirmClear = true }) { Text("Wyczyść całą listę", style = MaterialTheme.typography.titleMedium) }
            }
        }
        items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(modifier = Modifier.semantics { contentDescription = "Kupione: ${item.name}" }, checked = item.checked, onCheckedChange = { checked -> onItemsChange(items.toMutableList().also { it[index] = item.copy(checked = checked) }) })
                Column(Modifier.weight(1f)) {
                    val amount = item.quantity?.stripTrailingZeros()?.toPlainString()?.replace('.', ',')?.let { "$it ${prettyUnit(item.unit)}" } ?: ""
                    Text("${item.name}${if (amount.isBlank()) "" else " — $amount"}", style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (item.checked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                    Text(if (item.manuallyEdited) "Ilość ustawiona ręcznie · ${item.origin}" else item.origin, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (item.unit == "CUSTOM") Text("Sprawdź jednostkę w przepisie", color = MaterialTheme.colorScheme.error)
                }
                TextButton(modifier = Modifier.semantics { contentDescription = "Edytuj ${item.name}" }, onClick = {
                    editingId = item.id
                    name = item.name
                    quantity = item.quantity?.stripTrailingZeros()?.toPlainString()?.replace('.', ',').orEmpty()
                    unit = prettyUnit(item.unit)
                    scope.launch { scroll.animateScrollTo(scroll.maxValue) }
                }) { Text("Edytuj", style = MaterialTheme.typography.titleMedium) }
                TextButton({ removing = item }, Modifier.semantics { contentDescription = "Usuń ${item.name}" },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    Text("Usuń", style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (index < items.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (items.isEmpty()) EmptyCard("Lista jest pusta", "Dodaj składniki z przepisu albo wpisz je poniżej.")
        Text(if (editingId == null) "Dodaj pozycję" else "Edytuj produkt", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Produkt") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(quantity, { quantity = it }, modifier = Modifier.weight(1f), label = { Text("Ilość") }, singleLine = true)
            OutlinedTextField(unit, { unit = it }, modifier = Modifier.width(140.dp), label = { Text("Jednostka") }, singleLine = true)
        }
        if (editingId != null && items.any { it.id == editingId && !it.isManual }) {
            Text("Korekta ilości zostanie doliczona do planu zakupów. Zmiana produktu lub rodzaju miary utworzy wpis ręczny i pominie pierwotny produkt.")
        }
        val parsed = positiveQuantity(quantity)
        val valid = quantity.isBlank() || parsed != null
        if (!valid) Text("Podaj dodatnią liczbę lub zostaw pustą ilość.", color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            if (name.isNotBlank() && valid) {
                val changed = items.toMutableList()
                val index = changed.indexOfFirst { it.id == editingId }
                if (index in changed.indices) {
                    changed[index] = changed[index].copy(name = name.trim(), quantity = parsed, unit = normalizedUnit(unit), manuallyEdited = true)
                } else {
                    changed += ShoppingLine(name = name.trim(), quantity = parsed, unit = normalizedUnit(unit), origin = "Ręcznie dodane", isManual = true)
                }
                onItemsChange(changed)
                cancelEdit()
            }
        }, enabled = name.isNotBlank() && valid) { Text(if (editingId == null) "Dodaj na listę" else "Zapisz zmiany") }
        if (editingId != null) OutlinedButton(onClick = ::cancelEdit) { Text("Anuluj edycję") }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f), enabled = items.isNotEmpty()) { Text("Kopiuj listę") }
            Button(onClick = onEmail, modifier = Modifier.weight(1f), enabled = items.isNotEmpty()) { Text("Wyślij mailem") }
        }
    }
}

private fun prettyUnit(unit: String) = unitLabel(unit)
private fun normalizedUnit(unit: String) = parseIngredientUnit(unit).takeUnless { it == IngredientUnit.CUSTOM }?.name ?: unit.trim()

@Composable
internal fun SettingsScreen(
    onMyRecipes: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    backupStatus: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        pl.ksiazkakucharska.update.UpdatePanel()
        TabletHome()
        HorizontalDivider()
        Text("Moja książka", style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Button(onClick = onMyRecipes) { Text("Moje przepisy") }
        Text("Kopia JSON obejmuje przepisy, ulubione, spiżarnię i zakupy. Import zachowa wbudowane przepisy z aktualnej wersji aplikacji. Plik jest niezaszyfrowany. Przechowuj go prywatnie.", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f)) { Text("Eksportuj kopię") }
            Button(onClick = onImportBackup, modifier = Modifier.weight(1f)) { Text("Importuj kopię") }
        }
        if (backupStatus.isNotBlank()) Text(backupStatus, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider()
        OpenAiSettings()
    }
}

@Composable
internal fun MyRecipesScreen(
    recipes: List<Recipe>,
    onBack: () -> Unit,
    onSave: suspend (Recipe) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(false) }
    var ingredients by remember { mutableStateOf(listOf(IngredientDraft())) }
    var servings by remember { mutableStateOf("4") }
    var saved by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Recipe?>(null) }
    var cuisine by remember { mutableStateOf(Cuisine.POLISH) }
    var category by remember { mutableStateOf(RecipeCategory.MAIN) }
    var variantDrafts by remember { mutableStateOf(listOf(UserRecipeVariantDraft(null, PreparationDevice.POT, ""))) }
    var activeVariantIndex by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<Recipe?>(null) }
    fun resetForm() {
        editing = null
        title = ""
        ingredients = listOf(IngredientDraft())
        variantDrafts = listOf(UserRecipeVariantDraft(null, PreparationDevice.POT, ""))
        activeVariantIndex = 0
        servings = "4"
        saved = false
        failure = false
    }
    if (saving) AlertDialog(onDismissRequest = {}, text = { Text("Zapisywanie…") }, confirmButton = {})
    Column(modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Moje przepisy", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text("Twoje przepisy są zapisane lokalnie. Wybierz wpis, aby go poprawić, albo dodaj nowy. Każdy składnik dodaj w osobnym wierszu.", style = MaterialTheme.typography.bodyLarge)
        if (recipes.isEmpty()) EmptyCard("Brak własnych przepisów", "Wpisane przepisy pojawią się tutaj i będą dostępne offline.")
        recipes.forEach { recipe ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(recipe.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(modifier = Modifier.semantics { contentDescription = "Edytuj ${recipe.title}" }, onClick = {
                        failure = false
                        editing = recipe
                        title = recipe.title
                        servings = recipe.servings.toString()
                        category = recipe.category
                        cuisine = recipe.cuisines.firstOrNull() ?: Cuisine.POLISH
                        ingredients = recipe.ingredients.map { IngredientDraft(it) }
                        variantDrafts = recipe.preparationVariants.map { variant ->
                            UserRecipeVariantDraft(variant, variant.device, variant.steps.joinToString("\n") { it.instruction })
                        }.ifEmpty { listOf(UserRecipeVariantDraft(null, PreparationDevice.POT, "")) }
                        activeVariantIndex = 0
                        saved = false
                        scope.launch { scroll.animateScrollTo(scroll.maxValue) }
                    }) { Text("Edytuj") }
                    TextButton({ pendingDelete = recipe }, Modifier.semantics { contentDescription = "Usuń ${recipe.title}" }) { Text("Usuń", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        Text(if (editing == null) "Nowy przepis" else "Edytuj: ${editing?.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(title, { title = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Nazwa dania") }, singleLine = true)
        OutlinedTextField(servings, { servings = it; saved = false }, label = { Text("Liczba porcji (1–99)") }, singleLine = true,
            isError = validServings(servings) == null, keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
        Text("Kategoria", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecipeCategory.entries.forEach { option -> FilterChip(selected = category == option, onClick = { category = option; saved = false }, label = { Text(option.label) }) }
        }
        Text("Kuchnia", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cuisine.entries.filter { it != Cuisine.OTHER }.forEach { option -> FilterChip(selected = cuisine == option, onClick = { cuisine = option; saved = false }, label = { Text(option.label) }) }
        }
        Text("Składniki", style = MaterialTheme.typography.titleLarge)
        ingredients.forEachIndexed { index, item ->
            IngredientFields(index, item, ingredients.size > 1, { draft ->
                ingredients = ingredients.toMutableList().apply { set(index, draft) }
                saved = false
            }, {
                ingredients = ingredients.toMutableList().apply { removeAt(index) }
                saved = false
            })
        }
        OutlinedButton({ ingredients = ingredients + IngredientDraft(); saved = false }) { Text("+ Dodaj składnik") }
        Text("Warianty przygotowania", style = MaterialTheme.typography.titleMedium)
        Text("Dodaj osobne kroki dla każdego urządzenia. Możesz przełączać warianty i uzupełniać je niezależnie.", style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            variantDrafts.forEachIndexed { index, draft ->
                FilterChip(
                    selected = index == activeVariantIndex,
                    onClick = { activeVariantIndex = index },
                    label = { Text("${index + 1}. ${draft.device.label}") },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val nextDevice = PreparationDevice.entries.firstOrNull { candidate -> variantDrafts.none { it.device == candidate } }
                    ?: PreparationDevice.POT
                variantDrafts = variantDrafts + UserRecipeVariantDraft(null, nextDevice, "")
                activeVariantIndex = variantDrafts.lastIndex
                saved = false
            }) { Text("Dodaj metodę") }
            if (variantDrafts.size > 1) OutlinedButton(onClick = {
                variantDrafts = variantDrafts.filterIndexed { index, _ -> index != activeVariantIndex }
                activeVariantIndex = (activeVariantIndex - 1).coerceAtLeast(0)
                saved = false
            }) { Text("Usuń metodę") }
        }
        val activeDraft = variantDrafts.getOrElse(activeVariantIndex) { variantDrafts.first() }
        Text("Urządzenie dla wariantu ${activeVariantIndex + 1}", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreparationDevice.entries.forEach { option ->
                FilterChip(selected = activeDraft.device == option, onClick = {
                    variantDrafts = variantDrafts.mapIndexed { index, draft -> if (index == activeVariantIndex) draft.copy(device = option) else draft }
                    saved = false
                }, label = { Text(option.label) })
            }
        }
        OutlinedTextField(activeDraft.stepsText, { text ->
            variantDrafts = variantDrafts.mapIndexed { index, draft -> if (index == activeVariantIndex) draft.copy(stepsText = text) else draft }
            saved = false
        }, Modifier.fillMaxWidth().height(180.dp), label = { Text("Kroki: ${activeDraft.device.label}") }, minLines = 4)
        val invalid = ingredients.indexOfFirst { !it.valid }
        val noSteps = variantDrafts.indexOfFirst { it.stepsText.isBlank() }
        val problem = when {
            title.isBlank() -> "Podaj nazwę dania."
            validServings(servings) == null -> "Wpisz od 1 do 99 porcji."
            invalid >= 0 -> "Sprawdź składnik nr ${invalid + 1}. Podaj nazwę i dodatnią ilość lub zostaw ilość pustą."
            noSteps >= 0 -> "Dodaj kroki do wariantu nr ${noSteps + 1}."
            else -> null
        }
        if (problem != null) Text(problem, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            if (saving || problem != null) return@Button
            failure = false
            saved = false
            saving = true
            scope.launch {
                try {
                    val old = editing
                    val variants = buildUserRecipeVariants(variantDrafts)
                    val parsed = ingredients.map { it.ingredient() }
                    val count = requireNotNull(validServings(servings))
                    val updated = old?.copy(title = title.trim(), category = category,
                        cuisines = if (old.cuisines.firstOrNull() == cuisine) old.cuisines else setOf(cuisine),
                        servings = count, ingredients = parsed, preparationVariants = variants)
                        ?: Recipe(UUID.randomUUID().toString(), title.trim(), "Własny przepis", category, setOf(cuisine),
                            count, 0, 0, parsed, variants, isUserCreated = true)
                    onSave(updated)
                    editing = updated
                    variantDrafts = variantDrafts.mapIndexed { i, draft -> draft.copy(existing = variants[i]) }
                    saved = true
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { failure = true }
                finally { saving = false }
            }
        }, enabled = !saving && !saved && problem == null) { Text("Zapisz przepis") }
        if (failure) Text("Nie udało się zapisać. Wpisane dane są nadal w formularzu.", color = MaterialTheme.colorScheme.error)
        if (saved) Text("Zapisano w lokalnej bazie przepisów.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
        if (editing != null) OutlinedButton(onClick = ::resetForm) { Text(if (saved) "Nowy przepis" else "Anuluj edycję") }
        OutlinedButton(onClick = onBack) { Text("Wróć do ustawień") }
    }
    pendingDelete?.let { recipe ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Usunąć przepis?") },
            text = { Text("„${recipe.title}” zostanie usunięty z lokalnej bazy.") },
            confirmButton = { Button(onClick = { onDelete(recipe.id); pendingDelete = null; if (editing?.id == recipe.id) resetForm() }) { Text("Usuń") } },
            dismissButton = { OutlinedButton(onClick = { pendingDelete = null }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun EmptyCard(title: String, message: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(message, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
