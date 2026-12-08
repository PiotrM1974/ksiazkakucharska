# Książka Kucharska

Natywna, polskojęzyczna aplikacja Android dla tabletu Samsung Galaxy Tab A9/A9+. Aplikacja używa Kotlin, Jetpack Compose i Room; zapisane przepisy i dane domowe są przechowywane lokalnie.

## Obecny stan

- Ekran startowy, katalog, szczegóły, tryb gotowania z minutnikami i utrzymaniem ekranu, spiżarnia, dopasowanie składników, ulubione i lista zakupów.
- Filtry kuchni, kategorii, urządzenia i czasu. Układ katalogu i szczegółów obok siebie przy szerokim ekranie.
- Room z migracjami, przepisami, wariantami urządzeń, ulubionymi, spiżarnią, pozycjami zakupów i wybranymi przepisami/porcjami.
- Formularz tworzenia i edycji własnych przepisów, wyboru kategorii/kuchni/metody oraz usuwania z potwierdzeniem.
- Orientacyjny szacunek kcal na porcję i dla całego dania, wyświetlany w katalogu, wynikach dopasowania i szczegółach. Nieznane składniki lub jednostki są jawnie wymieniane; jeśli nie ma żadnych zgodnych danych, aplikacja nie pokazuje zera jako wyniku.
- Trzydzieści trzy startowe przepisy: 11 domowych szkiców wymagających próby, 6 wariantów air fryera z instrukcji EY8328E0 oraz 16 przepisów opartych na opublikowanych źródłach kulinarnych. Żaden wariant nie jest potwierdzony testem na domowym urządzeniu.
- Brak fotografii z prawem użycia: aplikacja pokazuje czytelny placeholder zamiast przypisywać daniu przypadkowe zdjęcie.
- Import i eksport kopii JSON obejmują cały katalog przepisów oraz ulubione, spiżarnię, zakupy i wybrane porcje. Import scala rekordy zamiast czyścić istniejącą bazę.
- Rozbudowa bazy do celu 30–50 i weryfikacja wizualna na tablecie pozostają do wykonania. JSON przechowuje ścieżki do mediów, ale nie pakuje plików zdjęć; zdjęcia użytkownika wymagają osobnego przeniesienia.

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

Ostatnie `:app:testDebugUnitTest :app:assembleDebug` zakończyło się `BUILD SUCCESSFUL`. Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. Kompilacja APK nie zastępuje testu na tablecie. Nie potwierdzono podłączonego urządzenia i nie sprawdzono renderowania UI na emulatorze.

## Dokumentacja

- [Architektura](docs/ARCHITECTURE.md)
- [Postęp i weryfikacja etapów](docs/PROGRESS.md)
- [Plan realizacji](docs/ROADMAP.md)
- [Źródła, statusy przepisów i zdjęcia](docs/RECIPE_SOURCES.md)
