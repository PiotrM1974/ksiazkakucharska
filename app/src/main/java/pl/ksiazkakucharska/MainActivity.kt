package pl.ksiazkakucharska

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.RecipeCatalogFilters
import pl.ksiazkakucharska.domain.catalog.RecipeCategory

private val Herb = Color(0xFF356B4B)
private val Cream = Color(0xFFFAF8F1)
private val Ink = Color(0xFF20291F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Herb,
                    onPrimary = Color.White,
                    secondary = Color(0xFFB36B42),
                    background = Cream,
                    surface = Color.White,
                    onSurface = Ink,
                ),
            ) {
                CookbookApp()
            }
        }
    }
}

private enum class Destination(val title: String, val marker: String) {
    HOME("Start", "⌂"),
    CATALOG("Katalog", "≡"),
    PANTRY("Spiżarnia", "◉"),
    SHOPPING("Zakupy", "✓"),
    SETTINGS("Ustawienia", "⚙"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CookbookApp() {
    var destination by remember { mutableStateOf(Destination.HOME) }
    var search by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(RecipeCatalogFilters()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Książka Kucharska", fontWeight = FontWeight.SemiBold)
                        Text("Domowe gotowanie, po Twojemu", style = MaterialTheme.typography.labelMedium)
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item,
                        onClick = { destination = item },
                        icon = { Text(item.marker) },
                        label = { Text(item.title) },
                    )
                }
            }
        },
        containerColor = Cream,
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth >= 840.dp
            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        Destination.entries.forEach { item ->
                            NavigationRailItem(
                                selected = destination == item,
                                onClick = { destination = item },
                                icon = { Text(item.marker) },
                                label = { Text(item.title) },
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (wide) 40.dp else 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    WelcomeCard()
                    Text(
                        if (destination == Destination.CATALOG) "Przeglądaj przepisy" else "Znajdź pomysł na dziś",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nazwa dania lub składnik") },
                        singleLine = true,
                    )
                    FilterGroup(
                        title = "Kuchnia",
                        labels = Cuisine.entries.map { it to it.label },
                        selected = filters.cuisines,
                        onToggle = { cuisine ->
                            filters = filters.copy(
                                cuisines = if (cuisine in filters.cuisines) filters.cuisines - cuisine
                                else filters.cuisines + cuisine,
                            )
                        },
                    )
                    FilterGroup(
                        title = "Rodzaj dania",
                        labels = RecipeCategory.entries.map { it to it.label },
                        selected = setOfNotNull(filters.category),
                        onToggle = { category ->
                            filters = filters.copy(category = if (filters.category == category) null else category)
                        },
                    )
                    FilterGroup(
                        title = "Urządzenie",
                        labels = PreparationDevice.entries.map { it to it.label },
                        selected = setOfNotNull(filters.device),
                        onToggle = { device ->
                            filters = filters.copy(device = if (filters.device == device) null else device)
                        },
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                    ) {
                        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Katalog przepisów", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Przygotowujemy obszerną, sprawdzoną bazę. Każdy przepis będzie miał dokładne składniki i osobne instrukcje dla dostępnych urządzeń.",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text("Wybrane kuchnie: ${filters.cuisines.size} · wyszukiwanie: ${if (search.isBlank()) "bez ograniczeń" else search}", color = Herb)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Herb),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Witaj w swojej kuchni", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Ulubione smaki z Polski i całego świata.", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyLarge)
            }
            Text("✦", color = Color(0xFFFFD18B), style = MaterialTheme.typography.displaySmall)
        }
    }
}

@Composable
private fun <T> FilterGroup(
    title: String,
    labels: List<Pair<T, String>>,
    selected: Set<T>,
    onToggle: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEach { (value, label) ->
                FilterChip(
                    selected = value in selected,
                    onClick = { onToggle(value) },
                    label = { Text(label) },
                )
            }
        }
    }
}
