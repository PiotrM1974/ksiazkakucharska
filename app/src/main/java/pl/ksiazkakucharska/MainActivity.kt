package pl.ksiazkakucharska

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import pl.ksiazkakucharska.data.demo.demoRecipes
import pl.ksiazkakucharska.data.RecipeRepository
import pl.ksiazkakucharska.data.UserDataRepository
import pl.ksiazkakucharska.data.local.CookbookDatabase
import pl.ksiazkakucharska.ui.CookbookRoot

private val Paper = Color(0xFFF3EBDD)
private val Forest = Color(0xFF24483B)
private val Olive = Color(0xFF68744A)
private val FiredTomato = Color(0xFFB84F32)
private val Ink = Color(0xFF20291F)
private val Porcelain = Color(0xFFFFFDF7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Forest,
                    onPrimary = Color.White,
                    secondary = FiredTomato,
                    tertiary = Olive,
                    background = Paper,
                    surface = Porcelain,
                    onSurface = Ink,
                ),
            ) {
                CookbookApp()
            }
        }
    }
}

/** Display typography stays large for kitchen use; detailed screens cap their reading width. */
@Composable
private fun CookbookApp() {
    val context = LocalContext.current
    val database = remember { CookbookDatabase.getInstance(context) }
    val repository = remember(database) { RecipeRepository(database) }
    val userData = remember(database) { UserDataRepository(database) }
    val recipes by repository.observeRecipes().collectAsState(initial = emptyList())
    LaunchedEffect(repository) { repository.seedIfEmpty(demoRecipes) }
    CookbookRoot(recipes = recipes, userData = userData, recipeRepository = repository)
}
