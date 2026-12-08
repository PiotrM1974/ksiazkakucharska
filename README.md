# Książka Kucharska

Natywna aplikacja Android dla tabletu Samsung Galaxy Tab A9/A9+. Projekt jest we wczesnym etapie: działa szkielet Kotlin/Compose, podstawowy ekran startowy z filtrami oraz lokalna baza Room. Pełne ekrany, właściwa baza przepisów i scenariusze użytkownika są jeszcze w budowie.

## Obecny stan

- Ekran startowy i podstawowy katalog w Jetpack Compose, z nawigacją dolną i boczną dla szerszego ekranu.
- Interaktywne filtry kuchni, rodzaju dania i metody/urządzenia.
- Model domenowy przepisów oraz filtrowanie łączone według kategorii, kuchni, urządzenia i czasu.
- Lokalny schemat Room dla przepisów, wielu kuchni, składników, wariantów urządzeń, osobnych ustawień i kroków oraz źródeł.
- Baza jest pusta na tym etapie; UI wyświetla informację o jej przygotowaniu. Nie dodano fikcyjnych rekordów ani losowych zdjęć.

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

Debug APK po udanym budowaniu: `app/build/outputs/apk/debug/app-debug.apk`. Kompilacja APK nie zastępuje testu na tablecie. Dotychczas nie potwierdzono podłączonego urządzenia i nie sprawdzono renderowania UI na emulatorze.

## Dokumentacja

- [Architektura](docs/ARCHITECTURE.md)
- [Postęp i weryfikacja etapów](docs/PROGRESS.md)
- [Plan realizacji](docs/ROADMAP.md)
