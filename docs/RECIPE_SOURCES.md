# Źródła i status katalogu

## Media — aktualizacja 2026-12-09

Wyeksportowano z biblioteki Canva 11 bezpłatnych zdjęć i zapisano lokalnie dla: zupy pomidorowej, spaghetti aglio e olio, naleśników, ratatouille, frytek, piersi kurczaka, udek kurczaka, łososia, kiełbasek, muffinów oraz placków ziemniaczanych. Źródło i stan uprawnienia są zapisane w polu `mediaSources`; zdjęcia są w `app/src/main/assets/recipes/` i `web-preview/assets/recipes/`. W aktualnym katalogu 11/33 dań ma zdjęcie, 22 nie mają. Do docelowych 310 dań potrzeba minimum 299 kolejnych zdjęć. Wciąż nie ma pełnego, zweryfikowanego dopasowania wideo/animacji do każdego kroku.

Stan: 2026-12-08. Katalog zawiera 33 wpisy: 22 ze statusem opartym na źródłach oraz 11 wymagających domowej próby. Status „oparty na źródle” oznacza przypisane źródło dla składników, metody lub ustawień; nie oznacza testu na tablecie ani domowym urządzeniu.

## Przepisy kulinarne oparte na źródłach

Kroki w aplikacji są polskim opracowaniem. Tam, gdzie wpis jawnie to zaznacza, ilości lub proporcje uproszczono. Dane z przepisu kulinarnego nie potwierdzają ustawień dla każdego urządzenia.

| Wpis w katalogu | Źródło |
| --- | --- |
| Spaghetti aglio e olio | [BBC Good Food](https://www.bbcgoodfood.com/recipes/spaghetti-aglio-e-olio) |
| Francuskie naleśniki | [BBC Good Food — Classic pancakes](https://www.bbcgoodfood.com/recipes/classic-pancakes) |
| Ratatouille warzywne | [BBC Good Food — Ratatouille](https://www.bbcgoodfood.com/recipes/ratatouille) |
| Risotto z pieczarkami | [BBC Good Food — Mushroom risotto](https://www.bbcgoodfood.com/recipes/mushroom-risotto) |
| Sałatka grecka | [BBC Good Food — Greek salad](https://www.bbcgoodfood.com/recipes/greek-salad) |
| Szakszuka | [BBC Good Food — Shakshuka](https://www.bbcgoodfood.com/us/recipes/shakshuka) |
| Kremowa zupa pomidorowa | [BBC Good Food — Real tomato soup](https://www.bbcgoodfood.com/recipes/real-tomato-soup) |
| Chili con carne | [BBC Good Food — Chilli con carne](https://www.bbcgoodfood.com/recipes/chilli-con-carne-recipe) |
| Placki ziemniaczane | [Everyday Delicious — Polish Potato Pancakes](https://www.everyday-delicious.com/potato-pancakes/) |
| Hiszpańska tortilla ziemniaczana | [BBC Good Food — Real Spanish omelette](https://www.bbcgoodfood.com/recipes/real-spanish-omelette) |
| Puszyste pancakes | [BBC Good Food — Fluffy American pancakes](https://www.bbcgoodfood.com/recipes/american-pancakes) |
| Tajskie curry z kurczakiem | [BBC Good Food — Thai chicken curry](https://www.bbcgoodfood.com/recipes/thai-chicken-curry) |
| Curry z ciecierzycy (Kadala curry) | [BBC Good Food — Chickpea curry](https://www.bbcgoodfood.com/recipes/kadala-curry) |
| Zupa miso z tofu i wakame | [Just One Cookbook — Homemade Miso Soup](https://www.justonecookbook.com/homemade-miso-soup/) |
| Quiche Lorraine | [BBC Good Food — Quiche Lorraine](https://www.bbcgoodfood.com/recipes/quiche-lorraine) |
| Sałatka Caprese | [BBC Good Food Middle East — Caprese salad](https://www.bbcgoodfoodme.com/recipes/caprese-salad/) |

W czterech rozszerzonych wpisach porcje, składniki i czasy odpowiadają lub są jawnie przeliczone z opisanych źródeł. Kroki w aplikacji są własną polską parafrazą, nie kopiują zdjęć. W curry masa 4 filetów została oszacowana jako 500 g, a porcja ryżu została dodana jako osobny dodatek; notatka w źródle opisuje te założenia. Źródłowe wartości kcal dla tortilli i pancakes są tylko punktem odniesienia; aplikacja wylicza własny szacunek z lokalnej tabeli.

Kolejne cztery wpisy opierają się na źródłach i mają pełniejszą metodę: curry z ciecierzycy, dashi i zupa miso, Quiche Lorraine oraz Caprese. W curry przeliczono dwie puszki na około 480 g odsączonej ciecierzycy i dodano 250 g ryżu jako osobny dodatek. W miso przyjęto 4 porcje z około 4 cups dashi, a w Caprese wykorzystano źródłowe 4 porcje. Quiche korzysta z podpieczonego spodu 24 cm ze źródła.

## Warianty Tefal EY8328E0

Sześć wariantów — frytki, filety z kurczaka, udka, łosoś, kiełbaski i muffiny — oparto na tabeli ustawień producenta [Tefal Easy Fry Infrared EY8328E0](https://tefal.ru/sites/default/files/product_instructions/documents/5759_aerogril-tefal-easy-fry-infrared-ey8328e0_instrukciya-po-ispolzovaniyu.pdf). Uzupełniono kroki o obracanie filetów i udek w połowie czasu zgodnie z tabelą. Wpisy drobiowe dodatkowo odsyłają do zalecenia USDA FSIS: co najmniej 73,9°C wewnątrz. Nie są sprawdzone na domowym egzemplarzu.

Pełną, sprawdzoną tabelę urządzenia i ograniczenia danych wagowych zapisano w [Tefal EY8328E0 — tabela producenta](TEFAL-EY8328E0-cooking-guide.md). Tabela obejmuje 23 pozycje, ale tylko część ma gramaturę; dla filetów i udek podaje liczbę sztuk, nie ich wagę. Czasy są orientacyjne i nie tworzą dokładnego przelicznika „gramy → minuty”. Aplikacja nie ekstrapoluje takich czasów.

## Szkice do sprawdzenia

Pozostałe 19 pozycji opracowano lokalnie jako dane startowe. Każdy ma status `NEEDS_HOME_TRIAL`, własne kroki dla wskazanej metody i nie jest przedstawiany jako sprawdzony przepis. Czasy, proporcje i ustawienia wymagają praktycznej próby i dalszej korekty.

## Zdjęcia

Katalog nie zawiera fotografii potraw. Każdy wpis używa jawnej grafiki zastępczej. Nie dodano przypadkowych zdjęć ani zdjęć ze stron źródłowych.

## Kalorie

Lokalne średnie kcal dla popularnych składników pochodzą z [USDA FoodData Central](https://fdc.nal.usda.gov/); w tych aktualizacjach dodano surowe ziemniaki, mleko kokosowe z puszki, cukier granulowany, odsączoną ciecierzycę, tofu jedwabiste, pastę miso i szpinak. Szacunki aplikacji są przybliżone; nieobsługiwane składniki i jednostki są wskazywane jako braki. Kcal z oryginalnego przepisu nie są przepisywane jako wynik aplikacji.

## Kandydaci odrzuceni

Na tym etapie nie prowadzono osobnej listy odrzuconych kandydatów. Niezaadaptowane pozycje pozostają poza katalogiem i nie są zaliczane do jego liczby.
