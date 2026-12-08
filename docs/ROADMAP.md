# Plan realizacji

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

