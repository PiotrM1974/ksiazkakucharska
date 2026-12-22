package pl.ksiazkakucharska.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import pl.ksiazkakucharska.domain.catalog.*

@Composable
internal fun CookingScreen(recipe: Recipe, variant: PreparationVariant, servings: Int,
    timer: KitchenTimer?, setTimer: (KitchenTimer?) -> Unit, onExit: () -> Unit, modifier: Modifier = Modifier) {
    var position by rememberSaveable(variant.id) { mutableIntStateOf(0) }
    val index = position.coerceIn(variant.steps.indices)
    val step = variant.steps[index]
    var ingredients by rememberSaveable(variant.id) { mutableStateOf(false) }
    var ingredientPage by rememberSaveable { mutableIntStateOf(0) }
    var textPage by rememberSaveable(variant.id, index) { mutableIntStateOf(0) }
    var firstPhoto by rememberSaveable(variant.id, index) { mutableIntStateOf(0) }
    BackHandler(ingredients) { ingredients = false }
    val amounts = remember(recipe, servings) {
        recipe.ingredients.map { ingredient ->
            val scaled = scaleIngredientQuantity(ingredient.quantity, servings, recipe.servings)
            val qty = listOfNotNull(scaled?.takeIf { it.signum() > 0 }?.toPlainString()?.replace('.', ','), ingredient.unit.label)
                .joinToString(" ").trim()
            ingredient.name + (if (qty.isEmpty()) "" else "  ·  $qty") +
                (if (ingredient.optional) "  (opcjonalnie)" else "") + yolkHint(ingredient.name, scaled)
        }
    }
    val description = remember(step, recipe, servings, ingredients) {
        if (ingredients) amounts.mapIndexed { i, amount ->
            val note = recipe.ingredients[i].preparation?.takeIf { it.isNotBlank() }?.let { portionText(recipe.id, it, servings, recipe.servings) }
            "•  $amount" + (note?.let { " — $it" } ?: "")
        }.joinToString("\n") else buildString {
            append(portionText(recipe.id, step.instruction, servings, recipe.servings))
            step.temperatureCelsius?.let { if (!step.instruction.contains("$it°")) append("  Ustaw $it°C.") }
            step.tip?.takeIf { it.isNotBlank() }?.let { append("\nWskazówka: $it") }
        }
    }
    val manufacturer = variant.device == PreparationDevice.AIR_FRYER && recipe.id.startsWith("ey8328-")
    val info = buildList {
        add(recipe.methodLabel(variant).ifBlank { variant.device.label })
        if (servings != recipe.servings) {
            if (manufacturer) add(amounts.first())
            add((if (manufacturer) "Dane producenta" else "Czas bazowy") + " dla ${recipe.servings} porcji")
        }
    }.joinToString("   ·   ")
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val screen = ScreenLayout(maxWidth.value, maxHeight.value, density.fontScale)
        val compact = screen.readingWidth < 800
        val narrow = screen.readingWidth < 520
        val short = screen.short
        val gutter = if (narrow || short) 12.dp else 22.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().background(colors.primary)
                .padding(start = if (narrow) 4.dp else 12.dp, end = gutter, top = if (short) 0.dp else 9.dp, bottom = if (short) 0.dp else 9.dp),
                horizontalArrangement = Arrangement.spacedBy(if (narrow) 6.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ if (ingredients) ingredients = false else onExit() },
                    Modifier.semantics { contentDescription = if (ingredients) "Wróć do kroku" else "Wyjdź z gotowania" }) {
                    Box(Modifier.size(38.dp).background(colors.onPrimary.copy(alpha = .12f), CircleShape),
                        contentAlignment = Alignment.Center) {
                        Glyph(if (ingredients) Mark.Back else Mark.Close, color = colors.onPrimary)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(if (ingredients) "Składniki · porcji: $servings" else recipe.title,
                        style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif, color = colors.onPrimary,
                        fontSize = if (narrow || short) 18.sp else 23.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!short && !ingredients) Text(info, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = colors.primaryContainer, style = MaterialTheme.typography.bodyMedium)
                }
                if (!ingredients) {
                    FilledTonalButton({ ingredientPage = 0; ingredients = true }, contentPadding = PaddingValues(horizontal = if (narrow) 9.dp else 16.dp),
                        shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.onPrimary.copy(alpha = .13f), contentColor = colors.onPrimary),
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Składniki, liczba porcji $servings" }) {
                        if (!narrow || screen.readingWidth < 300) {
                            Glyph(Mark.Jar, Modifier.size(19.dp))
                            if (!narrow) Spacer(Modifier.width(7.dp))
                        }
                        if (screen.readingWidth >= 300) Text("Składniki", fontSize = if (narrow) 14.sp else 16.sp)
                        if (!compact) {
                            Spacer(Modifier.width(12.dp))
                            Glyph(Mark.People, Modifier.size(18.dp), colors.primaryContainer)
                            Text(" $servings", fontSize = 16.sp)
                        }
                    }
                }
                val count = variant.steps.size
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (narrow) "${index+1}/$count" else "Krok ${index+1} z $count",
                        color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = if (narrow) 16.sp else 18.sp)
                    val segments = if (narrow) 56.dp else 116.dp
                    Row(Modifier.padding(top = 5.dp).width(segments).height(5.dp)
                        .semantics { progressBarRangeInfo = ProgressBarRangeInfo((index + 1f) / count, 0f..1f) },
                        horizontalArrangement = Arrangement.spacedBy(if (narrow) 2.dp else 4.dp)) {
                        val track = colors.onPrimary.copy(alpha = .28f)
                        if (count <= 12) repeat(count) { i ->
                            Box(Modifier.weight(1f).fillMaxHeight().background(if (i <= index) colors.tertiaryContainer else track, CircleShape))
                        } else Box(Modifier.fillMaxSize().background(track, CircleShape)) {
                            Box(Modifier.fillMaxWidth((index + 1f) / count).fillMaxHeight().background(colors.tertiaryContainer, CircleShape))
                        }
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val verticalGap = if (short) 6.dp else 12.dp
                val barHeight = if (screen.stackedTimer) 124.dp else if (short) 58.dp else 80.dp
                val space = maxHeight - barHeight - verticalGap * 2
                val showPhotos = !ingredients && !recipe.isUserCreated && space >= 128.dp
                val textSpace = if (showPhotos) (space * .55f).coerceAtMost(space - 76.dp) else space
                val maxPx = with(density) { textSpace.roundToPx() }.coerceAtLeast(1)
                val width = (constraints.maxWidth - 2 * with(density) { gutter.roundToPx() }).coerceAtLeast(1)
                val measure = rememberTextMeasurer()
                val base = MaterialTheme.typography.bodyLarge
                val candidates = when {
                    ingredients -> listOf(20,18)
                    short || narrow -> listOf(21,19,17)
                    else -> listOf(26,24,22,20,19)
                }
                val layout = remember(description, width, maxPx, measure, candidates, base) {
                    fun fontStyle(size: Int) = base.copy(fontSize = size.sp, lineHeight = (size * 1.28f).sp,
                        fontWeight = FontWeight.Medium, letterSpacing = 0.sp,
                        textAlign = if (ingredients || compact) TextAlign.Start else TextAlign.Center,
                        lineBreak = if (ingredients || compact) LineBreak.Simple else LineBreak.Heading)
                    fun measured(value: String, style: TextStyle) =
                        measure.measure(value, style, constraints = Constraints(maxWidth = width))
                    val style = candidates.map(::fontStyle).firstOrNull { measured(description, it).size.height <= maxPx }
                    if (style != null) style to listOf(description)
                    else {
                        val small = fontStyle(candidates.last())
                        small to readingPages(description) { remaining ->
                            val text = measured(remaining, small)
                            val line = (text.lineCount - 1 downTo 0).firstOrNull { text.getLineBottom(it) <= maxPx } ?: 0
                            text.getLineEnd(line)
                        }
                    }
                }
                val pages = layout.second
                val page = (if (ingredients) ingredientPage else textPage).coerceIn(pages.indices)
                val continuation = page < pages.lastIndex
                val last = index == variant.steps.lastIndex
                val back: () -> Unit = {
                    if (ingredients) ingredientPage = (page - 1).coerceAtLeast(0)
                    else if (page > 0) textPage = page - 1
                    else position = (index - 1).coerceAtLeast(0)
                }
                val forward: () -> Unit = {
                    when {
                        ingredients && continuation -> ingredientPage = page + 1
                        ingredients -> ingredients = false
                        continuation -> textPage = page + 1
                        last -> onExit()
                        else -> position = index + 1
                    }
                }
                Column(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxWidth().padding(vertical = verticalGap, horizontal = gutter),
                        verticalArrangement = if (showPhotos || ingredients) Arrangement.Top else Arrangement.Center) {
                        Text(pages[page], modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                            style = layout.first, color = colors.onSurface)
                        if (showPhotos) {
                            Spacer(Modifier.height(verticalGap))
                            key(variant.id, index) {
                                StepImages(recipe.id, variant, index, firstPhoto, { firstPhoto = it }, Modifier.weight(1f).fillMaxWidth())
                            }
                        }
                    }
                    val buttonText = when {
                        continuation -> "Czytaj dalej"
                        ingredients -> "Wróć do kroku"
                        last -> "Zakończ"
                        else -> "Następny krok"
                    }
                    val activeBack = page > 0 || (!ingredients && index > 0)
                    Column(Modifier.fillMaxWidth().height(barHeight).background(colors.surface).padding(horizontal = gutter), verticalArrangement = Arrangement.Center) {
                        if (screen.stackedTimer) Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                            TimerBar(step, timer, setTimer, variant.steps.getOrNull(index + 1)?.instruction, screen.compactTimer)
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val nav = when {
                                screen.stackedTimer -> Modifier.weight(1f)
                                short -> Modifier.width(if (screen.compactButtons) 86.dp else 146.dp)
                                else -> Modifier.width(202.dp * density.fontScale.coerceAtLeast(1f))
                            }
                            OutlinedButton(back, nav.height(if (short) 48.dp else 56.dp),
                                shape = RoundedCornerShape(16.dp), enabled = activeBack, contentPadding = PaddingValues(horizontal = 6.dp)) {
                                if (screen.compactButtons) Glyph(Mark.Back, Modifier.semantics { contentDescription = "Wstecz" })
                                else {
                                    if (!short) { Glyph(Mark.Back); Spacer(Modifier.width(8.dp)) }
                                    Text("Wstecz", fontSize = 17.sp)
                                }
                            }
                            if (!screen.stackedTimer) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TimerBar(step, timer, setTimer, variant.steps.getOrNull(index + 1)?.instruction, screen.compactTimer)
                            }
                            Button(forward, nav.height(if (short) 48.dp else 56.dp), shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                                if (screen.compactButtons) {
                                    Glyph(if (last && !continuation && !ingredients) Mark.Check else if (ingredients && !continuation) Mark.Back else Mark.Next,
                                        Modifier.semantics { contentDescription = buttonText })
                                    if (pages.size > 1 && (!short || density.fontScale <= 1.15f)) Text(" ${page+1}/${pages.size}", fontSize = 12.sp)
                                } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(buttonText, fontSize = if (short || narrow) 14.sp else 17.sp, fontWeight = FontWeight.Bold,
                                        lineHeight = if (short || narrow) 16.sp else 20.sp, textAlign = TextAlign.Center)
                                    if (pages.size > 1) Text("Część ${page+1} z ${pages.size}", fontSize = 12.sp, lineHeight = 14.sp)
                                }
                                if (!short && !narrow) { Spacer(Modifier.width(8.dp)); Glyph(if (last && !continuation && !ingredients) Mark.Check else Mark.Next) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Frame(val path: String, val label: String, val variant: String?, val ratio: Float = 1f)

@Composable
private fun StepImages(recipeId: String, variant: PreparationVariant, index: Int, first: Int, select: (Int) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val frames by produceState<List<Frame>?>(null, recipeId, index, variant.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val rows = StepIndex.forStep(context, recipeId, variant.device, index)
                (rows.filter { it.variant == null } + rows.filter { it.variant == variant.id }).distinctBy { it.path }.map { frame ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    runCatching { pl.ksiazkakucharska.update.CatalogFiles.open(context,frame.path).use { BitmapFactory.decodeStream(it, null, bounds) } }
                    if (bounds.outWidth > 0 && bounds.outHeight > 0)
                        frame.copy(ratio = bounds.outWidth.toFloat() / bounds.outHeight) else frame
                }
            }.getOrElse { emptyList() }
        }
    }
    BoxWithConstraints(modifier,
        contentAlignment = Alignment.Center) {
        val images = frames
        when {
            images == null -> CircularProgressIndicator()
            images.isEmpty() -> Text("Brak ilustracji tego kroku")
            else -> {
                val group = framesPerPage(images.size, maxWidth.value.toInt())
                val start = first.coerceIn(images.indices) / group * group
                val end = minOf(start + group, images.size)
                val multiple = images.size > group
                val caption = if (multiple) with(LocalDensity.current) { 21.sp.toDp() } else 0.dp
                Row(Modifier.fillMaxSize().padding(bottom = caption), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (multiple) GalleryArrow(false, start > 0) { select(start - group) }
                    // Preserve the whole frame. Equal height lets wide and tall photos share one baseline.
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        val groupImages = images.subList(start, end)
                        val gap = 14.dp
                        val combined = groupImages.sumOf { it.ratio.toDouble() }.toFloat()
                        val rowWidth = minOf(maxWidth, maxHeight * combined + gap * (groupImages.size - 1))
                        Row(Modifier.width(rowWidth), horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.CenterVertically) {
                            for (i in start until end) {
                                val picture = images[i]
                                AssetPhoto(picture.path, "Ilustracja ${i+1} z ${images.size}. ${picture.label}",
                                    Modifier.weight(picture.ratio).aspectRatio(picture.ratio).clip(RoundedCornerShape(18.dp)),
                                    if (group > 1) 720 else 960, fit = true)
                            }
                        }
                    }
                    if (multiple) GalleryArrow(true, end < images.size) { select(end) }
                }
                if (multiple) {
                    val single = start + 1 == end
                    val label = if (single) "Zdjęcie ${start + 1}" else "Zdjęcia ${start + 1}–$end"
                    Text("$label z ${images.size}", Modifier.align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun GalleryArrow(next: Boolean, enabled: Boolean, action: () -> Unit) {
    FilledTonalIconButton(action, enabled = enabled, modifier = Modifier.size(48.dp).semantics {
        contentDescription = if (next) "Kolejne zdjęcia" else "Poprzednie zdjęcia"
    }) { Glyph(if (next) Mark.Next else Mark.Back) }
}

internal fun resetStepIndex() = StepIndex.clear()

private object StepIndex {
    @Synchronized fun clear() { entries = null }
    private var entries: Map<String, List<Frame>>? = null

    @Synchronized
    fun forStep(context: android.content.Context, id: String, device: PreparationDevice, index: Int): List<Frame> {
        val byKey = entries ?: run {
            val data = pl.ksiazkakucharska.update.CatalogFiles.open(context,"step-photo-assignments.json").bufferedReader().use { JSONArray(it.readText()) }
            val map = mutableMapOf<String, MutableList<Frame>>()
            for (i in 0 until data.length()) {
                val row = data.getJSONObject(i)
                val k = "${row.getString("recipeId")}|${row.getString("deviceKind")}|${row.getInt("stepIndex")}"
                val variant = if (row.isNull("variantId")) null else row.getString("variantId")
                map.getOrPut(k) { mutableListOf() }.add(Frame(row.getString("path"), row.optString("label"), variant))
            }
            map.also { entries = it }
        }
        return byKey["$id|${device.name}|$index"].orEmpty()
    }
}
