# Plan realizacji

## Ustalony docelowy rozmiar katalogu

Katalog ma zawierać 30 różnych dań dla każdej nazwanej kuchni: polskiej, włoskiej, francuskiej, meksykańskiej, indyjskiej, chińskiej, japońskiej, tajskiej, śródziemnomorskiej i amerykańskiej. To 300 dań łącznie. Warianty przepisu dla kompatybilnych urządzeń są metodami przygotowania tego samego dania, nie dodatkowymi pozycjami. Kategoria „inna” pozostaje otwarta i nie wlicza się do celu 300. Nowe przepisy będzie można dodawać później. Każdy wariant ma mieć własne, szczegółowe kroki i parametry poparte odpowiednimi źródłami lub oznaczone jako wymagające próby.

Ponad tę bazę dodajemy 10 dodatkowych dań przeznaczonych dla air fryera (łącznie cel minimum 310 różnych dań). Zestaw ma obejmować dania wytrawne, ciasta i desery; air fryer jest priorytetowym urządzeniem użytkownika. W katalogu uwzględnij dania z piersi, udek i pałek kurczaka z edytowalną masą sztuki/części jadalnej, ziemniaki oraz gotowe mrożone mieszanki warzyw na patelnię z różnymi sensownymi metodami przygotowania i odrębnymi ustawieniami urządzeń.

Do opracowania jako dodatkowe propozycje: udka kurczaka z chrupiącą skórką, łódeczki ziemniaczane, kurczak z mrożoną mieszanką warzyw, chrupiąca ciecierzyca, pieczony kalafior, jabłka z cynamonem, kieszonki z jabłkiem, mini serniczki, brownie z air fryera i ciasto cytrynowe z air fryera. Najpierw potwierdzić źródłami czasy, temperatury, porcje i typ foremek dla urządzenia; przepisy wymagające pomiaru oznaczyć do próby domowej.

Media muszą skalować się z katalogiem: co najmniej jedno zdjęcie gotowego dania na przepis oraz dopasowany, wyciszony materiał wizualny dla każdego kroku gotowania. Krok może współdzielić klip tylko przy zgodności czynności, składnika i urządzenia. Najpierw sprawdzamy bibliotekę Canva i inne dostępne biblioteki; generujemy materiały dopiero dla potwierdzonych braków. Raport postępu ma podawać liczbę potrzebnych i obecnych zdjęć oraz pokrycie kroków, zamiast ogólnej deklaracji kompletności.

## Etap 0 — rozpoznanie i szkielet

Potwierdzić stan zdalnego `main`, sprawdzić środowisko, utworzyć natywny projekt Kotlin/Compose/Room oraz instrukcje uruchomienia. Zamknąć po kompilacji projektu i synchronizacji dokumentacji oraz kodu.

## Etap 1 — interfejs

Zbudować adaptacyjne ekrany startu, katalogu, szczegółów, gotowania, spiżarni, dopasowania, zakupów i ustawień na lokalnych danych demonstracyjnych. Start i katalog mają oferować łączenie filtrów rodzaju dania i kuchni (polska, włoska, francuska i kolejne) z urządzeniem, czasem i składnikami. Sprawdzić pion, poziom i duży tekst.

## Etap 2 — dane i źródła

Wprowadzić schemat Room, migracje i import lokalnego katalogu; udokumentować pochodzenie, status sprawdzenia i warunki użycia zdjęć. Budować możliwie obszerną bazę bez sztywnego limitu liczby pozycji. Każdy przepis ma szczegółowy opis, składniki i własne, kompletne kroki dla każdego wspieranego wariantu urządzenia; ustawienia air fryera, piekarnika i innych metod weryfikuje się osobno.

Szacować kcal na porcję i całe danie z lokalnych danych referencyjnych, z jawnym wskazaniem niepełnych wyliczeń.

## Etap 3 — książka offline

Połączyć katalog, wyszukiwanie, filtry, ulubione, własne przepisy, szczegóły i krokowy tryb gotowania z bazą. Utrzymać ekran włączony wyłącznie w aktywnym gotowaniu.

## Etap 4 — dopasowanie spiżarni

Dodać zatwierdzone synonimy, zgodne przeliczenia jednostek, skalowanie porcji oraz trzy grupy wyników z dokładnymi brakami.

## Etap 5 — zakupy i e-mail

Sumować kompatybilne ilości z wielu dań i odejmować spiżarnię; zachować ręczne zmiany. Dodać kopiowanie i bezpieczne przekazanie treści do aplikacji pocztowej.

## Etap 6 — wydanie

Wdrożyć wersjonowany import/eksport, wykonać testy automatyczne oraz dostępne testy emulatora i urządzenia, zbudować APK i przygotować instrukcję instalacji/aktualizacji.

## Zasada zamknięcia etapu

Etap jest ukończony dopiero po odpowiedniej weryfikacji, aktualizacji README i tego pliku, commicie w istniejącym repozytorium i potwierdzeniu commita na GitHubie. Test urządzenia fizycznego musi być oznaczony osobno od emulatora.

