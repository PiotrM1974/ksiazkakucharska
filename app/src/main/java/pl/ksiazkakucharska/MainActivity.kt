package pl.ksiazkakucharska

import android.os.Bundle
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.isImeVisible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import pl.ksiazkakucharska.domain.catalog.forCatalog
import pl.ksiazkakucharska.data.demo.loadActiveDishPhotos
import pl.ksiazkakucharska.data.demo.loadStagedRecipes
import pl.ksiazkakucharska.data.RecipeRepository
import pl.ksiazkakucharska.data.UserDataRepository
import pl.ksiazkakucharska.data.local.CookbookDatabase
import pl.ksiazkakucharska.ui.CookbookRoot
import pl.ksiazkakucharska.ui.homeSettings

private val Forest = Color(0xFF104B40)
private val Ink = Color(0xFF162E28)
private val Mint = Color(0xFFDCEFE4)

class MainActivity : ComponentActivity() {
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()
        setContent {
            val keyboardOpen = WindowInsets.isImeVisible
            LaunchedEffect(keyboardOpen) {
                if (!keyboardOpen) hideSystemBars()
            }
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Forest,
                    onPrimary = Color.White,
                    onPrimaryContainer = Ink,
                    primaryContainer = Mint,
                    secondary = Color(0xFFAE393B),
                    secondaryContainer = Mint,
                    onSecondaryContainer = Forest,
                    tertiary = Color(0xFF815300),
                    tertiaryContainer = Color(0xFFFFD35E),
                    onTertiaryContainer = Ink,
                    background = Color(0xFFF7F9F5),
                    surface = Color.White,
                    surfaceContainer = Color.White,
                    surfaceContainerLow = Color(0xFFF0F5F1),
                    surfaceVariant = Color(0xFFECF2ED),
                    onBackground = Ink,
                    onSurface = Ink,
                    onSurfaceVariant = Color(0xFF4F655D),
                    outline = Color(0xFF72867A),
                    outlineVariant = Color(0xFFD7E1DA),
                    surfaceTint = Forest,
                ),
            ) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxSize().displayCutoutPadding()
                ) { CookbookApp() }
            }
        }
    }

    override fun onPostResume() {
        super.onPostResume()
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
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
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(repository, attempt) {
        try {
            withContext(Dispatchers.IO) {
                val revision = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime.toString()
                repository.seedBuiltIns(revision) { loadActiveDishPhotos(context, demoRecipes) + loadStagedRecipes(context) }
            }
            ready = true
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    if (failed) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            title = { androidx.compose.material3.Text("Nie udało się otworzyć książki") },
            text = { androidx.compose.material3.Text("Sprawdź wolne miejsce na urządzeniu. Zachowaj dane aplikacji.") },
            dismissButton = { androidx.compose.material3.TextButton({ context.homeSettings() }) { androidx.compose.material3.Text("Ekran startowy") } },
            confirmButton = { androidx.compose.material3.Button({ failed = false; attempt++ }) { androidx.compose.material3.Text("Spróbuj ponownie") } }
        )
        return
    }
    val catalog = if (ready) remember(repository) {
        repository.observeRecipes().map { rows -> rows.map { it.forCatalog() } }.flowOn(Dispatchers.Default)
    }.collectAsState(initial = emptyList()).value else emptyList()
    if (catalog.isEmpty()) {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }
    CookbookRoot(recipes = catalog, userData = userData, recipeRepository = repository)
}
