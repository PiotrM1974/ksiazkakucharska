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
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp))