# Postęp

Ostatnia aktualizacja: 2026-12-08

## Etap 0 — rozpoznanie i szkielet (kod i build gotowe lokalnie; synchronizacja oczekuje)

- [x] Potwierdzono istniejące publiczne repozytorium `PiotrM1974/ksiazkakucharska`, gałąź domyślną `main` i początkowy commit `a261a02f3b58afecbe4e3a692b6eaf0986acc903` z `README.md`.
- [x] Rozpoznano brak lokalnego checkoutu Git. Host nie rozwiązywał `github.com` przez `git ls-remote`; do zachowania historii `main` użyty zostanie GitHub connector, a nie niezależna historia.
- [x] Przygotowano natywny projekt Kotlin/Compose z ekranem startowym, podstawową nawigacją i filtrami.
- [x] Dodano model domenowy, połączone filtrowanie kategorii, kuchni, urządzenia i czasu oraz początkowy schemat Room z relacjami dla wielu kuchni i wariantów urządzeń.
- [x] Gradle 8.13, JDK 21, API 36; `:app:testDebugUnitTest` i `:app:assembleDebug` zakończyły się `BUILD SUCCESSFUL`.
- [x] Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] Umieścić kod i dokumentację w istniejącej gałęzi `main` bez zastępowania wcześniejszego commita, a następnie potwierdzić commit zdalnie.
- [ ] Sprawdzić model tabletu po podłączeniu; ADB dotychczas nie wykazał dostępnego urządzenia.

## Etap 1 — interfejs (rozpoczęty)

- Dostępny ekran startowy z kartą powitalną, wyszukiwaniem, interaktywnymi filtrami kuchni, kategorii i urządzenia oraz adaptacją do szerokiego ekranu.
- Do zrobienia: wszystkie główne widoki, przykładowe prawdziwe dane, szczegóły, tryb gotowania, spiżarnia, dopasowanie, zakupy i ustawienia; sprawdzenie pionu, poziomu i dużego tekstu na emulatorze/tablecie.

## Etapy 2–6

Jeszcze nieukończone. Zawartość etapów i kryteria odbioru opisano w [planie realizacji](ROADMAP.md).

## Środowisko i ograniczenia

- Android SDK: `C:\Users\lordd\Documents\ChatGPT\Gnomek\.tools\android-sdk`, platforma `android-36`, Build Tools `35.0.0`, Command-line Tools `latest`, ADB `37.0.3`.
- JDK: `C:\Users\lordd\Documents\ChatGPT\Gnomek\.tools\jdk21\jdk-21.0.13.1+2`; Gradle `C:\Users\lordd\Documents\ChatGPT\Gnomek\.tools\gradle\gradle-8.13`.
- Room 2.7.2, Compose BOM 2025.12.01 i AGP 8.13.2 są ustawione dla dostępnego API 36. Użyto Kotlin KAPT dla procesora Room.
- Gradle działa z `GRADLE_USER_HOME` ustawionym w katalogu projektu. Globalny cache `%USERPROFILE%\.gradle` zwracał odmowę dostępu do pliku blokady.
- Pierwsza próba z Compose BOM 2026.09.00 wykazała, że pobrane wtedy artefakty wymagają API 37 i AGP 9.1. Wersję BOM obniżono do 2025.12.01; ponowna kompilacja i testy przeszły. SDK i IDE nie były pobierane.
- Podczas przetwarzania SDK pojawia się ostrzeżenie o SDK XML v4, którego starszy element narzędzi nie rozpoznaje w całości; samo budowanie kończy się powodzeniem.
- `adb devices -l` nie wykazał podłączonego urządzenia, a emulator nie jest zainstalowany. UI nie zostało potwierdzone wizualnie na A9/A9+.
- Aktualna baza nie zawiera jeszcze przepisów ani zdjęć. Warianty EY8328 nie są oznaczone jako sprawdzone w urządzeniu.
