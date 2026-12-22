# Książka Kucharska

Natywna, polskojęzyczna aplikacja Android dla tabletu Samsung Galaxy Tab A9/A9+. Aplikacja używa Kotlin, Jetpack Compose i Room; zapisane przepisy i dane domowe są przechowywane lokalnie.

## Obecny stan

Wersja 0.2.7 zawiera 411 dań, 419 wariantów i 2260 kroków. Uwzględnia poprawki przeliczeń porcji, filtrów, dopasowania ze spiżarni i minutników. Pliki aplikacji Android i podglądu webowego zawierają zdjęcia potraw i kroków. Informacje o pochodzeniu materiałów i statusie zgód są w [rejestrze mediów](catalog-staging/media/prawa-inwentarz.csv). Część starszych raportów i materiałów z testów urządzenia pozostaje lokalna.

[Wersja 0.2.6](docs/polska50/README.md) zawiera 411 przepisów, w tym 100 polskich. [Zobacz 50 nowych dań](docs/polska50/index.html) z podziałem na śniadania, obiady, kolacje, przekąski i desery. Podczas budowania katalogu sprawdzana jest unikalność identyfikatorów oraz tytułów w całej bibliotece.

[Wersja 0.2.5](docs/polska20/README.md) zawiera 361 przepisów, w tym 50 polskich. [Zobacz 20 nowych dań kuchni polskiej](docs/polska20/index.html). W minutniku pojawiły się m.in. etykiety „Schłodź”, „Praż” i „Zapiekaj”.

[Wersja 0.2.4](docs/wersja-0.2.4/README.md) może pełnić funkcję ekranu startowego Androida. Obsługuje pełny ekran, dostosowuje układ do rozmiaru okna i tekstu oraz ogranicza zużycie pamięci przy wyświetlaniu zdjęć. W ustawieniach można otworzyć pulpit urządzenia i zmienić domyślną aplikację ekranu startowego.

[Wersja 0.2.3](docs/airfryer20/README.md) zawiera 341 przepisów, w tym 36 na Airfryera. [Zobacz 20 nowych dań](docs/airfryer20/index.html) wraz ze zdjęciami i czasami pieczenia. W poprzednim wydaniu wprowadzono [130 zdjęć kroków](docs/wersja-0.2.2/galerie.html), minutnik z wyborem czynności i poprawki w spiżarni. [Gotowanie bez przewijania](docs/kroki-0.2.1/README.md) i [ponowny audyt wersji 0.2.0](docs/Ponowny-audyt-0.2.0.html) dokumentują wcześniejsze zmiany. Przed ewentualną dystrybucją sprawdź [status ilustracji](catalog-staging/media/prawa-2026-12-22.md). Prywatna aktualizacja zachowuje podpis istniejącej instalacji.

- Ekran startowy, katalog, szczegóły, tryb gotowania z minutnikami i utrzymaniem ekranu, spiżarnia, dopasowanie składników, ulubione i lista zakupów.
- Filtry kuchni, kategorii, urządzenia i czasu otwierają się w katalogu. Szczegóły przepisu i kolejne kroki gotowania mają osobne ekrany także w poziomie.
- [Pomysł ze zdjęcia](docs/POMYSL-ZE-ZDJECIA.md) obsługuje aparat, galerię i ręczny wybór składników. Rozpoznawanie jedzenia wymaga osobnego klucza OpenAI.
- Room z migracjami, przepisami, wariantami urządzeń, ulubionymi, spiżarnią, pozycjami zakupów i wybranymi przepisami/porcjami.
- Formularz tworzenia i edycji własnych przepisów, wyboru kategorii/kuchni/metody oraz usuwania z potwierdzeniem.
- Orientacyjny szacunek kcal na porcję i dla całego dania, wyświetlany w katalogu, wynikach dopasowania i szczegółach. Nieznane składniki lub jednostki są jawnie wymieniane; jeśli nie ma żadnych zgodnych danych, aplikacja nie pokazuje zera jako wyniku.
- 411 dań, 419 wariantów i 2 260 kroków z ilustracjami poglądowymi. W tym [sześć dań kuchni ukraińskiej](catalog-staging/media/ukrainian-audit-2026-12-22.md). Źródła i statusy praw do zdjęć są w manifestach.
- Import i eksport kopii JSON obejmują cały katalog przepisów oraz ulubione, spiżarnię, zakupy i wybrane porcje. Import scala rekordy zamiast czyścić istniejącą bazę.
- Kopia JSON zachowuje ścieżki do ilustracji. Klucz API i zdjęcia do analizy pozostają poza eksportem.

Szacowanie kalorii korzysta z lokalnej tabeli typowych wartości energetycznych na podstawie [USDA FoodData Central](https://fdc.nal.usda.gov/); wynik jest przybliżony i zależy od marki, odmiany oraz rzeczywistej masy produktów. Ilości w sztukach lub jednostkach bez bezpiecznego przelicznika są pomijane z ostrzeżeniem.

## Budowanie lokalnie

Sprawdzone środowisko: Android SDK platforma 36, Build Tools 35.0.0, JDK 21.0.13.1 oraz Gradle 8.13. Android Studio i emulator nie są wymagane do wiersza poleceń. Potrzebne biblioteki Gradle są rozwiązywane z Google Maven/Maven Central.

W PowerShell, z katalogu projektu (ustaw ścieżki zgodnie z własnym komputerem):

```powershell
$env:JAVA_HOME = 'C:\ścieżka\do\JDK 21'
$env:ANDROID_HOME = 'C:\ścieżka\do\Android SDK'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:GRADLE_USER_HOME = '.gradle-cache'
& 'C:\ścieżka\do\Gradle 8.13\bin\gradle.bat' :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

Gradle buduje `app/build/outputs/apk/debug/app-debug.apk`. Aktualizacja istniejącej instalacji na Galaxy Tab A9 wymaga zgodnego podpisu. Wersja do testów na tym tablecie jest zapisana w `build/Ksiazka-Kucharska-Pomysly.apk`.

Podgląd można uruchomić przez `node web-preview/serve.mjs`, a testy przez `node --test web-preview/tests/*.test.js`.

## Dokumentacja

- [Architektura](docs/ARCHITECTURE.md)
- [Postęp i weryfikacja etapów](docs/PROGRESS.md)
- [Plan realizacji](docs/ROADMAP.md)
- [Źródła, statusy przepisów i zdjęcia](docs/RECIPE_SOURCES.md)
