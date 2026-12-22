# Pomysł ze zdjęcia

## Tryb lokalny

Otwórz **Pomysł ze zdjęcia** i wpisz nazwę dania lub główne składniki po przecinku. Naciśnij **Pokaż przepisy** na tablecie lub **Znajdź w książce** na komputerze. Samo zdjęcie możesz obejrzeć bez rozpoznawania. Zrobienie zdjęcia i wybranie pliku z galerii nie uruchamia płatnej analizy.

Obie wersje szukają do pięciu przepisów w lokalnej książce. Największą wagę ma zgodność nazwy dania. Dalej liczą się pasujące produkty i ich udział w liście składników. Typowe przyprawy i woda nie wystarczą do wskazania potrawy. Możesz zmienić nazwy i ponowić wyszukiwanie lokalnie. Sprawdź z dorosłym wszystkie składniki i alergeny, bo części z nich nie widać na zdjęciu.

## Prywatny tablet

1. W wersji testowej z debugowaniem zapis klucza i płatna analiza są zablokowane. Do korzystania z własnego klucza potrzebujesz prywatnej wersji bez debugowania i [systemowej blokady ekranu](https://developer.android.com/reference/android/app/KeyguardManager). Blokada potwierdza dostęp do urządzenia, a nie wiek użytkownika. Jeśli dziecko potrafi odblokować tablet, pozostań przy trybie lokalnym.
2. Jako dorosły otwórz **Ustawienia → Pomysł ze zdjęcia → Dodaj klucz API OpenAI**. Wklej osobny klucz prywatnego projektu z ograniczonymi uprawnieniami i zatwierdź zapis blokadą ekranu. Pierwsze zapytanie sprawdzi działanie klucza. Zmiana i usunięcie wymagają ponownego potwierdzenia. Usunięcie klucza z urządzenia nie unieważnia go w [panelu OpenAI](https://platform.openai.com/api-keys).
3. Zrób zdjęcie jedzenia lub wybierz obraz z galerii. Sprawdź, czy w kadrze nie ma twarzy, dokumentów ani prywatnych danych. Użyj **Rozpoznaj jedzenie → Potwierdź i wyślij**. Dorosły potwierdza każdą analizę osobno blokadą ekranu. Odmowa lub upływ 90 sekund przed zatwierdzeniem blokują wysyłkę.
4. Limit wynosi 5 prób w ciągu ostatnich 24 godzin i co najmniej 30 sekund przerwy. Aplikacja zapisuje znaczniki czasu przed połączeniem, więc próba bez internetu też się liczy. Zmiana klucza i ponowne otwarcie aplikacji nie zerują licznika.

Klucz jest zaszyfrowany przy użyciu [Android Keystore](https://developer.android.com/privacy-and-security/keystore) w katalogu wyłączonym z kopii zapasowej. Kopia JSON nie zawiera klucza, zdjęcia ani licznika prób. Podgląd pozostaje w pamięci na czas bieżącej sesji, również po przejściu do ustawień. Zamknięcie sesji lub procesu usuwa go z pamięci. Plik roboczy aparatu jest kasowany po odczycie lub anulowaniu. Oryginał wybrany z galerii pozostaje na miejscu.

## Podgląd na komputerze

Domyślnie działa tryb lokalny. Aby prywatnie włączyć AI, dorosły ustawia dla procesu serwera dwie zmienne środowiskowe, `OPENAI_API_KEY` i osobny `COOKBOOK_ADULT_PIN` złożony z 6–12 cyfr. Użyj zaufanego terminala z Node.js 22 lub nowszym. Nie wpisuj sekretów w przeglądarce, kodzie projektu, historii poleceń ani czacie.

Uruchom `node web-preview/serve.mjs --openai` i otwórz [lokalny podgląd](http://127.0.0.1:4173/). Przycisk **Poproś o zgodę i wyślij** przekazuje zdjęcie lokalnemu serwerowi. Przed wysłaniem do OpenAI dorosły ma minutę na wpisanie kodu w terminalu. Pusty Enter, niezgodny kod lub zamknięcie okna zdjęcia przed zatwierdzeniem przerywa operację. Kod jest ukryty podczas wpisywania. Zamknięcie okna usuwa podgląd.

Serwer dopuszcza do 5 zatwierdzonych prób na jedno uruchomienie, z przerwą co najmniej 30 sekund. Kolejna prośba po odmowie również podlega przerwie. Ponowne uruchomienie zeruje ten licznik. Serwer nasłuchuje tylko na komputerze lokalnym. Zakończ go po użyciu.

## Koszty i ochrona danych

Limity prób nie gwarantują maksymalnej kwoty rachunku. Rozliczenie API jest odrębne od abonamentu ChatGPT. Każda analiza może kosztować. Anulowanie po wysyłce nie cofa możliwej opłaty. Nie używaj prywatnego klucza na przejętym lub współdzielonym bez kontroli urządzeniu. Zgodnie z [zaleceniami OpenAI](https://help.openai.com/en/articles/5112595-best-practices-for-api-key-safety) przed dystrybucją aplikacji przenieś obsługę API na serwer z kontrolą dostępu i kosztów. Klucz wydawcy nie powinien znaleźć się w aplikacji.

Po autoryzacji wysyłany jest JPEG o dłuższym boku do 1280 pikseli i rozmiarze do 3 MiB, ponownie zakodowany bez oryginalnych metadanych. [Responses API](https://developers.openai.com/api/docs/guides/images-vision) używa modelu [GPT-5.4 mini](https://developers.openai.com/api/docs/models/gpt-5.4-mini) z opcją `store: false` i limitem 500 tokenów odpowiedzi. Książka i spiżarnia pozostają lokalne. Testy automatyczne korzystają z przykładowych odpowiedzi bez płatnych zapytań.
