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
                ), verification = PreparationVerification.SOURCE_SUPPORTED, source = aglioSource),
            householdVariant("aglio-pan", PreparationDevice.PAN, "Wykończenie na patelni", 15,
                listOf(
                    step(1, "Ugotuj spaghetti w garnku al dente; zachowaj trochę wody."),
                    step(2, "Na szerokiej patelni podgrzej oliwę i czosnek na małym ogniu, aż zacznie pachnieć."),
                    step(3, "Dodaj makaron, chili według uznania i odrobinę wody z gotowania. Energicznie wymieszaj."),
                    step(4, "Dodaj natkę i podawaj od razu."),
                ), verification = PreparationVerification.SOURCE_SUPPORTED, source = aglioSource),
        ),
        sources = listOf(aglioSource),
    ),
    Recipe(
        id = "crepes-demo", title = "Francuskie naleśniki",
        description = "Cienkie naleśniki z prostego ciasta, do słodkich i wytrawnych dodatków.",
        category = RecipeCategory.BREAKFAST, cuisines = setOf(Cuisine.FRENCH), servings = 8,
        preparationMinutes = 10, cookingMinutes = 20,
        ingredients = listOf(
            amount("Mąka pszenna", "100", IngredientUnit.GRAM),
            amount("Mleko", "300", IngredientUnit.MILLILITER),
            amount("Jajko", "1", IngredientUnit.PIECE),
            amount("Olej", "15", IngredientUnit.MILLILITER),
            amount("Sól", "1", IngredientUnit.PINCH),
        ),
        preparationVariants = listOf(householdVariant(
            "crepes-pan", PreparationDevice.PAN, "Patelnia", 35,
            listOf(
                step(1, "Przesiej mąkę i sól. Dodaj jajko, połowę mleka i ubij gładko, następnie wlej resztę mleka oraz olej."),
                step(2, "Rozgrzej patelnię i rozprowadź odrobinę tłuszczu, nadmiar zlej."),
                step(3, "Wlej cienką porcję ciasta, obracając patelnię, aby pokryło dno."),
                step(4, "Smaż około pół minuty do minuty, odwróć i dosmaż drugą stronę. Powtórz z resztą ciasta."),
            ),
            verification = PreparationVerification.SOURCE_SUPPORTED,
            source = pancakeSource,
        )),
        sources = listOf(pancakeSource),
    ),
    Recipe(
        id = "ratatouille-demo", title = "Ratatouille warzywne",
        description = "Duszone warzywa z pomidorami, cukinią, bakłażanem i ziołami.",
        category = RecipeCategory.MAIN, cuisines = setOf(Cuisine.FRENCH), servings = 4,
        preparationMinutes = 15, cookingMinutes = 35,
        ingredients = listOf(
            amount("Cukinia", "4", IngredientUnit.PIECE),
            amount("Bakłażan", "2", IngredientUnit.PIECE),
            amount("Papryka", "2", IngredientUnit.PIECE),
            amount("Pomidory", "4", IngredientUnit.PIECE),
            amount("Cebula", "1", IngredientUnit.PIECE),
            amount("Oliwa z oliwek", "75", IngredientUnit.MILLILITER),
            amount("Czosnek", "3", IngredientUnit.PIECE),
            amount("Bazylia", "10", IngredientUnit.GRAM),
            amount("Ocet winny czerwony", "15", IngredientUnit.MILLILITER),
            amount("Cukier", "4", IngredientUnit.GRAM),
        ),
        preparationVariants = listOf(PreparationVariant("ratatouille-pan", PreparationDevice.PAN, "Patelnia", 50,
            verification = PreparationVerification.SOURCE_SUPPORTED,
            steps = listOf(
                step(1, "Pokrój bakłażana i cukinię w kawałki, paprykę w kostkę. Sparz pomidory i obierz ze skórki."),
                step(2, "Obsmażaj osobno bakłażana, cukinię i paprykę na części oliwy; odłóż warzywa."),
                step(3, "Na pozostałej oliwie podduś cebulę i czosnek. Dodaj ocet, cukier, pomidory oraz część bazylii."),
                step(4, "Włóż warzywa z powrotem na patelnię i gotuj razem kilka minut. Podaj z pozostałą bazylią."),
            ), source = RecipeSource("Ratatouille", "https://www.bbcgoodfood.com/recipes/ratatouille", "BBC Good Food", "2026-12-08", "Liczba porcji, składniki i 15/35 minut oparte na źródle; kroki skrócone i sparafrazowane. Brak testu domowego."))),
        sources = listOf(RecipeSource("Ratatouille", "https://www.bbcgoodfood.com/recipes/ratatouille", "BBC Good Food", "2026-12-08", "Wariant i ilości zaadaptowane ze źródła; brak testu domowego.")),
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

private fun localDraft(
    id: String,
    title: String,
    description: String,
    category: RecipeCategory,
    cuisine: Cuisine,
    servings: Int,
    preparationMinutes: Int,
    cookingMinutes: Int,
    device: PreparationDevice,
    ingredients: List<RecipeIngredient>,
    instructions: List<String>,
    source: RecipeSource = householdDraft,
    verification: PreparationVerification = PreparationVerification.NEEDS_HOME_TRIAL,
) = Recipe(
    id = id, title = title, description = description, category = category, cuisines = setOf(cuisine),
    servings = servings, preparationMinutes = preparationMinutes, cookingMinutes = cookingMinutes,
    ingredients = ingredients,
    preparationVariants = listOf(PreparationVariant(
        id = "$id-${device.name.lowercase()}", device = device, title = device.label,
        totalMinutes = preparationMinutes + cookingMinutes, verification = verification,
        steps = instructions.mapIndexed { index, text -> step(index + 1, text) }, source = source,
    )),
    sources = listOf(source),
)

private val additionalDraftRecipes = listOf(
    localDraft("polish-potato-pancakes", "Placki ziemniaczane", "Smażone placki z tartych ziemniaków.", RecipeCategory.MAIN, Cuisine.POLISH, 4, 20, 25, PreparationDevice.PAN,
        listOf(amount("Ziemniaki", "1000", IngredientUnit.GRAM), amount("Cebula", "1", IngredientUnit.PIECE), amount("Jajko", "1", IngredientUnit.PIECE), amount("Mąka pszenna", "40", IngredientUnit.GRAM), amount("Olej", "30", IngredientUnit.MILLILITER)),
        listOf("Ziemniaki zetrzyj na tarce, odciśnij nadmiar płynu i zachowaj osiadłą skrobię.", "Dodaj startą cebulę, jajko i mąkę. Wymieszaj; masa ma dać się nakładać łyżką.", "Smaż niewielkie placki na rozgrzanej patelni z obu stron do zrumienienia.", "Odsącz na papierze i podawaj od razu.")),
    localDraft("polish-scrambled-eggs", "Jajecznica ze szczypiorkiem", "Proste śniadanie z jajek smażonych na małym ogniu.", RecipeCategory.BREAKFAST, Cuisine.POLISH, 2, 5, 6, PreparationDevice.PAN,
        listOf(amount("Jajka", "4", IngredientUnit.PIECE), amount("Masło", "10", IngredientUnit.GRAM), amount("Szczypiorek", "10", IngredientUnit.GRAM), amount("Sól", unit = IngredientUnit.TO_TASTE)),
        listOf("Roztrzep jajka widelcem tylko do połączenia białek i żółtek.", "Rozpuść masło na małej patelni na małym ogniu.", "Wlej jajka i mieszaj powoli, zdejmując patelnię z ognia, gdy masa jest jeszcze lekko wilgotna.", "Dopraw, posyp szczypiorkiem i podawaj.")),
    localDraft("polish-oatmeal-apple", "Owsianka z jabłkiem", "Płatki gotowane na mleku z jabłkiem i cynamonem.", RecipeCategory.BREAKFAST, Cuisine.POLISH, 2, 5, 10, PreparationDevice.POT,
        listOf(amount("Płatki owsiane", "100", IngredientUnit.GRAM), amount("Mleko", "400", IngredientUnit.MILLILITER), amount("Jabłko", "1", IngredientUnit.PIECE), amount("Cynamon", "1", IngredientUnit.PINCH)),
        listOf("Wsyp płatki do garnka i wlej mleko.", "Podgrzewaj na małym ogniu, często mieszając, aż płatki zmiękną.", "Jabłko zetrzyj lub pokrój w drobną kostkę.", "Podaj owsiankę z jabłkiem i cynamonem.")),
    localDraft("italian-marinara-pasta", "Makaron z sosem pomidorowym", "Makaron podany z prostym sosem pomidorowym i czosnkiem.", RecipeCategory.MAIN, Cuisine.ITALIAN, 4, 10, 25, PreparationDevice.POT,
        listOf(amount("Makaron", "320", IngredientUnit.GRAM), amount("Pomidory krojone", "400", IngredientUnit.GRAM), amount("Oliwa z oliwek", "20", IngredientUnit.MILLILITER), amount("Czosnek", "2", IngredientUnit.PIECE), amount("Bazylia", "5", IngredientUnit.GRAM)),
        listOf("Ugotuj makaron al dente zgodnie z instrukcją na opakowaniu i zachowaj trochę wody.", "Na patelni podgrzej oliwę i krótko podduś posiekany czosnek.", "Dodaj pomidory, gotuj łagodnie aż sos zgęstnieje, po czym dodaj bazylię.", "Wymieszaj sos z makaronem; w razie potrzeby dodaj łyżkę wody z gotowania.")),
    localDraft("italian-mushroom-risotto", "Risotto z pieczarkami", "Ryż gotowany stopniowo z bulionem i pieczarkami.", RecipeCategory.MAIN, Cuisine.ITALIAN, 4, 10, 30, PreparationDevice.PAN,
        listOf(amount("Ryż arborio", "300", IngredientUnit.GRAM), amount("Pieczarki", "250", IngredientUnit.GRAM), amount("Borowiki suszone", "50", IngredientUnit.GRAM), amount("Bulion warzywny", "1000", IngredientUnit.MILLILITER), amount("Cebula", "1", IngredientUnit.PIECE), amount("Czosnek", "2", IngredientUnit.PIECE), amount("Oliwa z oliwek", "30", IngredientUnit.MILLILITER), amount("Białe wino", "175", IngredientUnit.MILLILITER), amount("Masło", "25", IngredientUnit.GRAM), amount("Natka pietruszki", "10", IngredientUnit.GRAM), amount("Parmezan", "50", IngredientUnit.GRAM)),
        listOf("Zalej suszone grzyby wrzątkiem i odstaw na około 20 minut; płyn zachowaj jako część wywaru.", "Podgrzej bulion. Na patelni podduś cebulę i czosnek na oliwie, dodaj pieczarki i namoczone grzyby.", "Wsyp ryż i mieszaj przez minutę. Wlej wino, a po jego wchłonięciu dolewaj gorący bulion partiami, często mieszając.", "Gdy ryż będzie miękki, lecz sprężysty, zdejmij z ognia, wmieszaj masło i parmezan. Odstaw na kilka minut i podawaj z natką."),
        source = RecipeSource("Mushroom risotto", "https://www.bbcgoodfood.com/recipes/mushroom-risotto", "BBC Good Food", "2026-12-08", "Liczba porcji, składniki i czas przygotowania opracowane na podstawie źródła; polskie kroki są parafrazą. Wariant nie był testowany w domu."),
        verification = PreparationVerification.SOURCE_SUPPORTED),
    localDraft("french-onion-soup", "Francuska zupa cebulowa", "Długo duszona cebula z bulionem; zapiekana grzanka jest opcjonalna.", RecipeCategory.SOUP, Cuisine.FRENCH, 4, 15, 50, PreparationDevice.POT,
        listOf(amount("Cebula", "700", IngredientUnit.GRAM), amount("Masło", "30", IngredientUnit.GRAM), amount("Bulion wołowy", "1000", IngredientUnit.MILLILITER), amount("Chleb", "4", IngredientUnit.PIECE), amount("Ser gruyère", "80", IngredientUnit.GRAM, optional = true)),
        listOf("Cebulę pokrój w cienkie półplasterki.", "Duś cebulę na małym ogniu z masłem, mieszając regularnie, aż będzie miękka i złocista.", "Wlej bulion i gotuj łagodnie, aby smaki się połączyły. Dopraw do smaku.", "Podawaj z grzanką; ser na grzance jest dodatkiem opcjonalnym.")),
    localDraft("mexican-bean-chili", "Chili z fasolą", "Gulasz z fasoli, pomidorów i przypraw.", RecipeCategory.MAIN, Cuisine.MEXICAN, 4, 15, 35, PreparationDevice.POT,
        listOf(amount("Fasola czerwona", "400", IngredientUnit.GRAM), amount("Pomidory krojone", "400", IngredientUnit.GRAM), amount("Cebula", "1", IngredientUnit.PIECE), amount("Papryka", "1", IngredientUnit.PIECE), amount("Kukurydza", "150", IngredientUnit.GRAM), amount("Olej", "15", IngredientUnit.MILLILITER)),
        listOf("Posiekaj cebulę i pokrój paprykę.", "Na oleju podduś cebulę z papryką, aż zmiękną.", "Dodaj pomidory, odsączoną fasolę i kukurydzę. Wymieszaj.", "Gotuj bez przykrycia na małym ogniu, mieszając, aż sos zgęstnieje. Dopraw do smaku.")),
    localDraft("indian-red-lentil-dal", "Dal z czerwonej soczewicy", "Gęsta potrawa z soczewicy z pomidorami i mlekiem kokosowym.", RecipeCategory.MAIN, Cuisine.INDIAN, 4, 10, 30, PreparationDevice.POT,
        listOf(amount("Soczewica czerwona", "250", IngredientUnit.GRAM), amount("Pomidory krojone", "400", IngredientUnit.GRAM), amount("Mleko kokosowe", "200", IngredientUnit.MILLILITER), amount("Cebula", "1", IngredientUnit.PIECE), amount("Olej", "15", IngredientUnit.MILLILITER)),
        listOf("Przepłucz soczewicę na sicie.", "Na oleju podduś posiekaną cebulę do miękkości.", "Dodaj soczewicę, pomidory i wodę tak, by przykryła składniki. Gotuj, mieszając.", "Gdy soczewica zmięknie, wlej mleko kokosowe i gotuj jeszcze kilka minut. Dopraw.")),
    localDraft("chinese-egg-fried-rice", "Ryż smażony z jajkiem", "Szybkie danie z ugotowanego, ostudzonego ryżu.", RecipeCategory.MAIN, Cuisine.CHINESE, 3, 10, 10, PreparationDevice.PAN,
        listOf(amount("Ryż ugotowany", "450", IngredientUnit.GRAM), amount("Jajka", "2", IngredientUnit.PIECE), amount("Groszek", "100", IngredientUnit.GRAM), amount("Olej", "15", IngredientUnit.MILLILITER), amount("Sos sojowy", "15", IngredientUnit.MILLILITER)),
        listOf("Użyj wcześniej ugotowanego i ostudzonego ryżu; rozdziel grudki widelcem.", "Rozgrzej patelnię lub wok z olejem. Wlej roztrzepane jajka i szybko je zetnij.", "Dodaj ryż i groszek, smaż na mocniejszym ogniu, mieszając.", "Dopraw sosem sojowym i podgrzej całość równomiernie.")),
    localDraft("greek-salad", "Sałatka grecka", "Sałatka z pomidorów, ogórka, oliwek i sera feta.", RecipeCategory.SALAD, Cuisine.MEDITERRANEAN, 4, 15, 0, PreparationDevice.NO_COOKING,
        listOf(amount("Pomidory", "300", IngredientUnit.GRAM), amount("Ogórek", "1", IngredientUnit.PIECE), amount("Ser feta", "150", IngredientUnit.GRAM), amount("Oliwki", "60", IngredientUnit.GRAM), amount("Oliwa z oliwek", "20", IngredientUnit.MILLILITER)),
        listOf("Umyj warzywa; pomidory pokrój na cząstki, a ogórek w grubsze półplasterki.", "Przełóż warzywa i oliwki do miski.", "Dodaj pokruszoną lub pokrojoną fetę.", "Polej oliwą tuż przed podaniem i delikatnie wymieszaj."),
        source = RecipeSource("Greek salad", "https://www.bbcgoodfood.com/recipes/greek-salad", "BBC Good Food", "2026-12-08", "Źródło potwierdza klasyczny skład i 15 minut pracy; ten wariant ma uproszczone ilości."), verification = PreparationVerification.SOURCE_SUPPORTED),
    localDraft("shakshuka", "Szakszuka", "Jajka duszone w pikantnym sosie pomidorowym.", RecipeCategory.BREAKFAST, Cuisine.MEDITERRANEAN, 4, 10, 15, PreparationDevice.PAN,
        listOf(amount("Pomidory krojone", "800", IngredientUnit.GRAM), amount("Czerwona cebula", "2", IngredientUnit.PIECE), amount("Czosnek", "1", IngredientUnit.PIECE), amount("Jajka", "4", IngredientUnit.PIECE), amount("Oliwa z oliwek", "15", IngredientUnit.MILLILITER), amount("Cukier", "4", IngredientUnit.GRAM), amount("Kolendra", "10", IngredientUnit.GRAM), amount("Chili", "1", IngredientUnit.PINCH, optional = true)),
        listOf("Na przykrywanej patelni rozgrzej oliwę i duś cebulę, chili, czosnek i łodyżki kolendry do zmięknięcia.", "Dodaj pomidory i cukier. Gotuj, aż sos zgęstnieje.", "Zrób w sosie zagłębienia i wbij jajka.", "Przykryj patelnię i duś, aż białka się zetną. Posyp kolendrą."),
        source = RecipeSource("Shakshuka", "https://www.bbcgoodfood.com/us/recipes/shakshuka", "BBC Good Food", "2026-12-08", "Źródło podaje cztery jajka, pomidory, oliwę i przygotowanie na patelni; kroki parafrazowane."), verification = PreparationVerification.SOURCE_SUPPORTED),
)

private val secondDraftRecipes = listOf(
    localDraft("polish-buckwheat-mushrooms", "Kasza gryczana z pieczarkami", "Kasza podana z duszonymi pieczarkami i cebulą.", RecipeCategory.MAIN, Cuisine.POLISH, 4, 10, 25, PreparationDevice.PAN,
        listOf(amount("Kasza gryczana", "250", IngredientUnit.GRAM), amount("Pieczarki", "300", IngredientUnit.GRAM), amount("Cebula", "1", IngredientUnit.PIECE), amount("Olej", "15", IngredientUnit.MILLILITER)),
        listOf("Kaszę ugotuj zgodnie z instrukcją na opakowaniu.", "Pokrój cebulę i pieczarki.", "Na patelni rozgrzej olej, podduś cebulę, dodaj pieczarki i smaż aż odparuje płyn.", "Wymieszaj z ugotowaną kaszą i dopraw.")),
    localDraft("spanish-potato-tortilla", "Hiszpańska tortilla ziemniaczana", "Omlet z cienko pokrojonych ziemniaków i jajek.", RecipeCategory.MAIN, Cuisine.MEDITERRANEAN, 4, 15, 30, PreparationDevice.PAN,
        listOf(amount("Ziemniaki", "500", IngredientUnit.GRAM), amount("Jajka", "5", IngredientUnit.PIECE), amount("Cebula", "1", IngredientUnit.PIECE), amount("Oliwa z oliwek", "25", IngredientUnit.MILLILITER)),
        listOf("Ziemniaki pokrój w cienkie plasterki, cebulę w piórka.", "Duś ziemniaki z cebulą na patelni na umiarkowanym ogniu, aż będą miękkie; nie dopuść do przypalenia.", "Ostudź chwilę, połącz z roztrzepanymi jajkami i dopraw.", "Wlej masę na patelnię i smaż pod przykryciem; ostrożnie odwróć lub dopiecz wierzch, aż jajka się zetną.")),
    localDraft("american-pancakes", "Puszyste placuszki", "Grubsze placuszki smażone na patelni, podawane z owocami.", RecipeCategory.BREAKFAST, Cuisine.AMERICAN, 4, 10, 20, PreparationDevice.PAN,
        listOf(amount("Mąka pszenna", "200", IngredientUnit.GRAM), amount("Mleko", "250", IngredientUnit.MILLILITER), amount("Jajko", "1", IngredientUnit.PIECE), amount("Cukier", "20", IngredientUnit.GRAM), amount("Olej", "10", IngredientUnit.MILLILITER)),
        listOf("Wymieszaj mąkę z cukrem i proszkiem do pieczenia.", "Dodaj mleko i jajko; mieszaj krótko, tylko do połączenia składników.", "Rozgrzej lekko natłuszczoną patelnię i nakładaj małe porcje ciasta.", "Smaż do pojawienia się pęcherzyków na powierzchni, odwróć i dosmaż.")),
    localDraft("thai-coconut-chicken-curry", "Kokosowe curry z kurczakiem", "Kurczak duszony w mleku kokosowym z warzywami i pastą curry.", RecipeCategory.MAIN, Cuisine.THAI, 4, 15, 25, PreparationDevice.POT,
        listOf(amount("Filety z piersi kurczaka", "500", IngredientUnit.GRAM), amount("Mleko kokosowe", "400", IngredientUnit.MILLILITER), amount("Papryka", "1", IngredientUnit.PIECE), amount("Pasta curry", "25", IngredientUnit.GRAM), amount("Ryż", "250", IngredientUnit.GRAM)),
        listOf("Ugotuj ryż osobno według instrukcji z opakowania.", "Pokrój kurczaka i paprykę. W garnku lub głębokiej patelni podgrzej pastę curry.", "Dodaj kurczaka i mieszaj aż zewnętrzna powierzchnia zmieni kolor.", "Wlej mleko kokosowe, dodaj paprykę i duś do pełnego ugotowania kurczaka. Podawaj z ryżem.")),
    localDraft("indian-chickpea-curry", "Curry z ciecierzycy", "Ciecierzyca w pomidorowym sosie z przyprawami.", RecipeCategory.MAIN, Cuisine.INDIAN, 4, 10, 25, PreparationDevice.POT,
        listOf(amount("Ciecierzyca ugotowana", "400", IngredientUnit.GRAM), amount("Pomidory krojone", "400", IngredientUnit.GRAM), amount("Cebula", "1", IngredientUnit.PIECE), amount("Olej", "15", IngredientUnit.MILLILITER), amount("Ryż", "250", IngredientUnit.GRAM)),
        listOf("Ugotuj ryż zgodnie z instrukcją na opakowaniu.", "Posiekaj cebulę i podduś ją na oleju do miękkości.", "Dodaj pomidory oraz odsączoną ciecierzycę i wymieszaj.", "Gotuj łagodnie, aż sos zgęstnieje, dopraw przyprawami i podawaj z ryżem.")),
    localDraft("japanese-miso-tofu-soup", "Zupa miso z tofu", "Lekka zupa z pastą miso, tofu i glonami wakame.", RecipeCategory.SOUP, Cuisine.JAPANESE, 4, 10, 10, PreparationDevice.POT,
        listOf(amount("Tofu naturalne", "200", IngredientUnit.GRAM), amount("Pasta miso", "40", IngredientUnit.GRAM), amount("Woda", "1000", IngredientUnit.MILLILITER), amount("Wakame suszone", "5", IngredientUnit.GRAM), amount("Szczypiorek", "10", IngredientUnit.GRAM)),
        listOf("Zalej wakame wodą zgodnie z opisem na opakowaniu i odstaw do nawodnienia.", "Podgrzej wodę; nie doprowadzaj do gwałtownego wrzenia.", "Rozprowadź pastę miso w niewielkiej ilości gorącej wody i wlej do garnka.", "Dodaj pokrojone tofu i wakame, delikatnie podgrzej. Posyp szczypiorkiem.")),
    localDraft("french-quiche-lorraine", "Quiche z boczkiem", "Tarta z jajecznym nadzieniem i boczkiem; czas pieczenia wymaga próby w konkretnym piekarniku.", RecipeCategory.BAKING, Cuisine.FRENCH, 6, 20, 40, PreparationDevice.OVEN,
        listOf(amount("Ciasto kruche", "250", IngredientUnit.GRAM), amount("Jajka", "3", IngredientUnit.PIECE), amount("Śmietanka", "200", IngredientUnit.MILLILITER), amount("Boczek", "120", IngredientUnit.GRAM), amount("Ser gruyère", "80", IngredientUnit.GRAM)),
        listOf("Wyłóż formę ciastem i ponakłuwaj spód widelcem.", "Podpiecz spód do lekkiego zrumienienia; czas i temperaturę dostosuj do opakowania ciasta.", "Podsmaż boczek i rozłóż na spodzie razem z serem.", "Wymieszaj jajka ze śmietanką, wlej do formy i piecz do ścięcia nadzienia. Sprawdź środek przed podaniem.")),
    localDraft("italian-caprese-salad", "Sałatka caprese", "Pomidory z mozzarellą, bazylią i oliwą.", RecipeCategory.SALAD, Cuisine.ITALIAN, 2, 10, 0, PreparationDevice.NO_COOKING,
        listOf(amount("Pomidory", "300", IngredientUnit.GRAM), amount("Mozzarella", "200", IngredientUnit.GRAM), amount("Bazylia", "10", IngredientUnit.GRAM), amount("Oliwa z oliwek", "15", IngredientUnit.MILLILITER)),
        listOf("Umyj pomidory i bazylię.", "Pokrój pomidory i mozzarellę na plastry.", "Ułóż naprzemiennie na talerzu.", "Dodaj liście bazylii, polej oliwą i podawaj.")),
    localDraft("polish-beet-soup", "Zupa buraczkowa", "Zupa z buraków i warzyw korzeniowych.", RecipeCategory.SOUP, Cuisine.POLISH, 4, 15, 45, PreparationDevice.POT,
        listOf(amount("Buraki", "500", IngredientUnit.GRAM), amount("Bulion warzywny", "1000", IngredientUnit.MILLILITER), amount("Marchew", "1", IngredientUnit.PIECE), amount("Cebula", "1", IngredientUnit.PIECE), amount("Sok z cytryny", "15", IngredientUnit.MILLILITER)),
        listOf("Buraki obierz i zetrzyj na tarce, marchew pokrój.", "Włóż warzywa do garnka i zalej bulionem.", "Gotuj łagodnie do miękkości buraków.", "Dopraw sokiem z cytryny i przyprawami; podawaj samą lub z dodatkiem.")),
    localDraft("mediterranean-baked-salmon", "Łosoś pieczony z warzywami", "Filet pieczony z warzywami; sprawdź czas dla grubości kawałka i swojego piekarnika.", RecipeCategory.MAIN, Cuisine.MEDITERRANEAN, 4, 15, 20, PreparationDevice.OVEN,
        listOf(amount("Filety z łososia", "500", IngredientUnit.GRAM), amount("Cukinia", "1", IngredientUnit.PIECE), amount("Pomidory", "200", IngredientUnit.GRAM), amount("Oliwa z oliwek", "15", IngredientUnit.MILLILITER), amount("Cytryna", "1", IngredientUnit.PIECE)),
        listOf("Rozgrzej piekarnik do temperatury zalecanej dla używanej metody pieczenia.", "Pokrój warzywa i ułóż w naczyniu, skrop oliwą.", "Połóż łososia na warzywach, dodaj cytrynę i przyprawy.", "Piecz do odpowiedniego ścięcia ryby; sprawdź środek i dostosuj czas do grubości filetu.")),
    localDraft("bbc-real-tomato-soup", "Kremowa zupa pomidorowa", "Zupa z pomidorów z mlekiem i bazylią.", RecipeCategory.SOUP, Cuisine.OTHER, 4, 5, 25, PreparationDevice.POT,
        listOf(amount("Oliwa z oliwek", "30", IngredientUnit.MILLILITER), amount("Cebula", "1", IngredientUnit.PIECE), amount("Czosnek", "1", IngredientUnit.PIECE), amount("Koncentrat pomidorowy", "15", IngredientUnit.GRAM), amount("Pomidory krojone", "400", IngredientUnit.GRAM), amount("Bazylia", "10", IngredientUnit.GRAM), amount("Mleko", "600", IngredientUnit.MILLILITER), amount("Soda oczyszczona", "1", IngredientUnit.PINCH)),
        listOf("Na oliwie podduś posiekaną cebulę i czosnek do miękkości.", "Dodaj koncentrat pomidorowy, pomidory oraz bazylię. Doprowadź do wrzenia i gotuj łagodnie około 15 minut.", "Jeśli chcesz gładką zupę, zmiksuj ją blenderem.", "Rozprowadź sodę w odrobinie mleka, wlej do zupy razem z resztą mleka. Podgrzej, nie przypalając."),
        source = RecipeSource("Real tomato soup", "https://www.bbcgoodfood.com/recipes/real-tomato-soup", "BBC Good Food", "2026-12-08", "Składniki i czas 5/25 minut oparte na źródle; kroki w języku polskim są parafrazą."), verification = PreparationVerification.SOURCE_SUPPORTED),
    localDraft("bbc-chilli-con-carne", "Chili con carne", "Duszone mięso wołowe z fasolą i pomidorami.", RecipeCategory.MAIN, Cuisine.MEXICAN, 4, 10, 60, PreparationDevice.POT,
        listOf(amount("Cebula", "1", IngredientUnit.PIECE), amount("Papryka", "1", IngredientUnit.PIECE), amount("Czosnek", "2", IngredientUnit.PIECE), amount("Olej", "15", IngredientUnit.MILLILITER), amount("Wołowina mielona", "500", IngredientUnit.GRAM), amount("Pomidory krojone", "400", IngredientUnit.GRAM), amount("Fasola czerwona", "410", IngredientUnit.GRAM), amount("Ryż", "240", IngredientUnit.GRAM)),
        listOf("Posiekaj cebulę, paprykę i czosnek.", "Rozgrzej olej w garnku. Podduś cebulę i paprykę, dodaj czosnek oraz przyprawy.", "Dodaj mieloną wołowinę i smaż, rozdrabniając, aż zmieni kolor.", "Dodaj pomidory i odsączoną fasolę. Duś pod przykryciem do zgęstnienia; podawaj z osobno ugotowanym ryżem."),
        source = RecipeSource("Chilli con carne recipe", "https://www.bbcgoodfood.com/recipes/chilli-con-carne-recipe", "BBC Good Food", "2026-12-08", "Porcje, składniki podstawowe i około 10/60 minut na podstawie źródła; polskie kroki są parafrazą."), verification = PreparationVerification.SOURCE_SUPPORTED),
)

val demoRecipes = baseDemoRecipes + additionalDraftRecipes + secondDraftRecipes
