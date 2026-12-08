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

private fun householdVariant(
    id: String,
    device: PreparationDevice,
    title: String,
    minutes: Int,
    steps: List<RecipeStep>,
) = PreparationVariant(
    id = id,
    device = device,
    title = title,
    totalMinutes = minutes,
    verification = PreparationVerification.NEEDS_HOME_TRIAL,
    steps = steps,
    source = householdDraft,
)

/** Local UI examples. Only EY8328 settings are manufacturer-sourced; none are marked device-tested. */
val demoRecipes = listOf(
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
        preparationMinutes = 10, cookingMinutes = 15,
        ingredients = listOf(
            amount("Spaghetti", "200", IngredientUnit.GRAM),
            amount("Oliwa z oliwek", "45", IngredientUnit.MILLILITER),
            amount("Czosnek", "3", IngredientUnit.PIECE),
            amount("Płatki chili", "1", IngredientUnit.TEASPOON, optional = true),
            amount("Natka pietruszki", "10", IngredientUnit.GRAM),
            amount("Sól", unit = IngredientUnit.TO_TASTE),
        ),
        preparationVariants = listOf(
            householdVariant("aglio-pot-pan", PreparationDevice.POT, "Garnek i patelnia", 25,
                listOf(
                    step(1, "Ugotuj spaghetti w osolonej wodzie al dente. Zachowaj kubek wody z gotowania."),
                    step(2, "Na patelni delikatnie podgrzej oliwę z cienko pokrojonym czosnkiem i chili; nie dopuść do zbrązowienia czosnku."),
                    step(3, "Przełóż makaron na patelnię, dodaj kilka łyżek wody z gotowania i wymieszaj."),
                    step(4, "Zdejmij z ognia, dodaj posiekaną natkę i podawaj."),
                )),
            householdVariant("aglio-pan", PreparationDevice.PAN, "Wykończenie na patelni", 20,
                listOf(
                    step(1, "Ugotuj spaghetti w garnku al dente; zachowaj trochę wody."),
                    step(2, "Na szerokiej patelni podgrzej oliwę i czosnek na małym ogniu, aż zacznie pachnieć."),
                    step(3, "Dodaj makaron, chili według uznania i odrobinę wody z gotowania. Energicznie wymieszaj."),
                    step(4, "Dodaj natkę i podawaj od razu."),
                )),
        ),
        sources = listOf(householdDraft),
    ),
    Recipe(
        id = "crepes-demo", title = "Francuskie naleśniki",
        description = "Cienkie naleśniki z prostego ciasta, do słodkich i wytrawnych dodatków.",
        category = RecipeCategory.BREAKFAST, cuisines = setOf(Cuisine.FRENCH), servings = 4,
        preparationMinutes = 10, cookingMinutes = 25,
        ingredients = listOf(
            amount("Mąka pszenna", "200", IngredientUnit.GRAM),
            amount("Mleko", "300", IngredientUnit.MILLILITER),
            amount("Jajka", "2", IngredientUnit.PIECE),
            amount("Masło roztopione", "25", IngredientUnit.GRAM),
            amount("Sól", "1", IngredientUnit.PINCH),
        ),
        preparationVariants = listOf(householdVariant(
            "crepes-pan", PreparationDevice.PAN, "Patelnia", 35,
            listOf(
                step(1, "Wymieszaj mąkę, mleko, jajka, masło i sól do uzyskania gładkiego ciasta."),
                step(2, "Odstaw ciasto na 10 minut." , 10),
                step(3, "Rozgrzej lekko natłuszczoną patelnię. Wlej cienką porcję ciasta i rozprowadź."),
                step(4, "Smaż do ścięcia brzegów, odwróć i dosmaż drugą stronę. Powtórz z resztą ciasta."),
            ),
        )),
        sources = listOf(householdDraft),
    ),
    Recipe(
        id = "ratatouille-demo", title = "Ratatouille warzywne",
        description = "Duszone warzywa z pomidorami, cukinią, bakłażanem i ziołami.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.FRENCH), servings = 4,
        preparationMinutes = 20, cookingMinutes = 40,
        ingredients = listOf(
            amount("Cukinia", "1", IngredientUnit.PIECE),
            amount("Bakłażan", "1", IngredientUnit.PIECE),
            amount("Papryka", "1", IngredientUnit.PIECE),
            amount("Pomidory", "500", IngredientUnit.GRAM),
            amount("Cebula", "1", IngredientUnit.PIECE),
            amount("Oliwa", "30", IngredientUnit.MILLILITER),
            amount("Tymianek i sól", unit = IngredientUnit.TO_TASTE),
        ),
        preparationVariants = listOf(householdVariant(
            "ratatouille-pot", PreparationDevice.POT, "Garnek lub głęboka patelnia", 60,
            listOf(
                step(1, "Pokrój warzywa w podobnej wielkości kostkę."),
                step(2, "Na oliwie zeszklij cebulę, następnie dodaj bakłażana i paprykę."),
                step(3, "Dodaj cukinię, pomidory i tymianek. Wymieszaj."),
                step(4, "Duś pod przykryciem na małym ogniu do miękkości, mieszając co kilka minut. Dopraw."),
            ),
        )),
        sources = listOf(householdDraft),
    ),
    Recipe(
        id = "ey8328-fries", title = "Frytki mrożone",
        description = "Ustawienia i ilość z tabeli producenta dla urządzenia EY8328E0.",
        category = RecipeCategory.SNACK, cuisines = setOf(Cuisine.OTHER), servings = 3,
        preparationMinutes = 2, cookingMinutes = 22,
        ingredients = listOf(amount("Mrożone frytki", "500", IngredientUnit.GRAM)),
        preparationVariants = listOf(tefalVariant(
            id = "ey8328-fries-air-fryer", title = "Tefal EY8328E0 — Air Fry", mode = "Air Fry",
            quantity = "500 g–1,2 kg z tabeli; 500 g w tym wpisie", minutes = 22, minMinutes = 22, maxMinutes = 40,
            temperature = 180, section = "mrożone frytki", flipOrShake = "Potrząśnij 5 razy",
            steps = listOf(
                step(1, "Wsyp 500 g mrożonych frytek do kosza i rozprowadź równą warstwą."),
                step(2, "Ustaw Air Fry, 180°C. Tabela producenta podaje około 22–40 minut dla 500 g–1,2 kg; sprawdź stopień wypieczenia w trakcie.", 22),
                step(3, "W czasie programu potrząśnij koszem pięć razy zgodnie z tabelą producenta. Użyj uchwytu i odstaw gorący kosz na podkładkę."),
                step(4, "Zakończ pieczenie, gdy frytki są gorące w środku i zarumienione. Większa ilość może wymagać dłuższego czasu."),
            ),
        )),
        sources = listOf(tefalSource("tabela ziemniaków i frytek")),
        mediaSources = listOf(MediaSource("ey8328-fries-placeholder", "Brak zdjęcia potrawy", permissionStatus = MediaUsageStatus.UNVERIFIED, usageNote = "Wyświetlaj oznaczoną grafikę zastępczą.")),
    ),
    Recipe(
        id = "ey8328-chicken", title = "Filety z kurczaka",
        description = "Porcja sześciu filetów z czasem i programem z instrukcji EY8328E0.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.OTHER), servings = 6,
        preparationMinutes = 10, cookingMinutes = 25,
        ingredients = listOf(
            amount("Filety z piersi kurczaka", "6", IngredientUnit.PIECE),
            amount("Olej", "10", IngredientUnit.MILLILITER),
            amount("Sól i pieprz", unit = IngredientUnit.TO_TASTE),
        ),
        preparationVariants = listOf(tefalVariant(
            id = "ey8328-chicken-air-fryer", title = "Tefal EY8328E0 — Roast", mode = "Roast",
            quantity = "6 filetów", minutes = 25, temperature = 180, section = "filety z kurczaka",
            crispyFinish = "Tak",
            steps = listOf(
                step(1, "Osusz filety i lekko posmaruj olejem. Dopraw solą i pieprzem."),
                step(2, "Ułóż filety w koszu bez nakładania ich na siebie."),
                step(3, "Wybierz Roast, ustaw 180°C i 25 minut zgodnie z tabelą producenta. Crispy Finish: Tak.", 25),
                step(4, "Przed podaniem sprawdź najgrubszy filet termometrem: mięso drobiowe powinno osiągnąć co najmniej 74°C w środku. W razie potrzeby dopiecz i ponownie zmierz."),
            ),
        )),
        sources = listOf(tefalSource("filety z kurczaka"), RecipeSource(
            title = "USDA FSIS — bezpieczne temperatury wewnętrzne",
            url = "https://ask.fsis.usda.gov/article/What-is-a-safe-internal-temperature-for-cooking-meat-and-poultry",
            publisher = "USDA Food Safety and Inspection Service", accessDate = "2026-12-08",
            verificationNote = "Podaje bezpieczną temperaturę wewnętrzną drobiu 165°F (73,9°C).",
        )),
        mediaSources = listOf(MediaSource("ey8328-chicken-placeholder", "Brak zdjęcia potrawy", permissionStatus = MediaUsageStatus.UNVERIFIED, usageNote = "Wyświetlaj oznaczoną grafikę zastępczą.")),
    ),
    Recipe(
        id = "ey8328-drumsticks", title = "Udka z kurczaka",
        description = "Wytyczne ilości, programu, temperatury i czasu z instrukcji producenta EY8328E0.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.OTHER), servings = 6,
        preparationMinutes = 10, cookingMinutes = 25,
        ingredients = listOf(amount("Udka z kurczaka", "12", IngredientUnit.PIECE), amount("Sól i pieprz", unit = IngredientUnit.TO_TASTE)),
        preparationVariants = listOf(tefalVariant(
            id = "ey8328-drumsticks-air-fryer", title = "Tefal EY8328E0 — Roast", mode = "Roast",
            quantity = "12 sztuk", minutes = 25, temperature = 200, section = "udka kurczaka",
            steps = listOf(
                step(1, "Osusz udka i dopraw."),
                step(2, "Ułóż je w koszu, pozostawiając miejsce na przepływ powietrza."),
                step(3, "Ustaw Roast, 200°C i 25 minut według tabeli producenta.", 25),
                step(4, "Sprawdź temperaturę wewnętrzną w najgrubszej części przy kości; nie podawaj niedopieczonego drobiu."),
            ),
        )),
        sources = listOf(tefalSource("udka z kurczaka")),
    ),
    Recipe(
        id = "ey8328-salmon", title = "Filety z łososia",
        description = "Ustawienie programu dla pięciu filetów według tabeli EY8328E0.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.OTHER), servings = 5,
        preparationMinutes = 5, cookingMinutes = 10,
        ingredients = listOf(amount("Filety z łososia", "5", IngredientUnit.PIECE), amount("Cytryna", "1", IngredientUnit.PIECE, optional = true), amount("Sól", unit = IngredientUnit.TO_TASTE)),
        preparationVariants = listOf(tefalVariant(
            id = "ey8328-salmon-air-fryer", title = "Tefal EY8328E0 — Air Fry", mode = "Air Fry",
            quantity = "5 filetów", minutes = 10, temperature = 200, section = "filet z łososia", crispyFinish = "Tak",
            steps = listOf(
                step(1, "Osusz filety i delikatnie posól. Ułóż je w koszu skórą do dołu, jeśli mają skórę."),
                step(2, "Ustaw Air Fry, 200°C i około 10 minut dla pięciu filetów, zgodnie z tabelą producenta.", 10),
                step(3, "Sprawdź najgrubszy filet przed podaniem. Czas może zależeć od grubości i temperatury początkowej."),
                step(4, "Podawaj z cytryną."),
            ),
        )),
        sources = listOf(tefalSource("filet z łososia")),
    ),
    Recipe(
        id = "ey8328-sausages", title = "Kiełbaski z frytkownicy",
        description = "Porcja siedmiu sztuk z programu Grill w instrukcji EY8328E0.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.POLISH), servings = 3,
        preparationMinutes = 2, cookingMinutes = 20,
        ingredients = listOf(amount("Kiełbaski", "7", IngredientUnit.PIECE)),
        preparationVariants = listOf(tefalVariant(
            id = "ey8328-sausages-air-fryer", title = "Tefal EY8328E0 — Grill", mode = "Grill",
            quantity = "7 sztuk", minutes = 20, temperature = 200, section = "kiełbaski",
            flipOrShake = "Odwróć w połowie czasu",
            steps = listOf(
                step(1, "Ułóż siedem kiełbasek w koszu."),
                step(2, "Wybierz Grill, 200°C i 20 minut według tabeli producenta.", 20),
                step(3, "W połowie pieczenia odwróć kiełbaski. Zachowaj ostrożność przy wysuwaniu gorącego kosza."),
                step(4, "Sprawdź, czy są gorące w środku i dopieczone zgodnie z informacją na opakowaniu."),
            ),
        )),
        sources = listOf(tefalSource("kiełbaski")),
    ),
    Recipe(
        id = "ey8328-muffins", title = "Muffiny waniliowe",
        description = "Ustawienie Bake dla ośmiu muffinów; potrzebna forma odporna na temperaturę.",
        category = RecipeCategory.DESSERT, cuisines = setOf(Cuisine.OTHER), servings = 8,
        preparationMinutes = 12, cookingMinutes = 15,
        ingredients = listOf(
            amount("Mąka pszenna", "180", IngredientUnit.GRAM), amount("Cukier", "100", IngredientUnit.GRAM),
            amount("Jajko", "1", IngredientUnit.PIECE), amount("Mleko", "120", IngredientUnit.MILLILITER),
            amount("Olej", "60", IngredientUnit.MILLILITER), amount("Proszek do pieczenia", "1", IngredientUnit.TEASPOON),
            amount("Wanilia", "1", IngredientUnit.TEASPOON),
        ),
        preparationVariants = listOf(tefalVariant(
            id = "ey8328-muffins-air-fryer", title = "Tefal EY8328E0 — Bake", mode = "Bake",
            quantity = "8 sztuk", minutes = 15, temperature = 150, section = "muffiny",
            steps = listOf(
                step(1, "Wymieszaj osobno składniki suche i mokre, potem połącz krótko do zaniku suchej mąki."),
                step(2, "Rozdziel ciasto do ośmiu foremek. Nie napełniaj ich po brzegi."),
                step(3, "Ustaw Bake, 150°C i 15 minut według tabeli producenta. Używaj formy przeznaczonej do pieczenia w tym urządzeniu.", 15),
                step(4, "Sprawdź środek patyczkiem; w razie potrzeby piecz krótko dłużej i ponownie sprawdź."),
            ),
        )),
        sources = listOf(tefalSource("muffiny")),
    ),
)
