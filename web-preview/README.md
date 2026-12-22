# Lokalny podgląd webowy

W trybie „Zacznij gotować” wskazówki i zdjęcia mieszczą się między nagłówkiem a przyciskami. „Dalej” z numerem strony odsłania dalszy tekst tego samego kroku. Strzałki obok zdjęć zmieniają grupę ilustracji. „Składniki” pozwalają sprawdzić ilości i wrócić do czytanego miejsca.

Podgląd używa rzeczywistego katalogu `recipes.json`, wyeksportowanego z kompilowanych klas aplikacji Androida. Nie wymaga instalowania paczek ani wysyłania kodu do usługi zewnętrznej.

Najprostszy podgląd: otwórz folder `web-preview` w Eksploratorze plików i dwukrotnie kliknij `index.html`. Katalog jest wbudowany w `data/recipes.js`, więc podgląd działa również jako lokalny plik.

Możesz też uruchomić lokalny serwer z PowerShell z katalogu projektu:

```powershell
node .\web-preview\serve.mjs
```

Otwórz `http://127.0.0.1:4173` (jeśli port jest zajęty, ustaw zmienną `PORT`). Ulubione, spiżarnia i lista zakupów są zapisywane lokalnie w przeglądarce. `recipes.json` i `recipes.js` pochodzą z rzeczywistych, skompilowanych danych Androida; po zmianach katalogu zregeneruj je narzędziem `tools/ExportCatalog.java`.
