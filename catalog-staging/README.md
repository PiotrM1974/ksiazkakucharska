## Stan aktualny — 2026-12-22

Katalog zawiera 321 dań, w tym 33 podstawowe i 288 dodatkowych. W 329 wariantach jest łącznie 1 981 kroków. Filtr kuchni ukraińskiej obejmuje sześć przepisów. [Raport rozbudowy kuchni ukraińskiej](media/ukrainian-audit-2026-12-22.md) zawiera źródła i wyniki kontroli.

### Jednostki, kategorie, kalorie i minutniki

Reguły źródłowe są w `CatalogNormalization.kt`, `CalorieEstimator.kt` i słowniku nazw składników w `RecipeMatcher.kt`. Po zmianie reguł uruchom `node catalog-staging/export-catalog-rules.js`, aby odświeżyć słowniki w podglądzie. Wariant `--check` wykrywa różnice. Obie platformy zaokrąglają średni czas z zakresu w dół do pełnej minuty. Kalorie na porcję zaokrąglają dopiero po podzieleniu sumy. W przypadku niepełnej kalkulacji przy domyślnych ilościach korzystają z kalorii na porcję podanych w źródle. Krokiety mięsne i makowiec mają dane na 100 g, więc nie przypisano im fikcyjnej masy gotowej porcji.

Opcjonalne pole wariantu `stepTimersMinutes` przechowuje liczbę minut według numeru kroku liczonego od 1. Przykład `{"2":15}` oznacza jeden minutnik na drugim kroku. W 106 krokach dodatkowych przepisów przypisano pojedyncze wskazania zgodne z instrukcjami. Łącznie z sześcioma wcześniejszymi minutnikami katalog ma 112 kroków z czasem. Dla przedziałów czasu, kilku niezależnych etapów i zaleceń względnych pozostawiono tekst. Builder sprawdza poprawność numeru kroku i obecność czasu w tekście.

Test `node catalog-staging/check-catalog-rules.js` sprawdza eksporty. W lokalnym środowisku projektu `pwsh -NoProfile -File catalog-staging/check-catalog-parity.ps1` dodatkowo kompiluje samą logikę Kotlin z istniejących lokalnych bibliotek, wykonuje testy JUnit i porównuje z webowym podglądem każde danie, także po ustawieniu 125 g dla pierwszego składnika. Wynik z 22 grudnia 2026 r. to 12 zaliczonych testów i zero rozbieżności dla 321 rekordów. Sprawdzono czasy, kategorie, zestawy wyników przy limitach 15, 30, 45 i 60 minut oraz bez limitu, jednostki, minutniki i kcal.

[Przegląd praw i autorstwa ilustracji przed ewentualną publikacją](media/prawa-2026-12-22.md)

## Poprzedni stan — 2026-12-09

Katalog osiągnął 300/300 dań: 30 w każdej z 10 kuchni, licząc 27 dań aplikacji i 273 rekordy staging. Audyt usunął cztery powtórzenia z katalogiem aplikacji i dodał unikalne zamienniki. Dziesięć dodatkowych air-fryer recipes sprawdzono: ciasto marchewkowe i brownie zastąpiono ślimaczkami cynamonowymi oraz fondantami czekoladowymi; osiem pozostałych nie ma oczywistego odpowiednika tego samego dania. Szczegóły liczników, ograniczeń i źródeł są w `cuisine-target-tracker.md`. 

# Staging katalogu przepisów i mediów

Ten katalog jest roboczym źródłem danych przed integracją z aplikacją. Wpisy są najpierw opracowywane i weryfikowane tutaj; dopiero ukończone rekordy będą przenoszone do Room, katalogu Android i eksportu webowego.

Wymagany status przy każdym przepisie: źródła, gramatury (w tym masa na sztukę, gdy dotyczy), warianty na zgodne urządzenia, kcal, szczegółowe kroki oraz osobny stan zdjęcia i cichych mediów kroków. Ustawień producenta nie przenosimy na inne modele. Warianty bez potwierdzonego źródła lub próby domowej pozostają oznaczone jako niezweryfikowane.

Cel zawartości: po 30 dań dla kuchni polskiej, włoskiej, francuskiej, meksykańskiej, indyjskiej, chińskiej, japońskiej, tajskiej, śródziemnomorskiej i amerykańskiej (300) oraz 10 unikalnych dodatkowych dań na air fryer (razem co najmniej 310). Kolejność prac: najpierw kompletna baza dań i weryfikacja źródeł; następnie audyt dostępności realistycznych filmów i animacji z biblioteki Canva dla każdego kroku każdego dania; potem uzupełnienie braków materiałów; na końcu integracja bazy i mediów z aplikacją. Jeden pasujący klip może obsługiwać wiele kroków i dań, więc ewidencja rozróżnia liczbę pokrytych kroków od liczby unikalnych plików.

## Bieżące partie

- `air-fryer-bonus-batch-1.json`: 10 rekordów z przepisami i źródłami; przed uznaniem za gotowe pozostają kontrola nakładania z głównym katalogiem, niezależne gramatury/wyliczenie kcal, próby zgodności z EY8328E0 oraz późniejsze media.
- `polish-batch-01.json`: 5 nowych polskich kandydatów ze źródłami i kaloriami (źródłowymi lub szacunkowymi); dane i warianty urządzeń nadal wymagają pełnej kontroli przed zaliczeniem do 300.
- `polish-batch-02.json`: kolejnych 5 polskich kandydatów (żurek, barszcz, rosół, kopytka, schabowy). Wstępnie potwierdzono brak dokładnych duplikatów z obecnym katalogiem.
- `polish-batch-03.json`: następnych 5 kandydatów (fasolka po bretońsku, ogórkowa, pyzy, kluski leniwe, racuchy). Wstępnie potwierdzono brak dokładnych duplikatów z obecnym katalogiem.
- `polish-batch-04.json`: 8 kandydatów (flaki, ryba po grecku, krokiety, makowiec, pierogi z kapustą i grzybami, grochówka, kapuśniak, sernik). Placki ziemniaczane zastąpiono kapuśniakiem, bo ten pierwszy przepis już jest w katalogu.
- `italian-batch-01.json`: 5 kandydatów (carbonara, lasagne, tiramisù, ossobuco i panna cotta); wszystkie wpisy są staging i wymagają walidacji przed zaliczeniem do 300.
- `italian-batch-02.json`: kolejnych 5 kandydatów (pizza Margherita, minestrone, gnocchi ziemniaczane, arancini i parmigiana); oszacowania kalorii oraz brakujące warianty urządzeń oznaczono w rekordach.
- `italian-batch-03.json`: kolejnych 5 kandydatów (makaron z pesto brokułowym, focaccia, bruschetta, spaghetti alla puttanesca i risotto szafranowe).
- `italian-batch-04.json`: kolejnych 5 dań (cacio e pepe, pasta alla Norma, amatriciana, cannoli siciliani i frittata ziemniaczana); niepewne kalorie i parametry oznaczono w rekordach.
- `italian-batch-05.json`: 6 ostatnich kandydatów włoskich tej kuchni (tortellini in brodo, saltimbocca, pizza marinara, torta Caprese, bavette z pesto i polenta taragna); włoska ma 30 kandydatów przed pełną walidacją.
- `french-batch-01.json`: 5 kandydatów (boeuf bourguignon, coq au vin, bouillabaisse, croque-monsieur i cassoulet); cassoulet ma szacunek kcal, ponieważ źródło zwraca błędne 0 kcal.
- `mexican-batch-01.json`: 5 kandydatów (enchiladas z kurczakiem, tacos z wołowiną, guacamole, tres leches i burrito z czarną fasolą); uwzględniono także masę piersi kurczaka do zmiany w aplikacji.
- `indian-batch-01.json`: 5 kandydatów (kurczak tikka masala, saag paneer, biryani pilau z kurczakiem, kurczak tandoori i saag aloo). Wartości kcal i bazowe składniki pochodzą ze źródeł BBC Good Food; liczby i masy udek/piersi są jawnie oznaczone jako wymagające dopasowania, bo źródła nie podają dokładnej gramatury kawałków.
- `chinese-batch-01.json`: 5 kandydatów (mapo tofu, kurczak słodko-kwaśny, zupa wonton, chow mein z kurczakiem i gong bao chicken). Nie powielono ryżu smażonego z jajkiem, który już znajduje się w katalogu aplikacji.
- `japanese-batch-01.json`: 5 kandydatów (chicken katsu curry, szybki ramen, łosoś teriyaki z pak choi, łosoś miso z makaronem i yaki gyoza). Istniejąca zupa miso z tofu została pominięta jako duplikat kategorii/dania.
- `thai-batch-01.json`: 5 kandydatów (zielone curry z kurczakiem, pad thai z kurczakiem, czerwone curry z krewetkami, kotleciki rybne i kleisty ryż kokosowy z mango). Kcal są wartościami źródłowymi; nie dodano kopii istniejącego curry kokosowego z kurczakiem.
- `american-batch-01.json`: 5 kandydatów (mac and cheese, podwójny cheeseburger, skrzydełka Buffalo, brownies i pecan pie). Uwzględniono podstawę porcji, w tym 32 małe kawałki brownies.
- `french-batch-02.json`: 5 nowych kandydatów (tarte Tatin, crème brûlée, sałatka niçoise, ziemniaki dauphinoise i madeleines), odrębnych od naleśników, ratatouille, zupy cebulowej i quiche w aplikacji.
- `french-batch-03.json`: 4 kandydatów (gougères z Comté, kurczak po prowansalsku, clafoutis z owocami leśnymi i steak frites); warianty pozostałych urządzeń nie są zakładane bez weryfikacji.
- `chinese-batch-02.json`: 5 kolejnych kandydatów (zupa hot & sour, wołowina z brokułami, sajgonki warzywne, chińskie curry z kurczakiem, General Tso).
- `japanese-batch-02.json`: 3 kandydatów (onigiri z kurczakiem, oyakodon i warzywne okonomiyaki), bez powielania katsu, ramen ani gyoza.
- `indian-batch-02.json`: 4 kandydatów (makhani dhal, aloo gobi i dwie różne wersje samos); źródłowe kalorie i gramatury zachowane, warianty urządzeń wymagają dalszej walidacji.
- `japanese-batch-03.json`: 4 kandydatów (bakłażan miso, soba z warzywami, soba z krewetkami, tempeh teriyaki); zachowano źródłowe porcje i wyraźnie oznaczono wysoką sól w daniu z krewetkami.
- `thai-batch-02.json`: 3 kandydatów (larb gai, czerwone curry z łososiem, garnek owoców morza), dobranych bez powielania mango sticky rice ani kotlecików rybnych.
- `chinese-batch-03.json`: 5 kandydatów (placki z dymką, char siu, congee, kurczak hoisin w naleśnikach, żeberka); zaznaczono małe porcje kaloryczne i potrzebę ważenia mięs sprzedawanych na sztuki.
- `american-batch-02.json`: 4 kandydatów (clam chowder, pulled pork, meatloaf, apple pie); nieprecyzyjne ilości źródłowe i dodatki spoza kcal są jawnie opisane.
- `mexican-batch-03.json`: 4 kandydatów (flan, enchiladas wegetariańskie, zupa z kurczakiem, zupa fasolowa z tortillami); oznaczono źródłowe kcal, niepewne masy i wysoką sól.
- `mediterranean-batch-02.json`: 3 kandydatów (spanakopita, pork souvlaki, paella mixta); odnotowano wartości źródłowe, masy mięsa do zważenia i wysoką sól paelli.
- `indian-batch-03.json`: 4 kandydatów (fish mappas, dosa, gulab jamun, mango lassi), poszerzających dania rybne, fermentowane pieczywo, deser i napój.
- `french-batch-04.json`: 4 kandydatów (moules marinières, mousse au chocolat, salmon en croûte, suflet serowy) z zachowaniem źródłowych porcji, kalorii oraz wymagań bezpieczeństwa.
- `japanese-batch-04.json`: 3 kandydatów (wegańskie katsu curry tofu, sushi maki z łososiem, dorayaki z anko), z kaloriami na właściwą jednostkę porcji.
- `thai-batch-03.json`: 4 kandydatów (massaman wołowy, tom kha gai, tom yum z krewetkami, kokosowy bulion warzywny); wskazano wysoką sól w zupach i alergeny.
- `mexican-batch-02.json`: 5 nowych kandydatów (carnitas, quesadillas z czarną fasolą, kukurydza z grilla, churros oraz tacos z grillowaną rybą); kalorii nie mieszamy z dodatkami, które źródła liczą osobno.
- `mediterranean-batch-01.json`: 5 nowych dań: hummus, moussaka, jagnięce kofty, baklava i papryki faszerowane. Z istniejącymi czterema wpisami tej kuchni daje 9 kandydatów.
- Główny katalog aplikacji ma 33 pozycje według ostatniego raportu, lecz nie należy ich traktować jako 33 gotowych rekordów docelowych: część to szkice wymagające próby, a docelowe 10 kuchni po 30 dań nie jest jeszcze zebrane.
- Etap mediów dla tej partii jest odłożony do ukończenia bazy. Zapotrzebowanie robocze: 10 zdjęć dań, 43 ciche wizualizacje kroków; stan gotowe: 0/10 i 0/43.
- `chinese-batch-04.json`: 3 kandydatów: egg foo yung, kurczak salt & pepper z patelni lub piekarnika oraz neutralne bułeczki bao. Źródło bułeczek podaje 119 kcal na sztukę bez nadzienia; kurczak salt & pepper ma wysoką sól źródłową, a ryż jest dodatkiem nieuwzględnionym w kcal.
- `indian-batch-04.json`: 3 kandydatów: warzywne pakory oraz dwa różne curry z krewetkami (Kerala i pomidorowo-groszkowe); odnotowano zmienną absorpcję oleju w pakorach i ryż wyłączony z kcal.
- `american-batch-03.json`: 3 kandydatów: chicken pot pie, southern fried chicken dopiekany w piekarniku oraz ciasto marchewkowe z kremem. Oznaczono kcal zgodne z porcją źródłową, masę sztuk kurczaka do zważenia i warianty urządzeń bez potwierdzenia.
- `mediterranean-batch-03.json`: 3 kandydatów: cukinia i halloumi z dressingiem cytrynowo-kaparowym, komosa z grillowanym halloumi oraz shakshuka w brytyjskim wariancie śniadaniowym. Zaznaczono sól halloumi/bulionu oraz północnoafrykańskie korzenie shakshuki i dodatki spoza kcal.
- `french-batch-05.json`: 1 nowy kandydat, kurczak chasseur. Rozbudowane kroki boeuf bourguignon scalono z wcześniejszym wpisem zamiast tworzyć duplikat; zachowano jedno ID i jeden przepis.
- Rozbudowane materiały do bouillabaisse i croque monsieur wyszukane później zostały scalone z wcześniejszymi rekordami francuskimi, bez zwiększania liczby dań.
- `french-batch-06.json`: 2 kandydatów: bouillabaisse z rouille i grzankami oraz croque-monsieur z beszamelem. Zaznaczono surowe żółtko w rouille, bezpieczeństwo małży i wysoką sól w kanapce.
- `french-batch-07.json`: 2 kandydatów: alpejska tartiflette oraz maślane croissanty z wieloetapowym laminowaniem.
- `chinese-batch-05.json`: 3 kandydatów: pekińskie kluski z wieprzowiną, wegański dan-dan z bakłażanem oraz tofu z makaronem sezamowym. Zachowano źródłowe kalorie i uwagi o wysokiej soli, w tym 3,77 g soli na porcję w makaronie pekińskim.
- `thai-batch-04.json`: 3 kandydatów: pad kra pao z wieprzowiną, ryż smażony z krewetkami i ananasem oraz sałatka z zielonego mango. Odnotowano kcal ryżu (dla dania ryżowego), sól w sosach oraz małą wielkość porcji sałatki.
- `japanese-batch-05.json`: 3 kandydatów: warzywne yaki udon, wieprzowy tonkatsu oraz puszysty sernik chizu keki. Zaznaczono źródłową metodę smażenia kotleta, zmienne zużycie oleju i niezbędną kąpiel wodną sernika.
- `mexican-batch-04.json`: 3 nowe kandydatury: cornbread tamale pie, tres leches i zapiekanka wołowo-ziemniaczana. Tres leches scalono z wcześniejszym wpisem, by nie powielać tego samego ciasta; zostały dwa nowe dania.
- `indian-batch-05.json`: 3 kandydatów: jagnięcy rogan josh, kurczak jalfrezi z ryżem i komosą oraz bezglutenowy naan; źródłowe kalorie zachowano według porcji receptury.
- `indian-batch-06.json`: 3 kandydatów: samosa chaat, keema naan z wołowiną oraz pstrąg tandoori z ziemniakami. Wymagają kontroli dodatków i porcji, szczególnie 978 kcal na porcję keema naan.
- `indian-batch-07.json`: 3 kandydatów: jagnięce vindaloo, wegańskie ziemniaki Bombay i kulfi z karmelizowanymi bananami. Zaznaczono niepewność podstawy porcji kcal w vindaloo (źródłowe 4–6 porcji) oraz bardzo wysoką energię deseru.
- `indian-batch-08.json`: 3 nowych kandydatów domykających kuchnię indyjską do 30: idli, kurczak 65 oraz ziemniaczane aloo paratha. Źródła podają kalorie na sztukę/porcję; w kurczaku smażonym wskazano potrzebę pomiaru wchłoniętego oleju, a pozostałe urządzenia niż źródłowe pozostają niezweryfikowane.
- `french-batch-08.json`: 3 kandydatów — pissaladière, gâteau basque i kaczka à l’orange. Kuchnia francuska ma teraz 28/30; dla kaczki zachowano źródłowe pieczenie etapowe i wskazano potrzebę przygotowania z wyprzedzeniem oraz użycia sondy.
- `french-batch-09.json`: makaroniki z ganache i dżemem oraz ziemniaki Parmentier. Francuska kuchnia jest 30/30; trzeba wyjaśnić podstawę 110 kcal w makaronikach (pojedyncza skorupka czy złożona słodka kanapka).
- `mexican-batch-05.json`: tinga tacos, wołowe pozole i tamales z kurczakiem. Kuchnia meksykańska ma 21/30; w pozole doprecyzowano możliwie dłuższe duszenie wołowiny mimo skróconego czasu w karcie źródła, a tamales mają bardzo wysoką kaloryczność i są liczone na 12 porcji.
- `chinese-batch-06.json`: grzanki krewetkowe z sezamem, morski okoń z pary oraz piersi kaczki z soją i hoisin. Chińska kuchnia ma teraz 25/30; zaznaczono wchłanianie oleju w grzankach i niejasność, czy źródłowe kcal kaczki uwzględniają ryż wymieniony tylko w metodzie.
- `japanese-batch-06.json`: yakitori z dymką, miska ryżowa z wołowiną teriyaki i pancakes soufflé. Japońska kuchnia ma 22/30; ostrzeżenia obejmują 3,7 g soli w yakitori oraz niespójne 89 kcal podane dla pancakes względem ilości składników.
- `japanese-batch-07.json`: dwukrotnie smażone karaage, wołowa nikujaga i tempura warzywna; japońska pula wzrosła do 25/30.
- `japanese-batch-08.json`: saba shioyaki, klasyczne tamagoyaki, chawanmushi, daifuku i takoyaki domykają Japonię do 30/30 kandydatów.
- `thai-batch-05.json`: panang gai z domową pastą, placuszki krewetkowo-kukurydziane i banany w karmelu kokosowym. Tajlandia ma 19/30; curry ma wysoką sól źródłową, a masa nadwyżkowej pasty i ryżu wymagają oddzielnego rozliczenia.
- `thai-batch-06.json`: tajska sałatka wołowa, pad kee mao, zupa z dyni, pstrąg na parze i zupa kurczakowo-batatowa. Kuchnia ma 24/30; bardzo wysoka sól w stir-fry oraz rybie jest wyróżniona, a pozostałe urządzenia wymagają prób.
- `thai-batch-07.json`: som tam, satay, pad pak boong, krewetki z ananasem i kluay buat chi. Tajska kuchnia ma 29/30; kcal dla warzywnego stir-fry jest niepewne, a deser źródłowo ma 75 g cukrów na porcję.
- Stan zaktualizowany 2026-12-09: główny katalog ma 27 wpisów docelowych; staging ma 243 kandydatów docelowych oraz 10 osobnych air fryer bonus. Razem 270/300 kandydatów przed pełną walidacją. Polska, włoska, francuska, meksykańska, indyjska, chińska i japońska mają po 30; tajska 29, amerykańska 16 i śródziemnomorska 15. Pozostałe 6 z 33 wpisów aplikacji to „inna” i nie wliczają się do celu. Rozbicie i braki: `cuisine-target-tracker.md`.




`american-batch-04.json` adds jambalaya kreolska, żeberka BBQ i biscuits & gravy. Kuchnia ma 16/30 kandydatów; kalorie jambalaya odnoszą się do 6 porcji, masa żeber i zakres kcal z dipem są niepewne, a biscuits & gravy ma źródłowo 1172 kcal i 5,93 g soli na porcję oraz rozbieżność czasu w nagłówku i metodzie. Rzeczywiste masy składników sprzedawanych na sztuki trzeba zważyć przed dokładnym przeliczeniem.


`mexican-batch-06.json` dodaje huevos rancheros, pieczone piersi limonkowe oraz burgera z kurczakiem chipotle. Meksykańska ma 24/30 kandydatów. Kurczak limonkowy ma źródłowo 0 kcal, dlatego jawnie oznaczono wstępny szacunek 410 kcal/porcję wymagający przeliczenia z faktycznej masy i skóry; pozostałe dwa przepisy mają wartości źródłowe BBC Good Food.


`mexican-batch-07.json` dodaje ziemniaczany gulasz z papryką, chorizo i jajkiem (BBC Good Food). Meksykańska ma 25/30 kandydatów; danie jest oznaczone jako meksykańskie-inspirowane, a sól bulionu może zmieniać wynik źródłowy.


`mexican-batch-08.json` dodaje kurczaka mole z ryżem, ryż pomidorowy i serowe chiles rellenos. Meksykańska ma 28/30 kandydatów. Kurczak mole bazuje na źródłowym 690 kcal z ryżem; BBC błędnie nazywa mole południowoamerykańskim i ta klasyfikacja jest w rekordzie oznaczona. Dla panierowanych papryk Food Network nie publikuje odczytywalnych kcal, więc podano jawny szacunek 520 kcal z niepewnością wchłonięcia oleju.


`mexican-batch-09.json` domyka Meksyk do 30/30 kandydatów: chiles en nogada oraz aguachile z Sinaloa. Aguachile ma 124 kcal/porcję według wyliczenia USDA przez BerryFit, z surowymi krewetkami i awokado; dopisano wersję obgotowaną oraz ostrzeżenie, że marynata z limonki nie eliminuje ryzyka. Chiles en nogada ma źródłowo 654 kcal i wyraźnie regionalny wariant rodzinny.


`chinese-batch-07.json` uzupełnia chińską pulę do 30/30 kandydatów: pieczona kaczka po pekińsku z naleśnikami, kurczak po kantońsku parzony w bulionie, zupa jajeczna, hongkońskie tarty dan tat i kulki sezamowe jian dui. Oznaczono wysoki tłuszcz/kalorie kaczki i zmienną absorpcję oleju w deserze; kalorie zupy są szacunkiem, bo źródło ich nie podaje.

## Kontynuacja 2026-12-09

- `thai-batch-08.json`: kai jeow (tajski omlet) domyka pulę tajską 30/30. Źródłowe 325 kcal/porcję wyliczono z dużej ilości oleju; realna absorpcja zależy od smażenia i powinna zostać zmierzona.
- `american-batch-05.json`: sloppy joes, corndogi i puszyste pancakes. Amerykańska pula wynosi 19/30; kcal pochodzą ze źródłowych porcji, a olej wchłonięty, bułka i dodatki są zmiennymi.
- `mediterranean-batch-04.json`: gratin rybne, papryki faszerowane indykiem, ratatouille oraz kurczak z grecką sałatką quinoa. Śródziemnomorska pula wynosi 19/30.
- Stan liczników po kontroli: 251 rekordów w staging (bez osobnego zestawu air fryer) + 27 przepisów docelowych w aplikacji = 278/300. Pozostały kuchnie amerykańska 11 i śródziemnomorska 11. Staging to kandydaci do walidacji, nie gotowa integracja aplikacji.
