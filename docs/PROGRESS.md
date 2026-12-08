# Postęp

Ostatnia aktualizacja: 2026-12-08

## Etap 0 — rozpoznanie i szkielet (ukończony)

- [x] Potwierdzono istniejące publiczne repozytorium `PiotrM1974/ksiazkakucharska`, gałąź domyślną `main` i początkowy commit `a261a02f3b58afecbe4e3a692b6eaf0986acc903` z `README.md`.
- [x] Rozpoznano brak lokalnego checkoutu Git. Host nie rozwiązywał `github.com` przez `git ls-remote`; synchronizację wykonano GitHub connectorem, zachowując istniejący commit jako rodzica.
- [x] Przygotowano natywny projekt Kotlin/Compose z ekranem startowym, podstawową nawigacją i filtrami.
- [x] Dodano model domenowy, połączone filtrowanie kategorii, kuchni, urządzenia i czasu oraz początkowy schemat Room z relacjami dla wielu kuchni i wariantów urządzeń.
- [x] Gradle 8.13, JDK 21, API 36; `:app:testDebugUnitTest` i `:app:assembleDebug` zakończyły się `BUILD SUCCESSFUL`.
- [x] Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
- [x] Kod i dokumentację zsynchronizowano z `main`; commit `15b08642108e0a7e8c7aec677a05943a91e98d6f` został odczytany ponownie przez GitHub connector.
- [ ] Sprawdzić model tabletu po podłączeniu; ADB dotychczas nie wykazał dostępnego urządzenia.

## Etap 1 — interfejs i przepływy lokalne (w trakcie)

- Dostępne widoki: start, katalog, szczegóły przepisu, gotowanie krok po kroku, spiżarnia, dopasowanie, ulubione, zakupy i ustawienia. Szeroki ekran pokazuje katalog obok szczegółów.
- Tryb gotowania ma minutniki i utrzymuje ekran włączony tylko w aktywnym widoku. Lista zakupów zapisuje pozycje lokalnie, scala potrzebne ilości, uwzględnia spiżarnię i zapisuje wybór przepisów/porcji. Ręczne pozycje i edycje pozostają w liście przy ponownym przeliczeniu.
- Formularz własnych przepisów pokazuje lokalne wpisy oraz obsługuje dodanie, edycję i usunięcie z potwierdzeniem. Można wskazać kategorię, kuchnię i metodę przygotowania; składniki wpisuje się jako `nazwa; ilość; jednostka`, kroki po jednym w linii.
- Ustawienia eksportują katalog i dane użytkownika do wersjonowanego JSON przez Android SAF. Import waliduje strukturę przed zapisem i scala dane, zachowując istniejące rekordy. Nie kopiuje binarnych plików zdjęć; ich ścieżki są częścią metadanych.
- Szacunek energii pokazuje kcal/porcję w katalogu i wynikach dopasowania oraz kcal/porcję i całe danie w szczegółach. Tabela lokalna opiera się na typowych wartościach USDA FoodData Central; nieobsługiwane składniki/jednostki są zgłaszane, a częściowy wynik jest oznaczony. Testy obejmują sumę/porcję oraz jawne pomijanie nieznanych danych.
- Katalog startowy ma 33 pozycje: 11 własnych szkiców (status „wymaga próby domowej”), 6 ustawień EY8328E0 opartych na instrukcji producenta oraz 16 przepisów opartych na opublikowanych źródłach kulinarnych. Test jednostkowy sprawdza liczbę, unikalne ID i obecność składników/kroków. Raport źródeł, statusów i zdjęć jest w [docs/RECIPE_SOURCES.md](RECIPE_SOURCES.md). Obecnie nie ma dołączonych fotografii potraw.
- Test kodeka kopii JSON porównuje przepisy i wszystkie typy danych użytkownika po round-trip, w tym brak ilości, oraz odrzuca nieobsługiwaną wersję i ulubione wskazujące na brakujący przepis. Biblioteka `org.json` jest wyłącznie zależnością testową. Pełny zestaw `:app:testDebugUnitTest :app:assembleDebug` zakończył się `BUILD SUCCESSFUL`.
- Formularz własnych przepisów obsługuje teraz wiele niezależnych wariantów urządzeń, z osobnymi krokami dla każdego wariantu. Edycja istniejących wariantów zachowuje ich czas, temperaturę, model i status weryfikacji. Test jednostkowy sprawdza wiele wariantów i zachowanie tych danych; pełny zestaw testów i budowa APK zakończyły się `BUILD SUCCESSFUL`.
- Osiem szkiców ma teraz źródłowe proporcje, porcje, czasy i pełne kroki: placki ziemniaczane, hiszpańska tortilla, pancakes, tajskie curry, curry z ciecierzycy, zupa miso, Quiche Lorraine i Caprese. Każdy zachowuje oznaczenie źródła i status oparty na źródle, nie testu domowego. Do tabeli kcal dodano wartości referencyjne ziemniaków, mleka kokosowego, cukru, ciecierzycy, tofu, miso i szpinaku; obliczenia są nadal lokalnymi szacunkami. Katalog ma teraz 22 wpisy oparte na źródłach i 11 wymagających próby domowej.
- `:app:testDebugUnitTest :app:assembleDebug` po zmianach Room 3, kalkulatora zakupów i formularza własnego przepisu: `BUILD SUCCESSFUL`. Testy są jednostkowe; nie ma testu migracji Room na urządzeniu.
- Pozostaje: test round-trip kopii na urządzeniu, załączanie zdjęć i przenoszenie ich plików w kopii, zwiększenie i uwiarygodnienie bazy do celu 30–50, testy UI/urządzenia oraz sprawdzenie zachowania przy dużym tekście.

## Etapy 2–6

Są w toku i nie są ukończone. Zawartość etapów i kryteria odbioru opisano w [planie realizacji](ROADMAP.md). Eksport/import i fizyczne testy tabletu pozostają wymaganiami odbioru.

## Środowisko i ograniczenia

- Android SDK: `C:\Users\lordd\Documents\ChatGPT\Gnomek\.tools\android-sdk`, platforma `android-36`, Build Tools `35.0.0`, Command-line Tools `latest`, ADB `37.0.3`.
- JDK: `C:\Users\lordd\Documents\ChatGPT\Gnomek\.tools\jdk21\jdk-21.0.13.1+2`; Gradle `C:\Users\lordd\Documents\ChatGPT\Gnomek\.tools\gradle\gradle-8.13`.
- Room 2.7.2, Compose BOM 2025.12.01 i AGP 8.13.2 są ustawione dla dostępnego API 36. Użyto Kotlin KAPT dla procesora Room.
- Gradle działa z `GRADLE_USER_HOME` ustawionym w katalogu projektu. Globalny cache `%USERPROFILE%\.gradle` zwracał odmowę dostępu do pliku blokady.
- Pierwsza próba z Compose BOM 2026.09.00 wykazała, że pobrane wtedy artefakty wymagają API 37 i AGP 9.1. Wersję BOM obniżono do 2025.12.01; ponowna kompilacja i testy przeszły. SDK i IDE nie były pobierane.
- Podczas przetwarzania SDK pojawia się ostrzeżenie o SDK XML v4, którego starszy element narzędzi nie rozpoznaje w całości; samo budowanie kończy się powodzeniem.
- `adb devices -l` nie wykazał podłączonego urządzenia, a emulator nie jest zainstalowany. UI nie zostało potwierdzone wizualnie na A9/A9+.
- ADB nie wykazuje podłączonego urządzenia; emulator nie jest zainstalowany. UI nie zostało potwierdzone wizualnie na A9/A9+.
- Kodek JSON ma round-trip sprawdzony w teście JVM; eksport/import przez Android SAF, scalanie z Room i przywracanie na tablecie nadal wymagają testu runtime.
- Sześć wariantów EY8328E0 oraz osiem przepisów kulinarnych mają status oparty na źródłach, nie testu domowego. Pozostałe 19 przepisów to lokalne szkice z etykietą wymaganej próby.
- Nie ma dołączonych zdjęć potraw. UI wyświetla jawny placeholder.
