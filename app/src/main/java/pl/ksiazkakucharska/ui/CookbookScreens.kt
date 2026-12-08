package pl.ksiazkakucharska.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.RecipeStep
import java.util.UUID
import pl.ksiazkakucharska.domain.catalog.MediaUsageStatus
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeCatalogFilters
import pl.ksiazkakucharska.domain.catalog.RecipeCategory
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.catalog.filterRecipes
import pl.ksiazkakucharska.domain.matching.MatchTier
import pl.ksiazkakucharska.domain.matching.MissingReason
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.RecipeMatch
import pl.ksiazkakucharska.domain.matching.matchRecipe
import pl.ksiazkakucharska.domain.nutrition.estimateCalories
import java.math.BigDecimal

@Composable
internal fun HomeScreen(
    recipeCount: Int,
    onBrowse: () -> Unit,
    onCategory: (RecipeCategory) -> Unit,
    onMatches: () -> Unit,
    onFavorites: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(28.dp)) {
            Row(Modifier.fillMaxWidth().padding(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Smaki z domowej kuchni", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text("Przepisy pod ręką. Gotowanie bez pośpiechu.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = onBrowse) { Text("Otwórz katalog") }
                }
                Text("✦", color = Color(0xFFE9C66D), style = MaterialTheme.typography.displayLarge)
            }
        }

        Text("Na co masz ochotę?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryCard("Zupy", "Łyżka czegoś ciepłego", Modifier.weight(1f)) { onCategory(RecipeCategory.SOUP) }
            CategoryCard("Dania główne", "Na wspólny stół", Modifier.weight(1f)) { onCategory(RecipeCategory.MAIN) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryCard("Śniadania", "Dobry początek dnia", Modifier.weight(1f)) { onCategory(RecipeCategory.BREAKFAST) }
            CategoryCard("Desery", "Coś na słodko", Modifier.weight(1f)) { onCategory(RecipeCategory.DESSERT) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionCard("Gotuj ze składników", "Sprawdź, co przygotujesz z produktów w domu.", Modifier.weight(1f), onMatches)
            ActionCard("Ulubione", "Wróć do zapisanych dań.", Modifier.weight(1f), onFavorites)
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Katalog w przygotowaniu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Na razie zawiera $recipeCount przykładowych pozycji. Część ustawień urządzeń pochodzi z instrukcji producenta, a przepisy demonstracyjne wymagają domowej próby.", style = MaterialTheme.typography.bodyLarge)
                Text("Zdjęcia potraw dołączymy dopiero, gdy będą przedstawiały właściwe danie.", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun CategoryCard(title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ActionCard(title: String, detail: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Color(0xFFE3E7D7))) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun CatalogScreen(
    recipes: List<Recipe>,
    filters: RecipeCatalogFilters,
    onFiltersChange: (RecipeCatalogFilters) -> Unit,
    showFavoritesOnly: Boolean,
    favorites: Set<String>,
    selectedId: String?,
    onOpen: (Recipe) -> Unit,
    onFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var search by remember { mutableStateOf("") }
    val selectedIds = filterRecipes(recipes.map(Recipe::toSummary), filters).map { it.id }
    val filtered = recipes.filter { recipe ->
        recipe.id in selectedIds && (!showFavoritesOnly || recipe.id in favorites) &&
            (search.isBlank() || sequenceOf(recipe.title, recipe.description)
                .plus(recipe.ingredients.asSequence().map { it.name })
                .any { it.contains(search, ignoreCase = true) })
    }

    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (showFavoritesOnly) "Ulubione przepisy" else "Znajdź swoje danie", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Danie lub składnik") },
            singleLine = true,
        )
        FilterGroup("Kuchnia", Cuisine.entries.map { it to it.label }, filters.cuisines) { cuisine ->
            onFiltersChange(filters.copy(cuisines = if (cuisine in filters.cuisines) filters.cuisines - cuisine else filters.cuisines + cuisine))
        }
        FilterGroup("Rodzaj", RecipeCategory.entries.map { it to it.label }, setOfNotNull(filters.category)) { category ->
            onFiltersChange(filters.copy(category = if (filters.category == category) null else category))
        }
        FilterGroup("Urządzenie", PreparationDevice.entries.map { it to it.label }, setOfNotNull(filters.device)) { device ->
            onFiltersChange(filters.copy(device = if (filters.device == device) null else device))
        }
        FilterGroup("Czas", listOf(30 to "Do 30 min", 40 to "Do 40 min", 60 to "Do godziny"), setOfNotNull(filters.maximumMinutes)) { minutes ->
            onFiltersChange(filters.copy(maximumMinutes = if (filters.maximumMinutes == minutes) null else minutes))
        }
        Text("${filtered.size} ${if (filtered.size == 1) "przepis" else "przepisów"}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        if (filtered.isEmpty()) {
            EmptyCard("Nie znaleziono dań", "Zmień filtry albo wpisz inną nazwę składnika.")
        } else {
            filtered.forEach { recipe ->
                RecipeCard(
                    recipe = recipe,
                    selected = selectedId == recipe.id,
                    favorite = recipe.id in favorites,
                    onOpen = { onOpen(recipe) },
                    onFavorite = { onFavorite(recipe.id) },
                )
            }
        }
    }
}

/** Local helper kept here so filter behavior uses the same domain rules as unit tests. */
private fun Recipe.toSummary() = pl.ksiazkakucharska.domain.catalog.RecipeSummary(
    id = id, category = category, cuisines = cuisines,
    totalMinutes = preparationMinutes + cookingMinutes,
    devices = preparationVariants.map { it.device }.toSet(),
)
@Composable
private fun <T> FilterGroup(title: String, entries: List<Pair<T, String>>, selected: Set<T>, onToggle: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEach { (value, label) ->
                FilterChip(selected = value in selected, onClick = { onToggle(value) }, label = { Text(label) })
            }
        }
    }
}

@Composable
private fun RecipeCard(recipe: Recipe, selected: Boolean, favorite: Boolean, onOpen: () -> Unit, onFavorite: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFFE6E9DE) else MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(recipe.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Text(if (favorite) "♥" else "♡", modifier = Modifier.clickable(onClick = onFavorite).padding(8.dp), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleLarge)
            }
            Text("${recipe.category.label} · ${recipe.cuisines.joinToString { it.label }}", style = MaterialTheme.typography.bodyMedium)
            Text("${recipe.preparationMinutes + recipe.cookingMinutes} min · ${recipe.servings} porcji · ${recipe.preparationVariants.map { it.device.label }.distinct().joinToString()}", style = MaterialTheme.typography.bodyMedium)
            Text(calorieLabel(recipe), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Text("Brak zdjęcia — grafika zastępcza", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            val status = recipe.preparationVariants.map { it.verification.label }.distinct().joinToString(" · ")
            Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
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
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var servingCount by remember(recipe.id) { mutableIntStateOf(recipe.servings) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PhotoPlaceholder("Brak zdjęcia tej potrawy", Modifier.fillMaxWidth().height(170.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(recipe.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Text(if (favorite) "♥" else "♡", modifier = Modifier.clickable(onClick = onFavorite).padding(12.dp), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
        }
        Text(recipe.description, style = MaterialTheme.typography.bodyLarge)
        Text("${recipe.preparationMinutes} min przygotowania · ${recipe.cookingMinutes} min gotowania", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        val calorieEstimate = estimateCalories(recipe)
        Text(calorieLabel(recipe), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(if (calorieEstimate.includedIngredients == 0) "Brak zgodnych danych kalorycznych dla składników tego przepisu." else if (calorieEstimate.isComplete) "Orientacyjna wartość na podstawie średnich danych składników. Źródło: USDA FoodData Central." else "Szacunek częściowy (uwzględniono ${calorieEstimate.includedIngredients} składników); brak danych dla: ${calorieEstimate.omittedIngredients.joinToString()}.", style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Porcje", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { if (servingCount > 1) servingCount -= 1 }) { Text("−") }
            Text(servingCount.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { if (servingCount < 99) servingCount += 1 }) { Text("+") }
        }

        Text("Sposób przygotowania", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            recipe.preparationVariants.forEach { variant ->
                FilterChip(selected = selectedVariant?.id == variant.id, onClick = { onSelectVariant(variant.id) }, label = { Text(variant.title) })
            }
        }
        selectedVariant?.let { variant ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE6E9DE))) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(variant.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    variant.deviceModel?.let { Text("Urządzenie: $it", style = MaterialTheme.typography.bodyLarge) }
                    Text("Weryfikacja: ${variant.verification.label}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    variant.temperatureCelsius?.let { Text("Temperatura: $it°C", style = MaterialTheme.typography.bodyLarge) }
                    Text("Czas: ${variant.minimumMinutes?.let { "$it–${variant.maximumMinutes} min" } ?: "${variant.totalMinutes} min"}", style = MaterialTheme.typography.bodyLarge)
                    variant.settings.forEach { Text("${it.name}: ${it.value}", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            Text("Kroki", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            variant.steps.forEach { step ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(step.order.toString(), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(step.instruction, style = MaterialTheme.typography.bodyLarge)
                            step.durationMinutes?.let { Text("Minutnik: $it min", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                            step.tip?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
        }

        Text("Składniki", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        recipe.ingredients.forEach { ingredient ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("•", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleLarge)
                Text(
                    "  ${ingredient.quantity?.stripTrailingZeros()?.toPlainString()?.let { "$it ${ingredient.unit.label}" } ?: ingredient.unit.label} ${ingredient.name}${ingredient.preparation?.let { ", $it" } ?: ""}${if (ingredient.optional) " (opcjonalnie)" else ""}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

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

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onCook, modifier = Modifier.weight(1f)) { Text("Zacznij gotować") }
            OutlinedButton(onClick = { onAddShopping(servingCount) }, modifier = Modifier.weight(1f)) { Text("Dodaj do zakupów") }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun CookingScreen(recipe: Recipe, variant: PreparationVariant, onExit: () -> Unit, modifier: Modifier = Modifier) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var stepIndex by remember(variant.id) { mutableIntStateOf(0) }
    val step = variant.steps.getOrNull(stepIndex)
    var secondsLeft by remember(variant.id, stepIndex) { mutableIntStateOf((step?.durationMinutes ?: 0) * 60) }
    var timerRunning by remember(variant.id, stepIndex) { mutableStateOf(false) }
    LaunchedEffect(timerRunning, stepIndex) {
        while (timerRunning && secondsLeft > 0) {
            delay(1_000)
            secondsLeft -= 1
        }
        if (secondsLeft == 0) timerRunning = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(recipe.title, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text(variant.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        if (step != null) {
            Text("Krok ${stepIndex + 1} z ${variant.steps.size}", style = MaterialTheme.typography.titleMedium)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(24.dp)) {
                Text(step.instruction, Modifier.fillMaxWidth().padding(28.dp), style = MaterialTheme.typography.headlineSmall)
            }
            step.tip?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            step.temperatureCelsius?.let { Text("Ustaw ${it}°C", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary) }
            if (step.durationMinutes != null) {
                Text("%02d:%02d".format(secondsLeft / 60, secondsLeft % 60), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { if (secondsLeft == 0) secondsLeft = step.durationMinutes * 60; timerRunning = !timerRunning }) {
                        Text(if (timerRunning) "Pauza minutnika" else if (secondsLeft == 0) "Uruchom ponownie" else "Uruchom minutnik")
                    }
                    OutlinedButton(onClick = { timerRunning = false; secondsLeft = step.durationMinutes * 60 }) { Text("Wyzeruj") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { if (stepIndex > 0) stepIndex -= 1 }, enabled = stepIndex > 0) { Text("Wstecz") }
                Button(onClick = { if (stepIndex < variant.steps.lastIndex) stepIndex += 1 else onExit() }) {
                    Text(if (stepIndex == variant.steps.lastIndex) "Zakończ gotowanie" else "Następny krok")
                }
            }
        } else {
            EmptyCard("Brak kroków", "Ten wariant nie ma jeszcze instrukcji.")
            Button(onClick = onExit) { Text("Wróć do przepisu") }
        }
    }
}

@Composable
internal fun PantryScreen(pantry: List<PantryStock>, onAdd: (PantryStock) -> Unit, onRemove: (String) -> Unit, onMatches: () -> Unit, modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("g") }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Co masz w domu?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        Text("Dodaj nazwę, ilość i jednostkę. Dopasowanie ilości i zatwierdzone synonimy są w kolejnym etapie.", style = MaterialTheme.typography.bodyLarge)
        OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Produkt") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(amount, { amount = it }, modifier = Modifier.weight(1f), label = { Text("Ilość") }, singleLine = true)
            OutlinedTextField(unit, { unit = it }, modifier = Modifier.width(140.dp), label = { Text("Jednostka") }, singleLine = true)
        }
        Button(onClick = { if (name.isNotBlank()) { onAdd(PantryStock(name.trim(), amount.replace(',', '.').toBigDecimalOrNull(), parseUnit(unit))); name = ""; amount = "" } }, enabled = name.isNotBlank()) { Text("Dodaj produkt") }
        Text("Moje składniki (${pantry.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        pantry.forEach { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    val amountLabel = item.quantity?.stripTrailingZeros()?.toPlainString()?.let { "$it ${item.unit.label}" }.orEmpty()
                    Text("${item.name}${if (amountLabel.isBlank()) "" else " — $amountLabel"}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("Usuń", Modifier.clickable { item.id?.let(onRemove) }.padding(8.dp), color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
        Button(onClick = onMatches) { Text("Szukaj przepisów") }
    }
}

@Composable
internal fun MatchScreen(recipes: List<Recipe>, pantry: List<PantryStock>, onOpen: (Recipe) -> Unit, modifier: Modifier = Modifier) {
    var servingText by remember { mutableStateOf("2") }
    val targetServings = servingText.toIntOrNull()?.takeIf { it > 0 } ?: 2
    val scored = recipes.map { recipe -> recipe to matchRecipe(recipe, pantry, targetServings) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Ugotuj z tego, co masz", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text("Dopasowanie uwzględnia ilości i zapisane synonimy. Jednostki masy i objętości nie są mieszane.", style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Porcje", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(servingText, { servingText = it.filter(Char::isDigit).take(2) }, modifier = Modifier.width(110.dp), singleLine = true)
        }
        MatchGroup("Masz wszystko", scored.filter { it.second.tier == MatchTier.HAS_EVERYTHING }, targetServings, onOpen)
        MatchGroup("Brakuje 1–2 składników", scored.filter { it.second.tier == MatchTier.MISSING_ONE_OR_TWO }, targetServings, onOpen)
        MatchGroup("Inne propozycje", scored.filter { it.second.tier == MatchTier.OTHER }, targetServings, onOpen)
    }
}

@Composable
private fun MatchGroup(title: String, items: List<Pair<Recipe, RecipeMatch>>, targetServings: Int, onOpen: (Recipe) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    if (items.isEmpty()) Text("Na razie brak propozycji.", style = MaterialTheme.typography.bodyLarge)
    items.forEach { (recipe, result) ->
        Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(recipe) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(recipe.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${recipe.preparationMinutes + recipe.cookingMinutes} min · $targetServings porcji · ${recipe.preparationVariants.firstOrNull()?.device?.label ?: "różne urządzenia"}", style = MaterialTheme.typography.bodyMedium)
                Text(calorieLabel(recipe), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text(if (result.missing.isEmpty()) "Brakujące: nic" else "Brakuje: ${result.missing.joinToString { missing -> missingText(missing) }}", style = MaterialTheme.typography.bodyLarge)
                if (result.optionalIngredients.isNotEmpty()) Text("Opcjonalne: ${result.optionalIngredients.joinToString()}", style = MaterialTheme.typography.bodySmall)
                Text("Brak zdjęcia — grafika zastępcza", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun calorieLabel(recipe: Recipe): String {
    val estimate = estimateCalories(recipe)
    val calories = estimate.kcalPerServing ?: return "Kalorie: brak danych do oszacowania"
    val partial = if (estimate.isComplete) "" else " · niepełny szacunek"
    return "≈ $calories kcal / porcja$partial"
}

private fun missingText(item: pl.ksiazkakucharska.domain.matching.MissingIngredient): String {
    val unit = item.unit.label
    val quantity = item.quantity?.stripTrailingZeros()?.toPlainString()?.let { "$it $unit" }.orEmpty()
    return when (item.reason) {
        MissingReason.NOT_IN_PANTRY -> "${item.name}${if (quantity.isBlank()) "" else " — $quantity"} (brak w spiżarni)"
        MissingReason.INSUFFICIENT_QUANTITY -> "${item.name}: brakuje $quantity"
        MissingReason.PANTRY_QUANTITY_UNKNOWN -> "${item.name}: ilość w spiżarni jest nieznana; potrzeba $quantity"
        MissingReason.UNMATCHED_UNITS -> "${item.name}: nie można bezpiecznie przeliczyć jednostek"
    }
}

private fun parseUnit(value: String) = when (value.trim().lowercase()) {
    "g", "gram", "gramy", "gramów", "gramow" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.GRAM
    "kg", "kilogram", "kilogramy", "kilogramów", "kilogramow" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.KILOGRAM
    "ml", "mililitr", "mililitry", "mililitrów", "mililitrow" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.MILLILITER
    "l", "litr", "litry", "litrów", "litrow" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.LITER
    "szt", "szt.", "sztuka", "sztuki", "sztuk" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.PIECE
    "łyżka", "lyzka", "łyżki", "lyzki" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.TABLESPOON
    "łyżeczka", "lyzeczka", "łyżeczki", "lyzeczki" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.TEASPOON
    "szczypta" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.PINCH
    "do smaku" -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.TO_TASTE
    else -> pl.ksiazkakucharska.domain.catalog.IngredientUnit.CUSTOM
}

@Composable
internal fun ShoppingScreen(items: List<ShoppingLine>, onItemsChange: (List<ShoppingLine>) -> Unit, onCopy: () -> Unit, onEmail: () -> Unit, modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("szt.") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Lista zakupów", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text("Pozycje możesz odhaczać i dopisywać ręcznie.", style = MaterialTheme.typography.bodyLarge)
        items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.checked, onCheckedChange = { checked -> onItemsChange(items.toMutableList().also { it[index] = item.copy(checked = checked) }) })
                Column(Modifier.weight(1f)) {
                    val amount = item.quantity?.stripTrailingZeros()?.toPlainString()?.let { "$it ${prettyUnit(item.unit)}" } ?: ""
                    Text("${item.name}${if (amount.isBlank()) "" else " — $amount"}", style = MaterialTheme.typography.bodyLarge)
                    Text(item.origin, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Text("Edytuj", Modifier.clickable {
                    editingIndex = index
                    name = item.name
                    quantity = item.quantity?.stripTrailingZeros()?.toPlainString().orEmpty()
                    unit = prettyUnit(item.unit)
                }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                Text("Usuń", Modifier.clickable { onItemsChange(items.filterIndexed { i, _ -> i != index }) }.padding(8.dp), color = MaterialTheme.colorScheme.secondary)
            }
        }
        if (items.isEmpty()) EmptyCard("Lista jest pusta", "Dodaj składniki z przepisu albo wpisz je poniżej.")
        Text("Dodaj pozycję", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Produkt") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(quantity, { quantity = it }, modifier = Modifier.weight(1f), label = { Text("Ilość") }, singleLine = true)
            OutlinedTextField(unit, { unit = it }, modifier = Modifier.width(140.dp), label = { Text("Jednostka") }, singleLine = true)
        }
        Button(onClick = {
            if (name.isNotBlank()) {
                val parsed = quantity.replace(',', '.').toBigDecimalOrNull()
                val changed = items.toMutableList()
                val index = editingIndex
                if (index != null && index in changed.indices) {
                    changed[index] = changed[index].copy(name = name.trim(), quantity = parsed, unit = normalizedUnit(unit), manuallyEdited = true)
                } else {
                    changed += ShoppingLine(name = name.trim(), quantity = parsed, unit = normalizedUnit(unit), origin = "Ręcznie dodane", isManual = true)
                }
                onItemsChange(changed)
                editingIndex = null
                name = ""; quantity = ""
            }
        }, enabled = name.isNotBlank()) { Text(if (editingIndex == null) "Dodaj na listę" else "Zapisz zmiany") }
        if (editingIndex != null) OutlinedButton(onClick = { editingIndex = null; name = ""; quantity = "" }) { Text("Anuluj edycję") }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f), enabled = items.isNotEmpty()) { Text("Kopiuj listę") }
            Button(onClick = onEmail, modifier = Modifier.weight(1f), enabled = items.isNotEmpty()) { Text("Wyślij mailem") }
        }
    }
}

private fun prettyUnit(unit: String) = when (unit) {
    "GRAM" -> "g"; "KILOGRAM" -> "kg"; "MILLILITER" -> "ml"; "LITER" -> "l"; "PIECE" -> "szt."
    "TABLESPOON" -> "łyżka"; "TEASPOON" -> "łyżeczka"; else -> unit
}

private fun normalizedUnit(unit: String) = when (unit.trim().lowercase()) {
    "g", "gram", "gramy", "gramów" -> "GRAM"
    "kg", "kilogram", "kilogramy", "kilogramów" -> "KILOGRAM"
    "ml", "mililitr", "mililitry", "mililitrów" -> "MILLILITER"
    "l", "litr", "litry", "litrów" -> "LITER"
    "szt", "szt.", "sztuka", "sztuki", "sztuk" -> "PIECE"
    "łyżka", "łyżki", "łyżek" -> "TABLESPOON"
    "łyżeczka", "łyżeczki", "łyżeczek" -> "TEASPOON"
    else -> unit.trim()
}

@Composable
internal fun SettingsScreen(
    onMyRecipes: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    backupStatus: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Ustawienia", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text("Dane aplikacji pozostają lokalnie na urządzeniu.", style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onMyRecipes) { Text("Moje przepisy") }
        Text("Kopia JSON obejmuje przepisy, ulubione, spiżarnię i listę zakupów. Import łączy dane z obecną bazą.", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f)) { Text("Eksportuj kopię") }
            Button(onClick = onImportBackup, modifier = Modifier.weight(1f)) { Text("Importuj kopię") }
        }
        if (backupStatus.isNotBlank()) Text(backupStatus, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun MyRecipesScreen(
    recipes: List<Recipe>,
    onBack: () -> Unit,
    onSave: (Recipe) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember { mutableStateOf("") }
    var ingredientsText by remember { mutableStateOf("") }
    var stepsText by remember { mutableStateOf("") }
    var servings by remember { mutableStateOf("4") }
    var saved by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Recipe?>(null) }
    var cuisine by remember { mutableStateOf(Cuisine.POLISH) }
    var category by remember { mutableStateOf(RecipeCategory.MAIN) }
    var device by remember { mutableStateOf(PreparationDevice.POT) }
    var pendingDelete by remember { mutableStateOf<Recipe?>(null) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Moje przepisy", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text("Twoje przepisy są zapisane lokalnie. Wybierz wpis, aby go poprawić, albo dodaj nowy. Składnik wpisz jako: nazwa; ilość; jednostka.", style = MaterialTheme.typography.bodyLarge)
        if (recipes.isEmpty()) EmptyCard("Brak własnych przepisów", "Wpisane przepisy pojawią się tutaj i będą dostępne offline.")
        recipes.forEach { recipe ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(recipe.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Edytuj", Modifier.clickable {
                        editing = recipe
                        title = recipe.title
                        servings = recipe.servings.toString()
                        category = recipe.category
                        cuisine = recipe.cuisines.firstOrNull() ?: Cuisine.POLISH
                        device = recipe.preparationVariants.firstOrNull()?.device ?: PreparationDevice.POT
                        ingredientsText = recipe.ingredients.joinToString("\n") { item ->
                            "${item.name}; ${item.quantity?.stripTrailingZeros()?.toPlainString().orEmpty()}; ${item.unit.label.ifBlank { "szt." }}"
                        }
                        stepsText = recipe.preparationVariants.firstOrNull()?.steps.orEmpty().joinToString("\n") { it.instruction }
                        saved = false
                    }.padding(10.dp), color = MaterialTheme.colorScheme.primary)
                    Text("Usuń", Modifier.clickable { pendingDelete = recipe }.padding(10.dp), color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
        Text(if (editing == null) "Nowy przepis" else "Edytuj: ${editing?.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(title, { title = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Nazwa dania") }, singleLine = true)
        OutlinedTextField(servings, { servings = it.filter(Char::isDigit) }, label = { Text("Liczba porcji") }, singleLine = true)
        Text("Kategoria", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecipeCategory.entries.forEach { option -> FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option.label) }) }
        }
        Text("Kuchnia", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cuisine.entries.filter { it != Cuisine.OTHER }.forEach { option -> FilterChip(selected = cuisine == option, onClick = { cuisine = option }, label = { Text(option.label) }) }
        }
        Text("Metoda przygotowania dla wpisywanych kroków", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreparationDevice.entries.forEach { option -> FilterChip(selected = device == option, onClick = { device = option }, label = { Text(option.label) }) }
        }
        OutlinedTextField(ingredientsText, { ingredientsText = it; saved = false }, Modifier.fillMaxWidth().height(160.dp), label = { Text("Składniki") }, minLines = 4)
        OutlinedTextField(stepsText, { stepsText = it; saved = false }, Modifier.fillMaxWidth().height(180.dp), label = { Text("Kroki przygotowania") }, minLines = 4)
        Button(onClick = {
            val parsedIngredients = ingredientsText.lines().mapNotNull { line ->
                val parts = line.split(";").map(String::trim)
                val name = parts.firstOrNull().orEmpty()
                if (name.isBlank()) null else {
                    val amount = parts.getOrNull(1)?.replace(',', '.')?.toBigDecimalOrNull()
                    val unitText = parts.getOrNull(2)?.lowercase()
                    val unit = when (unitText) { "g" -> IngredientUnit.GRAM; "kg" -> IngredientUnit.KILOGRAM; "ml" -> IngredientUnit.MILLILITER; "l" -> IngredientUnit.LITER; "szt", "szt." -> IngredientUnit.PIECE; "łyżka" -> IngredientUnit.TABLESPOON; "łyżeczka" -> IngredientUnit.TEASPOON; else -> IngredientUnit.CUSTOM }
                    RecipeIngredient(name, amount, unit)
                }
            }
            val parsedSteps = stepsText.lines().map(String::trim).filter(String::isNotBlank).mapIndexed { index, text -> RecipeStep(index + 1, text) }
            if (title.isNotBlank() && parsedIngredients.isNotEmpty() && parsedSteps.isNotEmpty() && (servings.toIntOrNull() ?: 0) > 0) {
                val old = editing
                val variants = if (old == null) listOf(PreparationVariant(UUID.randomUUID().toString(), device, device.label, 0, verification = PreparationVerification.UNVERIFIED, steps = parsedSteps))
                    else old.preparationVariants.mapIndexed { index, variant -> if (index == 0) variant.copy(device = device, title = device.label, steps = parsedSteps) else variant }
                onSave(Recipe(old?.id ?: UUID.randomUUID().toString(), title.trim(), old?.description ?: "Własny przepis", category, setOf(cuisine), servings.toInt(),
                    old?.preparationMinutes ?: 0, old?.cookingMinutes ?: 0, parsedIngredients, variants,
                    notes = old?.notes.orEmpty(), sources = old?.sources.orEmpty(), mediaSources = old?.mediaSources.orEmpty(), isUserCreated = true))
                saved = true
            }
        }, enabled = title.isNotBlank() && ingredientsText.isNotBlank() && stepsText.isNotBlank()) { Text("Zapisz przepis") }
        if (saved) Text("Zapisano w lokalnej bazie przepisów.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
        if (editing != null) OutlinedButton(onClick = { editing = null; title = ""; ingredientsText = ""; stepsText = ""; servings = "4"; saved = false }) { Text("Anuluj edycję") }
        OutlinedButton(onClick = onBack) { Text("Wróć do ustawień") }
    }
    pendingDelete?.let { recipe ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Usunąć przepis?") },
            text = { Text("„${recipe.title}” zostanie usunięty z lokalnej bazy.") },
            confirmButton = { Button(onClick = { onDelete(recipe.id); pendingDelete = null; if (editing?.id == recipe.id) editing = null }) { Text("Usuń") } },
            dismissButton = { OutlinedButton(onClick = { pendingDelete = null }) { Text("Anuluj") } },
        )
    }
}

@Composable
internal fun EmptyDetailPane(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyCard("Wybierz przepis", "Dotknij dania na liście, aby zobaczyć jego składniki i sposób przygotowania.", Modifier.padding(32.dp))
    }
}

@Composable
private fun PhotoPlaceholder(text: String, modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xFF425849), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("✦", color = Color(0xFFE9C66D), style = MaterialTheme.typography.displaySmall)
            Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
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
