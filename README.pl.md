<div align="center">

[🇬🇧 English](README.md) &nbsp;|&nbsp; **🇵🇱 Polski**

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.svg">
  <img src="docs/assets/banner-light.svg" alt="Typeway Launcher — szybki, prywatny launcher na Androida z klawiaturą na pierwszym miejscu" width="100%">
</picture>

# Typeway Launcher

**Szybki, prywatny, stawiający klawiaturę na pierwszym miejscu launcher na Androida** — w 100% darmowy do użytku osobistego, bez reklam, trackerów i paywalli.

[![Najnowsze wydanie](https://img.shields.io/github/v/release/Filmowca/Typeway-Launcher?style=for-the-badge&label=Wydanie&color=6D5BD0&logo=github&logoColor=white)](https://github.com/Filmowca/Typeway-Launcher/releases/latest)
[![Łączna liczba pobrań](https://img.shields.io/github/downloads/Filmowca/Typeway-Launcher/total?style=for-the-badge&label=Pobrania&color=4F46E5)](https://github.com/Filmowca/Typeway-Launcher/releases)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Filmowca/Typeway-Launcher/build.yml?branch=main&style=for-the-badge&label=Android%20CI&logo=githubactions&logoColor=white)](https://github.com/Filmowca/Typeway-Launcher/actions/workflows/build.yml)
[![Android 8.0+ (minSdk 26)](https://img.shields.io/badge/Android-8.0%2B%20%28minSdk%2026%29-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Filmowca/Typeway-Launcher#faq)
[![Licencja: darmowa do użytku osobistego • wszelkie prawa zastrzeżone](https://img.shields.io/badge/Licencja-Darmowa%20do%20u%C5%BCytku%20osobistego%20%E2%80%A2%20Wszelkie%20prawa%20zastrze%C5%BCone-EBD071?style=for-the-badge&labelColor=3D2E00)](LICENSE)

[🌐 Interaktywne demo i pobieranie](https://Filmowca.github.io/Typeway-Launcher/) &nbsp;·&nbsp; [🎬 Wideo promocyjne](#promo-video) &nbsp;·&nbsp; [⬇️ Pobierz](#download) &nbsp;·&nbsp; [✨ Funkcje](#features) &nbsp;·&nbsp; [🔒 Prywatność](#privacy) &nbsp;·&nbsp; [📄 Polityka prywatności](PRIVACY_POLICY.md) &nbsp;·&nbsp; [❓ FAQ](#faq) &nbsp;·&nbsp; [☕ Wsparcie](#support)

</div>

---

<a id="download"></a>

## ⬇️ Pobierz i aktualizuj

<p align="center">
  <a href="https://Filmowca.github.io/Typeway-Launcher/">
    <img src="https://img.shields.io/badge/%E2%96%B6%20Interaktywne%20demo%20i%20pobieranie-Filmowca.github.io%2FTypeway--Launcher-6D5BD0?style=for-the-badge&logo=githubpages&logoColor=white" alt="Otwórz interaktywne demo Typeway i stronę pobierania">
  </a>
  &nbsp;
  <a href="https://github.com/Filmowca/Typeway-Launcher/releases/latest">
    <img src="https://img.shields.io/badge/Pobierz%20najnowszy%20APK-GitHub%20Releases-4F46E5?style=for-the-badge&logo=github&logoColor=white" alt="Pobierz najnowszy APK Typeway z GitHub Releases">
  </a>
</p>

> **🌐 Live Interactive Demo & Download Page / Interaktywne demo i pobieranie:** **[Filmowca.github.io/Typeway-Launcher](https://Filmowca.github.io/Typeway-Launcher/)** — wypróbuj działający symulator telefonu, przełącz palety pastelowe, zobacz AMOLED i pobierz najnowszy podpisany APK w jednym miejscu.

Pobierz podpisany plik **`typeway-v<version>-github-release.apk`** z [najnowszego wydania na GitHubie](https://github.com/Filmowca/Typeway-Launcher/releases/latest).

- **Bezpośrednia instalacja APK** — pobierz podpisane wydanie, zezwól na instalację z menedżera plików lub przeglądarki, otwórz plik i wybierz **Typeway** jako domyślny pulpit. Domyślny launcher możesz zmienić w każdej chwili w ustawieniach Androida.
- **Wbudowany aktualizator w aplikacji** — otwórz **Ustawienia Typeway → Kopia zapasowa i aktualizacje → Sprawdź aktualizacje → Pobierz i zainstaluj aktualizację**. Wydanie GitHub wybiera wyłącznie podpisany plik `-github-release.apk` (z zgodnością z dawnym `-release.apk`, ignorując `-galaxy-*`, `-unsigned.apk` i preferując wydanie nad wersją debug), weryfikuje pobranie, przekazuje APK do systemowego instalatora pakietów i w razie potrzeby prowadzi przez zgodę „Instaluj nieznane aplikacje”.
- **Wydanie Samsung Galaxy Store** — wariant `galaxy` zachowuje ten sam pakiet `com.typeway.launcher` i klucz podpisywania, wyłącza i ukrywa aktualizator GitHub, nigdy nie deklaruje `REQUEST_INSTALL_PACKAGES` i aktualizuje się przez Galaxy Store. Kopia zapasowa, pogoda, wszystkie funkcje launchera i dobrowolna karta wsparcia pozostają dostępne. Szczegóły w [`store/galaxy/README.md`](store/galaxy/README.md).
- **Wsparcie Obtainium** — wklej `https://github.com/Filmowca/Typeway-Launcher` w [Obtainium](https://github.com/ImranR98/Obtainium), aby automatycznie śledzić wydania GitHub.
- **Wydania zapasowe** — jeśli wydanie zostanie zbudowane bez sekretów podpisywania, publikowany jest zapasowy plik `-debug.apk`. Zalecane są podpisane wydania release, dzięki którym każda aktualizacja instaluje się czysto na poprzedniej wersji.

> **Aktualna wersja źródeł:** `1.2.1` (`versionCode = 16`) · Android 8.0+ (`minSdk 26`) · `targetSdk 35`

---

<a id="promo-video"></a>

## 🎬 Materiał wideo promocyjny

<p align="center">
  <a href="https://Filmowca.github.io/Typeway-Launcher/#video">
    <img src="https://img.shields.io/badge/%E2%96%B6%20Obejrzyj%20wideo%20promocyjne-Strona%20Typeway-6D5BD0?style=for-the-badge&logo=githubpages&logoColor=white" alt="Obejrzyj wideo promocyjne Typeway Launcher na stronie projektu">
  </a>
  &nbsp;
  <a href="docs/assets/typeway-promo-en.mp4">
    <img src="https://img.shields.io/badge/Bezpo%C5%9Bredni%20MP4%20(1080%C3%971920)-docs%2Fassets%2Ftypeway--promo--en.mp4-4F46E5?style=for-the-badge&logo=github&logoColor=white" alt="Otwórz lub pobierz pionowe wideo promocyjne MP4">
  </a>
</p>

> Obejrzyj pionową prezentację 9:16 bezpośrednio we wbudowanym odtwarzaczu na **[Filmowca.github.io/Typeway-Launcher/#video](https://Filmowca.github.io/Typeway-Launcher/#video)** (lokalny plik MP4, zero trackerów YouTube) lub otwórz [`docs/assets/typeway-promo-en.mp4`](docs/assets/typeway-promo-en.mp4).

---

<a id="screenshots"></a>

## 📸 Zrzuty ekranu i pokaz wizualny

<p align="center">
  <a href="https://Filmowca.github.io/Typeway-Launcher/">
    <img src="https://img.shields.io/badge/Otw%C3%B3rz%20interaktywne%20demo%20i%20pobieranie-Filmowca.github.io%2FTypeway--Launcher-6D5BD0?style=for-the-badge&logo=githubpages&logoColor=white" alt="Otwórz interaktywne demo Typeway i stronę pobierania">
  </a>
</p>

<p align="center">
  <img src="docs/assets/showcase-strip.svg" alt="Typeway Launcher — pasek prezentacyjny z czterema prawdziwymi zrzutami aplikacji: Pulpit, wyszukiwanie od dołu, lista A–Z i karta Teraz odtwarzane Material You" width="100%">
</p>

<table align="center">
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/pl/01-home.svg" alt="Pulpit Typeway z At a Glance, poziomymi ulubionymi, paskiem wyszukiwania i klawiaturą SwiftKey" width="100%">
      <br><sub><b>🏠 Pulpit</b><br>At a Glance, poziome ulubione,<br>pasek wyszukiwania i SwiftKey</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/pl/02-search.svg" alt="Wyszukiwanie Typeway od dołu z aplikacjami Maps, Metrolist, MindMylo i Messenger nad paskiem wyszukiwania i klawiaturą" width="100%">
      <br><sub><b>🔎 Wyszukiwanie</b><br>Wyniki od dołu ze skrótami web<br>i najlepszym wynikiem nad klawiaturą</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/pl/03-all-apps.svg" alt="Lista A–Z Typeway z paskiem Najczęściej używane, ikonami aplikacji, alfabetyczną listą i paskiem liter" width="100%">
      <br><sub><b>🔤 Wszystkie apki</b><br>Pasek Najczęściej używane, ikony<br>i natychmiastowy pasek A–Z</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/pl/04-now-playing.svg" alt="Pulpit Typeway z materiałową kartą Teraz odtwarzane nad poziomymi ulubionymi" width="100%">
      <br><sub><b>🎵 Teraz odtwarzane</b><br>Karta Material You zintegrowana<br>nad ulubionymi</sub>
    </td>
  </tr>
</table>

<p align="center"><sub>Prawdziwe zrzuty aplikacji Typeway oprawione w czytelne SVG (EN i PL w <code>docs/screenshots/framed/</code>). Wygenerujesz je ponownie przez <code>python3 scripts/frame_screenshots.py</code> (szczegóły w <a href="docs/screenshots/README.md"><code>docs/screenshots/README.md</code></a>).</sub></p>

---

<a id="features"></a>

## ✨ Funkcje

### ⌨️ Wyszukiwanie od dołu — klawiatura na pierwszym miejscu

- **Najlepszy wynik tuż nad klawiaturą** — lista wyników rośnie od dołu: aplikacja nr 1, dokładna szybka akcja, wynik kalkulatora albo wyszukiwanie w sieci znajduje się pod kciukiem i ma dyskretne oznaczenie `↵`. Enter/Szukaj uruchamia pierwszy wynik.
- **Inteligentne dopasowanie lokalne** — polskie i typowe łacińskie znaki diakrytyczne (`zabka` → `Żabka`, `lodz` → `Łódź`), dopasowanie prefiksów i początków słów, akronimy (`yt`, `gm`), tolerancja literówek Damerau-Levenshteina, dopasowanie podciągów i deterministyczny ranking.
- **Lokalny ranking frekwencji** — malejące w czasie użycie aplikacji połączone z ostatnimi wyborami wyszukiwania, przechowywane wyłącznie na urządzeniu.
- **Własne aliasy i ukryte aplikacje** — dodawaj aliasy/tagi oddzielone przecinkami (np. `bank, przelew`) i ukrywaj apki w wyszukiwaniu. Ukryte aplikacje odkryjesz tajną frazą (domyślnie `#tajne`, można wyczyścić, aby wyłączyć) z opcjonalną blokadą biometryczną lub PIN-em urządzenia.
- **Kalkulator offline, jednostki, waluty, notatki i minutniki** — bezpieczne działania (`12*(3+4)`, `^`, `%`, przecinki dziesiętne), przeliczenia długości/masy/temperatury (`50 km to mi`, `25 c na f`), opcjonalny przelicznik walut (`100 usd pln`, buforowane kursy EBC / Frankfurter), szybkie lokalne notatki (`+kup mleko`, `notatki` / `notes`) oraz minutniki i alarmy (`timer 5m`, `budzik 7:30`). Dotknięcie lub Enter kopiuje albo uruchamia akcję.
- **Skróty wyszukiwania (!bangs), skróty apek i stron WWW** — szybkie wyszukiwanie z prefiksami `!g`, `!yt`, `!m`, `!w`, `!gh` (oraz własne skróty), wyszukiwanie natywnych skrótów wewnątrz aplikacji oraz przypinanie własnych skrótów stron WWW z przeglądarki („Dodaj do ekranu głównego”).
- **Szybkie akcje systemowe** — latarka (przełączanie `CameraManager.setTorchMode` bez uprawnienia do kamery, ze wskaźnikiem WŁ./WYŁ.), Wi-Fi, Bluetooth, bateria, dźwięk i głośność, wyświetlacz i jasność, aplikacje oraz ustawienia telefonu — dopasowywane po polsku i angielsku.
- **Opcjonalne źródła uniwersalne** — **Kontakty** (wyszukiwanie po nazwie i cyfrach numeru, do 4 wyników z akcjami Zadzwoń / SMS / WhatsApp, pamięć tylko podręczna), **Wydarzenia kalendarza** (wyszukiwanie nadchodzących lokalnych wydarzeń prosto z paska) oraz **Pliki lokalne** (wybrane foldery SAF albo tryb wszystkich plików, maks. 4 poziomy / 3000 plików, ikony typów plików, folder nadrzędny, rozmiar, otwieranie przez SAF lub `FileProvider`).
- **Wyszukiwanie w sieci** — DuckDuckGo, Google, Startpage, Brave Search lub wyłączone; wiersz wyszukiwania w sieci pojawia się nad wynikami lokalnymi albo na pozycji `0`, gdy lokalnie nic nie pasuje.

### 🏡 Spokojny pulpit i At a Glance

- **Pulpit naprawdę na tapecie** — przezroczyste okno nad tapetą z jednym regulowanym przyciemnieniem (0–70%, domyślnie 30%); Ustawienia, okna wyboru i dolne arkusze pozostają czytelnymi, kryjącymi powierzchniami Material 3.
- **Bezkartowy nagłówek At a Glance** — duży zegar, zlokalizowana data, ikona pogody i temperatura w jednej linii z niezależnie klikalnymi segmentami oraz 1–2 najbliższe lokalne wydarzenia kalendarza z kolejnych 48 godzin.
- **Typografia i wyrównanie** — kolor tekstu pulpitu (Auto dopasowujące się do jasności tapety / Jasny / Ciemny), wyrównanie nagłówka do lewej lub środka oraz cztery grubości czcionki zegara (Lekka, Zwykła, Średnia, Pogrubiona).
- **Pogoda po Twojemu** — wbudowane **Open-Meteo** z wyszukiwaniem miasta (bez uprawnienia do lokalizacji), **MET Norway** Locationforecast 2.0 compact albo tryb samego widżetu **mi. Weather**; opcjonalna przybliżona lokalizacja; lokalny cache z odświeżaniem co 30 minut i działaniem offline.
- **Zunifikowany panel multimediów i widżetów** — jeden przezroczysty, przesuwany w lewo i w prawo `HorizontalPager` łączy dopracowaną **kartę Teraz odtwarzane w stylu Material You** z natywnymi widżetami Androida (`AppWidgetHost`) — bez pionowej listy i bez osobnego paska pod zegarem. Karta ma stałą, czystą wysokość ~104 dp, pokazuje okładkę 56 dp (bezpiecznie zmniejszoną do ~128 px), tytuł, wykonawcę, cienki pasek postępu, poprzedni/następny oraz animowany, wyrazisty przycisk odtwarzania/pauzy; dotknięcie dowolnego miejsca karty niezawodnie otwiera odtwarzającą aplikację na Androidzie 14/15/16 (tryb BAL dla `PendingIntent` z kontekstem pierwszoplanowej Activity + fallbacki launch-intent i `LauncherApps` dla profili). Strony pojawiają się tylko wtedy, gdy są potrzebne, więc panel zajmuje 0 dp, gdy nie ma multimediów ani widżetów.
- **Indywidualne wysokości widżetów i płynne przesuwanie** — każdy widżet ma własną wysokość, inteligentny domyślny rozmiar z metadanych dostawcy (92–220 dp) oraz niezależne chipsy **Mały / Średni / Duży / XL** (92 / 136 / 184 / 236 dp) w **Ustawienia → Pulpit i widżety → Widżety** obok zmiany kolejności/usuwania. Przesuwanie płynnie animuje wysokość między stronami, zawsze ograniczoną do zmierzonego budżetu pionowego, więc Ulubione ani pasek wyszukiwania nigdy nie są przycinane. Starsze widżety bez indywidualnej wysokości korzystają z poprzedniego ustawienia globalnego.
- **Niżej, bliżej aplikacji** — wybierz **Nad ulubionymi** lub **Pod ulubionymi** (domyślnie pod ulubionymi, tuż nad paskiem wyszukiwania) w **Ustawienia → Pulpit i widżety**, obok zapasowej wysokości panelu, zmiany kolejności/usuwania widżetów i dodawania widżetów.
- **Układ bez przycinania** — `BoxWithConstraints` nad paskiem wyszukiwania + IME gwarantuje, że pasek wyszukiwania, Ulubione (1 lub 2 rzędy), skompaktowane At a Glance i płynnie ograniczany panel multimediów i widżetów nigdy się nie nakładają ani nie są przycinane.
- **Poziome ulubione, foldery i tryb tekstowy** — bezramkowy dock nad paskiem wyszukiwania z 1 lub 2 w pełni widocznymi rzędami (`LazyHorizontalGrid`), poziomym przewijaniem, drobnym wskaźnikiem przewijania, regulowanym rozmiarem ikon (32–56 dp), 4/5/6 kolumnami, włączanymi/wyłączanymi nazwami, kompaktowymi pigułkami lub minimalistycznym **trybem tekstowym**. Foldery otwierają arkusz Material 3 z szybkim uruchamianiem i edycją w miejscu; menu długiego naciśnięcia pokazuje natywne skróty aplikacji, przypinanie, alerty czasu, zmianę nazwy/ikony i bezpośrednie Odinstaluj.
- **Blokada obrotu pulpitu i układ poziomy** — domyślna blokada orientacji pionowej samego pulpitu lub adaptacyjny, dwukolumnowy układ poziomy na telefonach, składakach i tabletach.
- **Delikatny przewodnik pierwszego uruchomienia** — pomijalny 3-krokowy przewodnik (powitanie + domyślny launcher, wybór startowych ulubionych, opcjonalne miasto Open-Meteo), który można uruchomić ponownie z Ustawienia → O Typeway.
- **Osobna ikona „Ustawienia Typeway”** — Ustawienia otworzysz z listy aplikacji dowolnego launchera Androida, z przycisku Otwórz instalatora APK, z wyszukiwania Typeway (`settings` / `ustawienia`) oraz z listy A–Z.

### 🎨 Material You, pastele i dostosowywanie

- **Material You + ręcznie dobrane palety** — domyślnie dynamiczne kolory tapety na Androidzie 12+, a do tego 6 pastelowych palet (**Szałwia, Lawenda, Brzoskwinia, Błękit, Piasek, Róż**) i czysty **Monochromatyczny** motyw, każdy z czytelnymi wariantami jasnym i ciemnym.
- **Kontrola wyglądu** — motyw aplikacji (Systemowy / Jasny / Ciemny), tryb **AMOLED — prawdziwa czerń** z czarnym tłem i pogłębionymi powierzchniami oraz lokalne okrągłe próbki palet z aktywnym znacznikiem.
- **Zewnętrzne paczki ikon Androida** — obsługa standardowych paczek `appfilter.xml` odkrywanych przez intencje motywów ADW, Nova, Go, LauncherPro i TeslaUnread, parsowanych z `res/xml` lub `assets/`, z buforowaniem LRU, zapasowym dopasowaniem po pakiecie i automatycznym powrotem do ikon systemowych po odinstalowaniu paczki.
- **Ikony tematyczne Material You** — na Androidzie 13+ aplikacje z monochromatyczną warstwą ikony adaptacyjnej są barwione kolorami aktywnej palety `primaryContainer` / `onPrimaryContainer`; pozostałe zachowują zwykłą ikonę.
- **Kształty ikon adaptacyjnych, własne nazwy/ikony i matowe szkło** — maskowanie ikon adaptacyjnych (Koło, Squircle, Zaokrąglony kwadrat, Łezka, Kamyk), zmiana nazwy lub ikony dowolnej aplikacji oraz subtelne rozmycie tła Android 12+ na pasku wyszukiwania i arkuszach.
- **Kropki powiadomień, pauza uważności i alerty czasu** — opcjonalne liczniki powiadomień na ikonach, spokojna 3–5 s pauza oddechowa przed wybranymi rozpraszającymi aplikacjami oraz opcjonalne **powiadomienia o czasie korzystania** z wybranej aplikacji po **5, 15, 30 i 60 minutach** aktywnego użycia.
- **Wiele profili, Samsung Dual Messenger i Android 15+** — odczyt wszystkich profili `UserManager`, oznaczenia aplikacji służbowych/sklonowanych, czytelne oznaczenia aplikacji zarchiwizowanych/wstrzymanych (Android 15+), klucze z profilem (`#user:<serial>`) oraz uruchamianie aplikacji, skrótów i ulubionych na właściwym profilu — przy pełnej zgodności wstecznej ulubionych, aliasów i kopii zapasowych.

### 🖐️ Wygoda jednej ręki i własne dane

- **Gesty jednej ręki i gest w górę na Ulubionych** — przesunięcie w dół na pulpicie rozwija powiadomienia, w górę otwiera listę A–Z, opcjonalne **podwójne dotknięcie blokujące ekran** (Android 9+, Ułatwienia dostępu), konfigurowalne gesty **w lewo / w prawo na pulpicie** oraz **przesunięcie w górę na wybranej ikonie Ulubionych** uruchamiające dodatkową akcję lub aplikację.
- **Spokojnie uporządkowane Ustawienia** — czytelne centrum z siedmioma pod-ekranami w grupach *Personalizacja i doświadczenie* (Wygląd i kolory, Pulpit i widżety, Wyszukiwanie i klawiatura, Lista aplikacji i ukryte) oraz *System i aplikacja* (Gesty i uprawnienia, Kopia zapasowa i aktualizacje, O Typeway), spójna typografia, karty przyjazne AMOLED (`#121212`), dynamiczne jednoliniowe podsumowania, linki z Snackbarów i banerów aktualizacji oraz wskazówki **ograniczonych ustawień** Androida 15/16 z przyciskiem **Otwórz informacje o aplikacji**.
- **Szybka lista A–Z i automatyczne kategorie** — zaczyna się od razu od pierwszej sekcji alfabetycznej z opcjonalnymi zakładkami kategorii (*Wszystkie, Społeczność, Gry, Media, Narzędzia, Finanse, Produktywność, System*); natychmiastowy pasek liter bez progu ruchu (strefa dotyku 44 dp standardowa / 58 dp powiększona, 10 dp marginesu od krawędzi, przyciąganie do najbliższej sekcji, pływająca bańka z literą, wyraźne wibracje `CLOCK_TICK`, ustawienie prawej/lewej strony) z dolnym skokiem `★`; gest przesunięcia w górę otwierający listę. Opcjonalna sekcja **Ostatnio zainstalowane** (domyślnie) lub **Najczęściej używane** (5–8 aplikacji) znajduje się na samym dole pod **Z**, z nagłówkiem w stylu A–Z, subtelnym separatorem, datą instalacji i tym samym menu długiego naciśnięcia. Każdy wiersz A–Z obsługuje długie naciśnięcie otwierające pełne wspólne menu aplikacji (skróty, ulubione, foldery, aliasy, zmiana nazwy/ikony, alerty czasu, ukrycie, informacje i **Odinstaluj** dla aplikacji niesystemowych), aktualizując listę na żywo. Otwarcie listy A–Z **zawsze** czyści fokus wyszukiwania i chowa klawiaturę dowolnej klawiatury zewnętrznej do powrotu na pulpit.
- **Ergonomia klawiatury** — automatyczny fokus klawiatury po powrocie, konfigurowalne chowanie/pokazywanie, chowanie przy przewijaniu wyników, automatyczne chowanie klawiatury na liście A–Z (fokus wyszukiwania wyłączony na czas otwartej listy), przełącznik czyszczenia wyszukiwania po otwarciu apki, przełącznik Enter = pierwszy wynik oraz akcja systemowego przycisku Home, która zawsze zamyka nakładki i domyślnie zeruje wyszukiwanie oraz wysuwa klawiaturę (albo Otwórz listę A–Z / Nic).
- **Delikatna dobrowolna prośba o wsparcie** — ciepła pastelowa karta po 2 dniach (bez pola wyboru), drugie przypomnienie po ~90 dniach lub co kwartał z opcją **Nie wyświetlaj nigdy ponownie**, przyciski Suppi.pl / Ko-fi w kolejności językowej i 3-sekundowy cooldown zamknięcia; nigdy podczas onboardingu, wyszukiwania ani nakładek, a rezygnacja jest przenoszona w kopiach zapasowych.
- **Wibracje dotykowe** — delikatna haptyka `CLOCK_TICK` / `CONTEXT_CLICK` / `CONFIRM` dla liter listy A–Z, otwierania/zamykania folderów, kopiowania wyniku kalkulatora, włączania latarki i menu długiego naciśnięcia, z globalnym przełącznikiem.
- **Lokalna kopia zapasowa JSON** — czytelny, wersjonowany JSON (`"schemaVersion": 1`) przez Storage Access Framework Androida (`CreateDocument` / `OpenDocument`); obejmuje klawiaturę/wyszukiwanie, wygląd/pulpit, ulubione i foldery, aliasy/ukryte apki, dostawców oraz opcjonalne statystyki użycia. Bez uprawnień do pamięci; identyfikatory widżetów związane z urządzeniem nie są przenoszone.
- **Dwujęzyczny i prywatny** — pełny interfejs polski i angielski, zero reklam, trackerów, analityki, telemetrii, paywalli i kont w chmurze.

---

<a id="privacy"></a>

## 🔒 Prywatność i przejrzystość uprawnień

Typeway jest **lokalny od samego początku**. Brak reklam, trackerów, analityki, telemetrii, synchronizacji chmurowej, zdalnej konfiguracji, identyfikatorów reklamowych i paywalli.

> **Pełna dwujęzyczna polityka prywatności:** [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) · [wersja online](https://filmowca.github.io/typeway-launcher/privacy.html)

Ustawienia, ulubione, użycie/frekwencja, aliasy, widżety i cache pogody są przechowywane lokalnie w Jetpack Preferences DataStore (+ JSON `kotlinx.serialization`); kontakty i indeks plików żyją tylko w pamięci; kopia w chmurze Androida jest wyłączona (`allowBackup="false"`).

Sieć jest używana tylko przez funkcje, które świadomie włączysz lub uruchomisz: pogoda (Open-Meteo / MET Norway), ręczne wyszukiwanie miasta oraz ręczne sprawdzanie/pobieranie aktualizacji z GitHuba. Wrażliwe uprawnienia runtime są proszone **wyłącznie** po włączeniu odpowiedniej funkcji w Ustawieniach — nigdy przy starcie.

| Uprawnienie | Wymagane / opcjonalne | Dokładny cel na urządzeniu |
| --- | --- | --- |
| `QUERY_ALL_PACKAGES` | **Wymagane** | Listowanie zainstalowanych aplikacji, nazw, ikon, skrótów i zewnętrznych paczek ikon we wszystkich profilach, aby pojawiały się w wyszukiwaniu, ulubionych i na liście A–Z. Nic nie jest wysyłane. |
| `INTERNET` | **Wymagane** (tylko funkcje online) | Pobieranie pogody Open-Meteo / MET Norway i wyników wyszukiwania miast po włączeniu pogody, buforowanych kursów walut EBC / Frankfurter po włączeniu przelicznika oraz sprawdzanie/pobieranie aktualizacji GitHub po dotknięciu **Sprawdź aktualizacje**. Brak endpointów reklamowych ani analitycznych. |
| `REQUEST_INSTALL_PACKAGES` | **Opcjonalne** (tylko wariant `github`) | Przekazanie pobranego przez użytkownika APK aktualizacji do systemowego instalatora pakietów. Android dodatkowo pyta o zgodę „Instaluj nieznane aplikacje” dla Typeway. Nie jest deklarowane w wariancie Galaxy Store. |
| `REQUEST_DELETE_PACKAGES` | **Wymagane** (normalne; potwierdzenie systemowe) | Uruchamia systemowe okno odinstalowywania po dotknięciu **Odinstaluj** w menu długiego naciśnięcia aplikacji. Android zawsze wymaga jawnego potwierdzenia użytkownika. |
| `SET_ALARM` | **Wymagane** (normalne; bez okna runtime) | Przekazuje polecenia `timer` i `budzik`/`alarm` z wyszukiwarki wprost do systemowej aplikacji Zegar. |
| `READ_CALENDAR` | **Opcjonalne** | Odczyt lokalnych wydarzeń kalendarza dla At a Glance (najbliższe 48 godzin) oraz opcjonalnego wyszukiwania wydarzeń. Proszone tylko po włączeniu funkcji; wydarzenia nie są wysyłane ani zapisywane przez Typeway. |
| `ACCESS_COARSE_LOCATION` | **Opcjonalne** | Odczyt przybliżonej lokalizacji urządzenia dla automatycznej pogody tylko po wybraniu **Moja lokalizacja**; wysyłane wyłącznie jako współrzędne do wybranego dostawcy pogody. Ręczne wyszukiwanie miasta nie wymaga lokalizacji. |
| `READ_CONTACTS` | **Opcjonalne** | Lokalne wyszukiwanie kontaktów po nazwie i cyfrach numeru z akcjami Zadzwoń / SMS / WhatsApp. Proszone tylko po włączeniu **Wyszukuj kontakty**; kontakty są buforowane wyłącznie w pamięci. |
| `POST_NOTIFICATIONS` | **Opcjonalne** (Android 13+) | Wyświetlanie lokalnych powiadomień o czasie korzystania z wybranej aplikacji (po 5, 15, 30 i 60 min). Proszone tylko po włączeniu przypomnień o czasie. |
| `PACKAGE_USAGE_STATS` | **Opcjonalne** (systemowy Dostęp do danych o użyciu) | Pomiar czasu na pierwszym planie wyłącznie dla aplikacji, dla których użytkownik włączył powiadomienia o czasie użycia. Dane nie są nigdzie wysyłane. |
| `USE_BIOMETRIC` | **Wymagane** (normalne przy instalacji; bez okna runtime) | Umożliwia systemowy `BiometricPrompt` dla opcjonalnej blokady ukrytych aplikacji biometrią lub PIN-em urządzenia. Uwierzytelnianie i dane biometryczne pozostają w systemowym oknie Androida; ochrona jest domyślnie wyłączona. |
| `MANAGE_EXTERNAL_STORAGE` | **Opcjonalne** | Tryb wyszukiwania **Wszystkie pliki lokalne** (bezpośrednia kompilacja APK z GitHuba) dopiero po jego wybraniu i przyznaniu dostępu w ustawieniach systemowych. Indeksuje w pamięci maks. 4 poziomy katalogów / 3000 plików, pomijając ukryte foldery z kropką i `Android/`. Tryb **Wybrane foldery** SAF nie wymaga szerokich uprawnień do pamięci. |
| `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) | **Opcjonalne** | Starsze uprawnienie do pamięci dla trybu **Wszystkie pliki lokalne** na Androidzie 8–12 (API 26–32). Nie jest proszone na Androidzie 13+. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | **Opcjonalne** (systemowy Dostęp do powiadomień) | Chroni `TypewayNotificationListenerService`; wymaga przyznania Dostępu do powiadomień w ustawieniach systemowych. Używane przez opcjonalne sterowanie multimediami **Teraz odtwarzane** (aktywne sesje `MediaSessionManager`) oraz liczniki kropek powiadomień w pamięci. Treść powiadomień nigdy nie jest zapisywana ani wysyłana. |
| `BIND_ACCESSIBILITY_SERVICE` | **Opcjonalne** (systemowe Ułatwienia dostępu) | Chroni `TypewayAccessibilityService` dla niezawodnego rozwijania panelu powiadomień gestem w dół (`GLOBAL_ACTION_NOTIFICATIONS`) oraz opcjonalnych gestów blokady ekranu / panelu powiadomień. Zadeklarowane z `canRetrieveWindowContent="false"` — Typeway nigdy nie odczytuje zawartości ekranu. |

> **Brak uprawnienia `CAMERA`:** szybka akcja latarki przełącza tylną latarkę przez `CameraManager.setTorchMode()` (zero uprawnienia do kamery od Androida 6+). Kopia zapasowa i przywracanie korzystają z SAF, więc nie wymagają uprawnień do pamięci.

---

<a id="faq"></a>

## ❓ FAQ

**Czy Typeway naprawdę jest darmowy?**
Tak — w 100% darmowy do użytku osobistego i niekomercyjnego, ze wszystkimi funkcjami odblokowanymi. Brak reklam, trackerów, analityki, paywalli i planów „Pro”. Opcjonalne linki wsparcia to jedyny element około-wsparciowy.

**Co oznacza model Source-Available?**
Typeway jest **Source-Available — Free for Personal Use (All Rights Reserved)** — darmowy do użytku osobistego, wszelkie prawa zastrzeżone. Kod źródłowy publikujemy wyłącznie dla przejrzystości prywatności i bezpieczeństwa oraz wglądu; kopiowanie, modyfikowanie, rozpowszechnianie, tworzenie klonów/pochodnych i użycie komercyjne wymagają uprzedniej pisemnej zgody Filmowca. Zobacz [`LICENSE`](LICENSE).

**Jakie wersje Androida są obsługiwane?**
Android 8.0+ (`minSdk 26`), `compileSdk 35` / `targetSdk 35`. Dynamiczne kolory tapety Material You wymagają Androida 12+, ikony tematyczne Material You — Androida 13+; głównym urządzeniem docelowym jest Samsung Galaxy S25 / Android 15+.

**Czy Typeway zbiera jakiekolwiek dane?**
Nie. Brak telemetrii, analityki, raportowania awarii, identyfikatora reklamowego i konta w chmurze. Wszystkie dane aplikacji zostają w lokalnym DataStore/JSON; sieć jest używana tylko do pogody (po jej włączeniu) oraz ręcznego sprawdzania/pobierania aktualizacji.

**Jak działają aktualizacje?**
GitHub Actions uruchamia testy jednostkowe i automatycznie buduje oba warianty dystrybucji. Gdy skonfigurowane są sekrety podpisywania, podpisany `typeway-v<version>-github-release.apk` trafia do wydania GitHub, a podpisany `typeway-v<version>-galaxy-release.apk` jest artefaktem Actions `typeway-v<version>-galaxy-store-apk` dla Samsung Seller Portal; w przeciwnym razie publikowany jest zapasowy plik debug dla GitHuba. Aktualizator w **Ustawieniach → Kopia zapasowa i aktualizacje** (tylko wydanie GitHub) pobiera podpisany plik `-github-release.apk` i przekazuje go instalatorowi Androida. Wydanie Galaxy Store nie ma aktualizatora APK w aplikacji i aktualizuje się przez Galaxy Store. Obsługiwane jest też [Obtainium](https://github.com/ImranR98/Obtainium).

**Dlaczego Typeway prosi o uprawnienia?**
Tylko funkcje, które naprawdę ich potrzebują, proszą o nie w momencie włączenia. Kalendarz, Kontakty, przybliżona lokalizacja, Pliki oraz usługi Powiadomień i Ułatwień dostępu są opcjonalne; dokładny cel każdego uprawnienia opisuje tabela powyżej.

**Czy działa z profilem służbowym i Samsung Dual Messenger?**
Tak. Aplikacje ze wszystkich dostępnych profili użytkownika są widoczne z oznaczeniami służbowymi/sklonowanymi, uruchamianie i skróty trafiają w dokładny profil, a klucze ulubionych, aliasów i ukrytych apek zachowują zgodność wsteczną ze starszymi danymi i kopiami zapasowymi.

**Jaka jest aktualna wersja?**
Wersja źródeł **`1.2.1`** (`versionCode = 16`). Odznaka najnowszego wydania na górze zawsze pokazuje najświeższe wydanie opublikowane na GitHubie.

---

<a id="support"></a>

## ☕ Wesprzyj projekt

Typeway jest w 100% darmowy, bez reklam i paywalli. Jeśli ułatwia Ci codzienność, możesz postawić mi kawę — z góry wielkie dzięki!

<p align="center">
  <a href="https://suppi.pl/filmowca">
    <img src="https://img.shields.io/badge/Suppi.pl%20%28PL%29-Wspieraj%20projekt-EBD071?style=for-the-badge&labelColor=3D2E00" alt="Suppi.pl (PL) — wesprzyj Typeway">
  </a>
  <a href="https://ko-fi.com/filmowca">
    <img src="https://img.shields.io/badge/Ko--fi%20%28Global%29-Buy%20me%20a%20coffee-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" alt="Ko-fi (Global) — postaw mi kawę">
  </a>
</p>

---

<a id="license"></a>

## 📄 Licencja i przejrzystość

**Typeway Launcher — darmowy do użytku osobistego — wszelkie prawa zastrzeżone (kod źródłowy dostępny publicznie).**
Copyright (c) 2026 Filmowca. Wszelkie prawa zastrzeżone.

- ✅ **Darmowy do użytku osobistego** — możesz pobierać, instalować i używać skompilowanej aplikacji do celów osobistych, niekomercyjnych, ze wszystkimi funkcjami odblokowanymi.
- 👀 **Kod dla przejrzystości** — kod źródłowy jest publikowany publicznie wyłącznie dla przejrzystości prywatności i bezpieczeństwa oraz wglądu.
- 🚫 **Wymagana uprzednia pisemna zgoda** — kopiowanie, powielanie, modyfikowanie, rozpowszechnianie, republikowanie, mirrorowanie, tworzenie utworów pochodnych/forów/klonów oraz użycie komercyjne kodu lub plików binarnych jest zabronione bez uprzedniej pisemnej zgody Filmowca.
- ⚖️ **Wszelkie prawa zastrzeżone** — to własnościowa licencja source-available. Żadne prawa nie są przyznawane poza wyraźnie opisanymi w [`LICENSE`](LICENSE).

Pełny, wiążący tekst licencji znajduje się w [`LICENSE`](LICENSE) (wersja angielska). Biblioteki zewnętrzne (AndroidX, Jetpack Compose, Material 3, Kotlin, kotlinx.serialization) pozostają na swoich licencjach.

---

## 🙏 Podziękowania

- **[Kotlin](https://kotlinlang.org/)** — nowoczesny, zwięzły język JVM/Android.
- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** i **[Material 3](https://m3.material.io/)** — deklaratywny interfejs i system projektowy Material You.
- **[Open-Meteo](https://open-meteo.com/)** — darmowe, przyjazne prywatności API pogody i geokodowania (bez klucza API).
- **[MET Norway](https://www.met.no/)** — kompaktowe API pogodowe Locationforecast 2.0.
- **[mi. Weather](https://github.com/mi-app-hub/mi-weather)** — inspiracja i cel integracji pogody/At a Glance; wielkie podziękowania dla projektu mi. Weather.
- **[AndroidX](https://developer.android.com/jetpack/androidx)**, **Preferences DataStore** i **[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)** — lokalne przechowywanie danych, cykl życia i zapis JSON.

---

## 🛠️ Budowanie i technologia

- **Język / UI:** Kotlin, Jetpack Compose, Material 3 (jeden interfejs aktywności + osobna aktywność Ustawień).
- **Stan i dane:** Coroutines + `StateFlow`, Preferences DataStore, JSON `kotlinx.serialization`; bez Room/KSP, bez frameworku DI i biblioteki nawigacji.
- **SDK:** `compileSdk 35`, `minSdk 26` (Android 8.0+), `targetSdk 35`; Java/Kotlin target 17.
- **Wydanie release:** minimalizacja R8 i shrinking zasobów (`isMinifyEnabled = true`, `isShrinkResources = true`); podpisywanie przez `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` lub właściwości Gradle.
- **Testy:** testy jednostkowe JVM w `app/src/test/java/...` obejmujące wyszukiwanie/rozmyte dopasowanie, kalkulator, kontakty/pliki, motywy i palety, kolejność wyników, szybkie akcje, kopie zapasowe i zgodność wsteczną.

```bash
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
```

Wymaga JDK 17 oraz Android SDK Platform 35 + Build-Tools; CI używa Gradle 8.11.1 przez `gradle/actions/setup-gradle@v4` i dołączonego wrappera (`./gradlew`).

<div align="center">

**Stworzone z ❤️ dla spokojniejszego, szybszego i bardziej prywatnego telefonu.**

</div>
