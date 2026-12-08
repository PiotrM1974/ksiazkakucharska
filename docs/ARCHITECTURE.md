# Architektura

## Zakres

Lokalna, natywna aplikacja Android dla tabletu Samsung Galaxy Tab A9/A9+. Dokładnego modelu nie potwierdzono przez ADB; UI musi dopasowywać się do szerokości ekranu i rozmiaru tekstu. Tefal Easy Fry Infrared EY8328 ma osobny status weryfikacji dla ustawień każdego przepisu.

## Warstwy

1. **UI Compose** — obecnie szkielet startu i filtry. Docelowo katalog, szczegóły, tryb gotowania, spiżarnia, wyniki dopasowania, zakupy, moje przepisy i ustawienia. Szeroki ekran może pokazać nawigację boczną i układ listy ze szczegółami.
2. **Domena** — `RecipeCatalog.kt` definiuje kategorie i kuchnie (wiele kuchni na przepis), urządzenia, podsumowania i filtrowanie kategorii, kuchni, urządzenia oraz czasu.
3. **Dane** — lokalna baza Room (`CookbookDatabase`) i `RecipeDao`. Oddzielne tabele przechowują przepis, relację przepis–kuchnia, składniki, wariant urządzenia, ustawienia urządzenia, kroki oraz źródła. Usunięcie przepisu kaskadowo usuwa jego dane zależne. Czas i temperatura należą do konkretnego wariantu; wariant nie może dziedziczyć instrukcji innej metody.

## Model domenowy i trwały

`Recipe` zawiera nazwę, opis, kategorię, wiele kuchni, porcje, czasy, składniki, szczegółowe warianty i źródła. Każdy `PreparationVariant` ma własne urządzenie, parametry, opcjonalne ustawienia oraz pełną sekwencję kroków. `RecipeSource` zachowuje adres, wydawcę, datę sprawdzenia, status/weryfikację i warunki użycia.

Room 1.0 zawiera tabele `recipes`, `recipe_cuisines`, `recipe_ingredients`, `preparation_variants`, `device_settings`, `preparation_steps`, `recipe_sources`. Ilości w tabeli składników zapisuje się jako tekst dziesiętny, aby nie wprowadzać błędów zaokrągleń. Schemat jest eksportowany do `app/schemas`. Przed kolejną zmianą struktury wersja bazy musi wzrosnąć wraz z migracją; nie stosować destrukcyjnego fallbacku, który mógłby usunąć własne dane.

Do dodania pozostają m.in. encje i repozytoria spiżarni, aliasów składników, ulubionych, list zakupów, historii, mediów i kopii użytkownika.

## Reguły katalogu i zawartości

- Baza docelowo możliwie obszerna; nie ma sztywnego limitu liczby pozycji. Do katalogu trafiają tylko rzetelne składniki, kroki, pochodzenie i status sprawdzenia.
- Rodzaj dania, kuchnia, urządzenie, czas i składniki są niezależnymi filtrami. Wybór wielu kuchni oznacza dopasowanie do dowolnej zaznaczonej kuchni, a różne wymiary filtrów łączą się przez AND.
- Każdy wariant ma własny kompletny przepis wykonania. Czasu i temperatury nie kopiuje się między piekarnikiem, air fryerem ani innym urządzeniem.
- Wiarygodność przepisu i warunki użycia zdjęcia są osobnymi informacjami. Zdjęcie bez potwierdzonych praw zastępuje oznaczona grafika zastępcza; fotografia musi przedstawiać właściwe danie.
- Kopie użytkownika mają wersjonowany format; import ma walidować dane przed ich zapisaniem.
- Gotowanie zapisanych dań musi działać offline.
