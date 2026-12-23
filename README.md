# Książka Kucharska

Natywna, polskojęzyczna aplikacja Android dla tabletu Samsung Galaxy Tab A9/A9+. Aplikacja używa Kotlin, Jetpack Compose i Room; zapisane przepisy i dane domowe są przechowywane lokalnie.

## Obecny stan

Katalog zawiera 491 przepisów, w tym 180 z kuchni polskiej. [Zobacz 80 nowych dań ze zdjęciami](web-preview/polska80.md) – po 20 śniadań, obiadów, kolacji i deserów. Ta aktualizacja katalogu działa z aplikacją 0.3.2 i nie wymaga ponownej instalacji.

Od wersji 0.3.0 tablet sprawdza aktualizacje przez Wi-Fi raz dziennie. Android dobiera porę. Aplikacja czeka z automatycznym zastosowaniem zmian na co najmniej dwie minuty bezczynności na stronie głównej. W ustawieniach można sprawdzić zmiany od razu, wyłączyć automat i zezwolić na instalowanie aktualizacji. Android może poprosić o potwierdzenie. Gotowanie i dane domowe pozostają lokalne.

### Ochrona danych domowych

Od wersji 0.3.2 odświeżanie katalogu pomija identyfikatory własnych przepisów i pozostawia istniejącą listę zakupów bez przeliczania. Przed zatwierdzeniem transakcji porównuje własne przepisy, ulubione, spiżarnię, pozycje i plan zakupów, pominięcia i korekty z ich stanem sprzed zmiany. Różnica powoduje wycofanie zapisu. Dalsze przeliczanie zakupów po zmianach wprowadzonych przez użytkownika pozostaje aktywne.

Nowe wersje zachowują identyfikator pakietu, certyfikat, bazę Room i ustawienia. Zmiana schematu wymaga migracji i testu zachowania danych. Nie odinstalowujemy aplikacji ani nie czyścimy jej danych przy błędzie aktualizacji. GitHub nie zawiera kopii danych domowych.

### Publikacja na tablet

Każdą zmianę dostarczamy przez `tools/Publish.ps1 -Note "Opis zmiany"` w PowerShell 7.3+ na komputerze z kluczem aplikacji. Najpierw przeglądamy zakres w Git, synchronizujemy źródła katalogu z Androidem i podglądem oraz sprawdzamy prawa do materiałów. Nowe pliki źródłowe poza katalogami obsługiwanymi przez skrypt dodajemy do osobnego lokalnego commitu przed publikacją. Repozytorium jest publiczne. Prywatne dane, raporty urządzenia i klucze pozostają poza nim.

* Przy zmianach aplikacji podnosimy `versionCode` i `versionName` w `app/build.gradle.kts`. Skrypt buduje, testuje i podpisuje aplikację. Tablet odtwarza pakiet z pobranych zmian i lokalnych zdjęć oraz weryfikuje sumę SHA-256 i certyfikat.
* Przy zmianach samych przepisów, zdjęć lub reguł porcji zostawiamy wersję bez zmian. Tablet pobierze zmienione pliki bez reinstalacji. W razie błędu wczytania wróci do poprzedniego katalogu.
* Potrzebne są Git, Node.js, Python 3.11+, JDK, Android SDK, Gradle z lokalnym cache projektu i uprawnienie do wysyłania na main. Ustawiamy lokalnie `JAVA_HOME`, `ANDROID_HOME`, `COOKBOOK_KEYSTORE`, `COOKBOOK_SIGN_PASSWORD`. Ścieżki można przekazać przez `-Python`, `-Gradle` i `-KeyStore`.
* Skrypt publikuje dane i podpisany wskaźnik `updates/stable.json` razem na main. Zwykły push bez aktualizacji podpisanego wskaźnika nie jest wydaniem dla tabletu. Zmiany dokumentacji i podglądu webowego trafiają do repozytorium. Tablet pobiera tylko pliki potrzebne aplikacji. Aby wycofać błędną zmianę, publikujemy poprawiony katalog lub kolejną wersję aplikacji.

Wersja 0.2.7 zawiera 411 dań, 419 wariantów i 2260 kroków. Uwzględnia poprawki przeliczeń porcji, filtrów, dopasowania ze spiżarni i minutników. Pliki aplikacji Android i podglądu webowego zawierają zdjęcia potraw i kroków. Informacje o pochodzeniu materiałów i statusie zgód są w [rejestrze mediów](catalog-staging/media/prawa-inwentarz.csv). Część starszych raportów i materiałów z testów urządzenia pozostaje lokalna.

[Wersja 0.2.6](docs/polska50/README.md) zawiera 411 przepisów, w tym 100 polskich. [Zobacz 50 nowych dań](docs/polska50/index.html) z podziałem na śniadania, obiady, kolacje, przekąski i desery. Podczas budowania katalogu sprawdzana jest unikalność identyfikatorów oraz tytułów w całej bibliotece.

[Wersja 0.2.5](docs/polska20/README.md) zawiera 361 przepisów, w tym 50 polskich. [Zobacz 20 nowych dań kuchni polskiej](docs/polska20/index.html). W minutniku pojawiły się m.in. etykiety „Schłodź”, „Praż” i „Zapiekaj”.

[Wersja 0.2.4](docs/wersja-0.2.4/README.md) może pełnić funkcję ekranu startowego Androida. Obsługuje pełny ekran, dostosowuje układ do rozmiaru okna i tekstu oraz ogranicza zużycie pamięci przy wyświetlaniu zdjęć. W ustawieniach można otworzyć pulpit urządzenia i zmienić domyślną aplikację ekranu startowego.

[Wersja 0.2.3](docs/airfryer20/README.md) zawiera 341 przepisów, w tym 36 na Airfryera. [Zobacz 20 nowych dań](docs/airfryer20/index.html) wraz ze zdjęciami i czasami pieczenia. W poprzednim wydaniu wprowadzono [130 zdjęć kroków](docs/wersja-0.2.2/galerie.html), minutnik z wyborem czynności i poprawki w spiżarni. [Gotowanie bez przewijania](docs/kroki-0.2.1/README.md) i [ponowny audyt wersji 0.2.0](docs/Ponowny-audyt-0.2.0.html) dokumentują wcześniejsze zmiany. Przed ewentualną dystrybucją sprawdź [status ilustracji](catalog-staging/media/prawa-2026-12-22.md). Prywatna aktualizacja zachowuje podpis istniejącej instalacji.

- Ekran startowy, katalog, szczegóły, tryb gotowania z minutnikami i utrzymaniem ekranu, spiżarnia, dopasowanie składników, ulubione i lista zakupów.
- Filtry kuchni, kategorii, urządzenia, czasu, białka, kalorii na porcję i celu dziennego otwierają się w katalogu. Szczegóły przepisu i kolejne kroki gotowania mają osobne ekrany także w poziomie.
- [Pomysł ze zdjęcia](docs/POMYSL-ZE-ZDJECIA.md) obsługuje aparat, galerię i ręczny wybór składników. Rozpoznawanie jedzenia wymaga osobnego klucza OpenAI.
- Room z migracjami, przepisami, wariantami urządzeń, ulubionymi, spiżarnią, pozycjami zakupów i wybranymi przepisami/porcjami.
- Formularz tworzenia i edycji własnych przepisów, wyboru kategorii/kuchni/metody oraz usuwania z potwierdzeniem.
- Orientacyjny szacunek kcal na porcję i dla całego dania, wyświetlany w katalogu, wynikach dopasowania i szczegółach. Nieznane składniki lub jednostki są jawnie wymieniane; jeśli nie ma żadnych zgodnych danych, aplikacja nie pokazuje zera jako wyniku.
- 411 dań, 419 wariantów i 2 260 kroków z ilustracjami poglądowymi. W tym [sześć dań kuchni ukraińskiej](catalog-staging/media/ukrainian-audit-2026-12-22.md). Źródła i statusy praw do zdjęć są w manifestach.
- Import i eksport kopii JSON obejmują cały katalog przepisów oraz ulubione, spiżarnię, zakupy i wybrane porcje. Import scala rekordy zamiast czyścić istniejącą bazę.
- Kopia JSON zachowuje ścieżki do ilustracji. Klucz API i zdjęcia do analizy pozostają poza eksportem.

Szacowanie kalorii korzysta z lokalnej tabeli typowych wartości energetycznych na podstawie [USDA FoodData Central](https://fdc.nal.usda.gov/); wynik jest przybliżony i zależy od marki, odmiany oraz rzeczywistej masy produktów. Ilości w sztukach lub jednostkach bez bezpiecznego przelicznika są pomijane z ostrzeżeniem.

## Makroskładniki i cel dzienny

W szczegółach widać gramy białka, tłuszczu i węglowodanów przyswajalnych na jedną porcję. Zmiana liczby porcji skaluje składniki. Wpisana masa zastępuje domyślne przeliczenie sztuki lub całego składnika. Wynik może odbiegać od etykiety, szczególnie przy smażeniu, odsączaniu i gotowaniu wywaru. Gdy przeliczenie 4/9/4 kcal na gram różni się od kalorii katalogowych o ponad 20%, aplikacja pokazuje też tę różnicę w szczegółach.

Cel 1800, 2000, 2200 lub 2400 kcal dzieli się na trzy posiłki. Limit na porcję wynosi odpowiednio 600, 666, 733 lub 800 kcal po zaokrągleniu w dół. Lista zaczyna się od dań najbliższych limitowi i uwzględnia pozostałe filtry. Podstawą są kalorie z karty przepisu. Filtr pomija brakujące i zakwestionowane wartości. Nie zlicza zjedzonych posiłków.

Wspólne dane są w `app/src/main/resources/macro-rules.json`. Po zmianie tabeli odśwież podgląd poleceniem `node catalog-staging/export-catalog-rules.js`. Zmiana tej tabeli wymaga nowej wersji APK.

- `foods` zawiera kolejno gramy białka, tłuszczu i węglowodanów na 100 g. Numery NDB pochodzą z [USDA FoodData Central, SR Legacy 04/2018](https://fdc.nal.usda.gov/download-datasets/). Od węglowodanów ogółem odejmujemy błonnik, gdy jest podany. Dla jaj i piersi z kurczaka zachowujemy [polskie wartości białka](https://www.mp.pl/pacjent/dieta/zasady/69819). Identyfikatory 50001–50008 oznaczają lokalne przybliżenia dla twarogu, śmietanki, śmietany, lekkiego mleka kokosowego, zakwasu żytniego, coli, twarogu chudego i anko.
- `aliases` przypisuje pełne znormalizowane nazwy do produktów lub podobnych odpowiedników. Wartość białka podana w źródle dla tej samej porcji ma pierwszeństwo do momentu wpisania własnej masy.
- `measures` podaje typowe gramy na jednostkę, a `edible` udział części jadalnej w masie brutto. Dla objętości z katalogu bez osobnego przelicznika przyjęto 1 g/ml.
- `adjustments` zawiera założenia dla wybranych przepisów, np. ilość tłuszczu wchłoniętego podczas smażenia. Wiersz zawiera ilość, jednostkę, szacowaną masę spożytą i ewentualnie identyfikator zamiennika. Reguła działa po dopasowaniu przepisu, nazwy, ilości i jednostki. Składniki opcjonalne i pozycje bez ilości ani przelicznika pomijamy.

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
