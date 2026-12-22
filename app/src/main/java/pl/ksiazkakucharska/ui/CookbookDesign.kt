package pl.ksiazkakucharska.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.ksiazkakucharska.domain.catalog.Recipe

internal enum class Mark(val svg: String) {
    Pot("M3 10H21V16Q21 20 17 20H7Q3 20 3 16Z M1 10H23 M5 7H19 M9 4H15 M1 13H3 M21 13H23"),
    Home("M3 10L12 3L21 10V21H15V14H9V21H3Z"),
    Book("M12 6Q8 3 2 5V20Q8 18 12 21Q16 18 22 20V5Q16 3 12 6V21"),
    Jar("M6 3H18V6H6Z M7 6Q7 8 5 10V19Q5 21 7 21H17Q19 21 19 19V10Q17 8 17 6 M5 12H19 M5 17H19"),
    Cart("M2 5H5L8 16H19L22 8H6 M10 20A1 1 0 1 1 8 20A1 1 0 1 1 10 20 M19 20A1 1 0 1 1 17 20A1 1 0 1 1 19 20"),
    Settings("M9 2H15L15.5 5L18 6.5L21 5.5L23 10L20 12L20 14L22 16L19 20L16 19L14 20L14 22H9L8 19L6 18L3 19L1 15L4 13L4 11L1 9L4 5L7 6L9 5Z M15.5 12A3.5 3.5 0 1 1 8.5 12A3.5 3.5 0 1 1 15.5 12"),
    Heart("M12 21L3.8 12.6C-1 7 6 0 12 6.4C18 0 25 7 20.2 12.6Z"),
    Search("M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10 M15 15L21 21"),
    Back("M20 12H4 M11 5L4 12L11 19"),
    Next("M4 12H20 M13 5L20 12L13 19"),
    Clock("M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12 M12 6V12L16 14"),
    People("M12 8A4 4 0 1 1 4 8A4 4 0 1 1 12 8 M2 21V19Q2 15 8 15Q14 15 14 19V21 M16 4Q22 8 16 12 M17 15Q22 16 22 21"),
    Star("M12 2L15 9L22 10L17 15L18 22L12 18L6 22L7 15L2 10L9 9Z"),
    Close("M5 5L19 19 M19 5L5 19"),
    Filter("M2 4H22L15 12V19L9 22V12Z"),
    Check("M4 13L9 18L20 6"),
    Camera("M3 6H7L9 3H15L17 6H21Q22 6 22 8V19Q22 21 20 21H4Q2 21 2 19V8Q2 6 3 6 M16 13A4 4 0 1 1 8 13A4 4 0 1 1 16 13"),
    Bowl("M2 11H22Q21 19 14 20H10Q3 19 2 11 M8 21H16 M7 8Q9 6 7 3 M12 8Q14 6 12 3 M17 8Q19 6 17 3"),
    Cake("M3 11H21V21H3Z M3 15Q6 18 9 15Q12 18 15 15Q18 18 21 15 M12 11V7 M12 2Q16 6 12 7Q8 6 12 2"),
    Leaf("M5 19Q-2 5 21 3Q22 23 5 19 M3 22L15 10 M9 16V10 M9 16H15"),
    Sun("M2 17H22 M6 21H18 M6 17A6 6 0 0 1 18 17 M12 3V7 M4 7L6 9 M20 7L18 9 M1 12L3 13 M23 12L21 13"),
    Moon("M20.5 14.5A9 9 0 0 1 9.5 3.5A9 9 0 1 0 20.5 14.5Z M17 3V9 M14 6H20"),
    Skewer("M3 21L6 18 M18 6L21 3 M4 15L9 10L14 15L9 20Z M10 9L15 4L20 9L15 14Z"),
    Fire("M9 3Q17 6 16 13L19 9Q25 21 12 22Q1 21 5 11Q10 8 9 3Z"),
}

@Composable
internal fun Glyph(mark: Mark, modifier: Modifier = Modifier, color: Color = LocalContentColor.current, solid: Boolean = false) {
    val path = remember(mark) { PathParser().parsePathString(mark.svg).toPath() }
    Canvas(modifier.size(24.dp)) {
        scale(size.minDimension / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            if (solid) drawPath(path, color)
            drawPath(path, color, style = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun FavoriteToggle(favorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.semantics {
        contentDescription = if (favorite) "Usuń z ulubionych" else "Dodaj do ulubionych"
    }) {
        Box(Modifier.size(38.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Glyph(Mark.Heart, Modifier.size(21.dp), if (favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface, favorite)
        }
    }
}

// Read only the pixels needed for this slot, outside the UI thread.
internal fun resetGallery() { covers.evictAll(); resetStepIndex() }

private val covers = object : android.util.LruCache<String, ImageBitmap>(coverBudget(Runtime.getRuntime().maxMemory())) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

@Composable
internal fun AssetPhoto(path: String?, description: String, modifier: Modifier, target: Int = 720, fit: Boolean = false) {
    val context = LocalContext.current
    fun openImage(path: String) = pl.ksiazkakucharska.update.CatalogFiles.open(context,path)
    val lowRam = remember(context) { context.getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true }
    val size = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val pixels = photoTarget(target, maxOf(size.width, size.height), lowRam)
    key(path, pixels) {
        val cacheKey = if (path?.startsWith("recipes/") == true && pixels <= 720) "$path@$pixels" else null
        var photo by remember { mutableStateOf(cacheKey?.let(covers::get)) }
        var missing by remember { mutableStateOf(path == null) }
        LaunchedEffect(path, pixels) {
            if (path == null || photo != null) return@LaunchedEffect
            photo = withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    openImage(path).use { BitmapFactory.decodeStream(it, null, opts) }
                    opts.inJustDecodeBounds = false
                    while (maxOf(opts.outHeight, opts.outWidth) / (opts.inSampleSize.coerceAtLeast(1) * 2) >= pixels) {
                        opts.inSampleSize = opts.inSampleSize.coerceAtLeast(1) * 2
                    }
                    openImage(path).use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
                }.getOrNull()
            }
            if (cacheKey != null) photo?.let { covers.put(cacheKey, it) }
            missing = photo == null
        }
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            val bitmap = photo
            // This portrait has its focal point on the spoon near the bottom of the bowl.
            val focalPoint = when (path) {
                "recipes/pexels-polish-barszcz-15389366.jpg" -> androidx.compose.ui.BiasAlignment(0f, .52f)
                "recipes/pl50-42-3.jpg" -> androidx.compose.ui.BiasAlignment(0f, .64f)
                else -> Alignment.Center
            }
            if (bitmap != null) Image(bitmap, description,
                if (fit) Modifier.aspectRatio(bitmap.width.toFloat() / bitmap.height).clip(RoundedCornerShape(16.dp))
                else Modifier.fillMaxSize(), alignment = focalPoint,
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop)
            else if (missing) Glyph(Mark.Pot, Modifier.size(38.dp), MaterialTheme.colorScheme.primary)
            else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

internal fun Recipe.photo() = mediaSources.firstOrNull { it.localPath?.startsWith("recipes/") == true }?.localPath

@Composable
internal fun Feature(recipes: List<Recipe>, onOpen: (Recipe) -> Unit) {
    val picks = remember(recipes) {
        listOf("italian-spaghetti-puttanesca-01", "italian-potato-frittata-01", "american-pancakes")
            .mapNotNull { id -> recipes.find { it.id == id } }
    }
    if (picks.isEmpty()) return
    var index by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val dish = picks[index % picks.size]
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.primary)) {
        val compact = maxWidth < 590.dp
        val horizontal = maxWidth >= 810.dp && androidx.compose.ui.platform.LocalConfiguration.current.fontScale <= 1.15f
        val inset = if (compact) 12.dp else 18.dp
        AssetPhoto(dish.photo(), dish.title, Modifier.matchParentSize(), target = 1600)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to Color(0xF008221F), .38f to Color(0xC60B201C), 1f to Color(0x220A1815)
        )))
        if (horizontal) Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Polecamy   ·   ${dish.preparationMinutes + dish.cookingMinutes} min   ·   Porcje: ${dish.servings}",
                    color = MaterialTheme.colorScheme.tertiaryContainer, fontWeight = FontWeight.Bold)
                Text(dish.title, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Color.White,
                    fontFamily = FontFamily.Serif, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Button({ onOpen(dish) }, Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer)) { Text("Zobacz przepis", fontWeight = FontWeight.Bold) }
            if (picks.size > 1) for (direction in listOf(-1, 1)) {
                FilledIconButton({ index = (index + direction + picks.size) % picks.size },
                    modifier = Modifier.semantics { contentDescription = if (direction == 1) "Następny przepis" else "Poprzedni przepis" }) {
                    Glyph(if (direction == 1) Mark.Next else Mark.Back)
                }
            }
        } else Column(Modifier.fillMaxWidth().padding(inset), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Glyph(Mark.Star, Modifier.size(18.dp), MaterialTheme.colorScheme.tertiaryContainer, true)
                Text("Polecamy", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Text(dish.title, Modifier.widthIn(max = if (compact) 275.dp else 530.dp),
                fontSize = if (compact) 24.sp else 32.sp, lineHeight = if (compact) 27.sp else 36.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Glyph(Mark.Clock, Modifier.size(18.dp), Color.White)
                Text("${dish.preparationMinutes + dish.cookingMinutes} min", color = Color.White)
                Spacer(Modifier.width(6.dp))
                Glyph(Mark.People, Modifier.size(18.dp), Color.White)
                Text("Porcje: ${dish.servings}", color = Color.White)
            }
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Button({ onOpen(dish) }, Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer)) {
                    Text("Zobacz przepis", fontWeight = FontWeight.Bold)
                    if (!compact) { Spacer(Modifier.width(10.dp)); Glyph(Mark.Next, Modifier.size(18.dp)) }
                }
                }
                if (picks.size > 1) for (direction in listOf(-1, 1)) {
                    IconButton(onClick = { index = (index + direction + picks.size) % picks.size },
                        modifier = Modifier.semantics { contentDescription = if (direction == 1) "Następny przepis" else "Poprzedni przepis" }) {
                        Box(Modifier.size(40.dp).background(Color(0xAF102722), CircleShape), contentAlignment = Alignment.Center) {
                            Glyph(if (direction == 1) Mark.Next else Mark.Back, Modifier.size(20.dp), Color.White)
                        }
                    }
                }
            }
        }
    }
}
