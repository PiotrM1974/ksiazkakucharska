package pl.ksiazkakucharska.data.demo

import java.math.BigDecimal
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.DeviceSetting
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.MediaSource
import pl.ksiazkakucharska.domain.catalog.MediaUsageStatus
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeCategory
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.RecipeSource
import pl.ksiazkakucharska.domain.catalog.RecipeStep

private const val TEFAL_MANUAL =
    "https://tefal.ru/sites/default/files/product_instructions/documents/5759_aerogril-tefal-easy-fry-infrared-ey8328e0_instrukciya-po-ispolzovaniyu.pdf"

private fun amount(
    name: String,
    quantity: String? = null,
    unit: IngredientUnit = IngredientUnit.CUSTOM,
    preparation: String? = null,
    optional: Boolean = false,
) = RecipeIngredient(name, quantity?.let(::BigDecimal), unit, preparation, optional)

private fun step(order: Int, text: String, minutes: Int? = null, tip: String? = null) =
    RecipeStep(order, text, durationMinutes = minutes, tip = tip)

private fun tefalSource(section: String) = RecipeSource(
    title = "Instrukcja producenta Tefal Easy Fry Infrared EY8328E0 — $section",
    url = TEFAL_MANUAL,
    publisher = "Tefal",
    accessDate = "2026-12-08",
    verificationNote = "Ustawienia przepisano z tabeli producenta; nie testowano na domowym egzemplarzu.",
)


private fun tefalVariant(
    id: String,
    title: String,
    mode: String,
    quantity: String,
    minutes: Int,
    temperature: Int,
    section: String,
    minMinutes: Int? = null,
    maxMinutes: Int? = null,
    crispyFinish: String = "Nie",
    flipOrShake: String = "Nie podano",
    steps: List<RecipeStep>,
) = PreparationVariant(
    id = id,
    device = PreparationDevice.AIR_FRYER,
    title = title,
    totalMinutes = minutes,
    minimumMinutes = minMinutes,
    maximumMinutes = maxMinutes,
    temperatureCelsius = temperature,
    deviceModel = "Tefal Easy Fry Infrared EY8328E0",
    verification = PreparationVerification.SOURCE_SUPPORTED,
    settings = listOf(
        DeviceSetting("Program", mode),
        DeviceSetting("Ilość z tabeli producenta", quantity),
        DeviceSetting("Crispy Finish", crispyFinish),
        DeviceSetting("Obrócenie / potrząśnięcie", flipOrShake),
    ),
    steps = steps,
    source = tefalSource(section),
)

private val householdDraft = RecipeSource(
    title = "Opracowanie demonstracyjne",
    publisher = "Książka Kucharska",
    accessDate = "2026-12-08",
    verificationNote = "Przykładowy wpis do budowy interfejsu; przed użyciem należy sprawdzić ilości i przebieg.",
)

private val aglioSource = RecipeSource(
    title = "Spaghetti aglio e olio",
    url = "https://www.bbcgoodfood.com/recipes/spaghetti-aglio-e-olio",
    publisher = "BBC Good Food",
    accessDate = "2026-12-08",
    verificationNote = "Porcje, składniki i 3/12 minut oparte na źródle; kroki w języku polskim są skróconą parafrazą. Brak testu domowego.",
)

private val pancakeSource = RecipeSource(
    title = "Classic pancakes",
    url = "https://www.bbcgoodfood.com/recipes/classic-pancakes",
    publisher = "BBC Good Food",
    accessDate = "2026-12-08",
    verificationNote = "Podstawowe proporcje, wydajność 8 sztuk i czas 30 minut oparte na źródle; kroki parafrazowane.",
)

private fun householdVariant(
    id: String,
    device: PreparationDevice,
    title: String,
    minutes: Int,
    steps: List<RecipeStep>,
    verification: PreparationVerification = PreparationVerification.NEEDS_HOME_TRIAL,
    source: RecipeSource = householdDraft,
) = PreparationVariant(
    id = id,
    device = device,
    title = title,
    totalMinutes = minutes,
    verification = verification,
    steps = steps,
    source = source,
)

/** Local UI examples. Only EY8328 settings are manufacturer-sourced; none are marked device-tested. */
private val baseDemoRecipes = listOf(
    Recipe(
        id = "tomato-soup-demo", title = "Zupa pomidorowa z ryżem",
        description = "Domowa zupa na pomidorach, z ryżem gotowanym osobno.",
        category = RecipeCategory.SOUP, cuisines = setOf(Cuisine.POLISH), servings = 4,
        preparationMinutes = 15, cookingMinutes = 30,
        ingredients = listOf(
            amount("Pomidory krojone", "800", IngredientUnit.GRAM),
            amount("Bulion warzywny", "1000", IngredientUnit.MILLILITER),
            amount("Ryż", "160", IngredientUnit.GRAM),
            amount("Marchew", "1", IngredientUnit.PIECE),
            amount("Śmietanka", "100", IngredientUnit.MILLILITER, optional = true),
            amount("Sól i pieprz", unit = IngredientUnit.TO_TASTE),
        ),
        preparationVariants = listOf(householdVariant(
            "tomato-soup-pot", PreparationDevice.POT, "Garnek", 45,
            listOf(
                step(1, "Ugotuj ryż według instrukcji z opakowania i odstaw."),
                step(2, "Marchew pokrój w drobną kostkę. W garnku zagotuj bulion z pomidorami i marchewką."),
                step(3, "Gotuj łagodnie, aż marchew będzie miękka. Dopraw solą i pieprzem."),
                step(4, "Dodaj śmietankę, jeśli jej używasz. Podawaj z ryżem."),
            ),
        )),
        sources = listOf(householdDraft),
    ),
    Recipe(
        id = "aglio-olio-demo", title = "Spaghetti aglio e olio",
        description = "Makaron z czosnkiem, oliwą i natką pietruszki.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.ITALIAN), servings = 2,
        preparationMinutes = 3, cookingMinutes = 12,
        ingredients = listOf(
            amount("Spaghetti", "200", IngredientUnit.GRAM),
            amount("Oliwa z oliwek", "45", IngredientUnit.MILLILITER),
            amount("Czosnek", "4", IngredientUnit.PIECE),
            amount("Papryczka chili", "0.5", IngredientUnit.PIECE, optional = true),
            amount("Natka pietruszki", "10", IngredientUnit.GRAM),
        ),
        preparationVariants = listOf(
            householdVariant("aglio-pot-pan", PreparationDevice.POT, "Garnek i patelnia", 15,
                listOf(
                    step(1, "Ugotuj spaghetti w osolonej wodzie al dente. Zachowaj kubek wody z gotowania."),
                    step(2, "Na patelni delikatnie podgrzej oliwę z cienko pokrojonym czosnkiem i chili; nie dopuść do zbrązowienia czosnku."),
                    step(3, "Przełóż makaron na patelnię, dodaj kilka łyżek wody z gotowania i wymieszaj."),
                    step(4, "Zdejmij z ognia, dodaj posiekaną natkę i podawaj."),
                ), verification = PreparationVerification