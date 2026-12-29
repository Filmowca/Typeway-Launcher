/* Typeway Launcher — zero-dependency static showcase & live phone simulator.
   No trackers, no external scripts, no cookies. Only the optional GitHub Releases API
   request is made, with a graceful fallback to the Releases page. */
(function () {
  'use strict';

  // ---------------------------------------------------------------------------------------
  // Configuration (read from <body data-*> so the repo slug is never duplicated)
  // ---------------------------------------------------------------------------------------
  const body = document.body;
  const REPO = body.dataset.repo || 'Filmowca/Typeway-Launcher';
  const FALLBACK_VERSION = body.dataset.fallbackVersion || '1.2.1';
  const RELEASES_URL = 'https://github.com/' + REPO + '/releases';
  const LATEST_RELEASE_URL = RELEASES_URL + '/latest';
  const PALETTES = ['sage', 'lavender', 'peach', 'sky', 'sand', 'blush', 'monochrome'];
  const THEMES = ['light', 'dark', 'amoled'];

  // ---------------------------------------------------------------------------------------
  // Translations (EN / PL). Auto-selects Polish for navigator.language starting with "pl".
  // ---------------------------------------------------------------------------------------
  const I18N = {
    en: {
      'meta.title': 'Typeway Launcher — Fast, private, keyboard-first Android launcher',
      'meta.description': 'Typeway Launcher is a fast, private, keyboard-first Android launcher. 100% free for personal use, no ads, no trackers, local-only data. Source-Available — Free for Personal Use (All Rights Reserved).',
      'a11y.skip': 'Skip to live demo',
      'brand.subtitle': 'Launcher',
      'nav.aria': 'Main navigation',
      'nav.demo': 'Live demo',
      'nav.video': 'Video',
      'nav.features': 'Features',
      'nav.showcase': 'Screenshots',
      'nav.install': 'Install',
      'nav.privacy': 'Privacy',
      'nav.support': 'Support',
      'controls.language': 'Language',
      'controls.theme': 'Theme',
      'controls.palette': 'Color palette',
      'theme.light': 'Light theme',
      'theme.dark': 'Dark theme',
      'theme.amoled': 'AMOLED black theme',
      'theme.lightShort': 'Light',
      'theme.darkShort': 'Dark',
      'theme.amoledShort': 'AMOLED',
      'palette.sage': 'Sage palette',
      'palette.lavender': 'Lavender palette',
      'palette.peach': 'Peach palette',
      'palette.sky': 'Sky palette',
      'palette.sand': 'Sand palette',
      'palette.blush': 'Blush palette',
      'palette.monochrome': 'Monochrome palette',

      'hero.eyebrow': 'Source-Available — Free for Personal Use (All Rights Reserved)',
      'hero.tagline': 'Fast, private, keyboard-first Android launcher',
      'hero.lead': 'Everything one thumb away: bottom-up spotlight search with bangs, shortcuts, quick notes and currency conversion, a unified media & widget panel, mindful pause & usage alerts, custom icon shapes, frosted glass, gestures and Material You palettes. No ads, no trackers, no paywalls — your data stays on your device.',
      'hero.download': 'Download Latest APK',
      'hero.obtainium': 'Add to Obtainium',
      'hero.github': 'View on GitHub',
      'hero.releaseFallback': 'Checking latest GitHub Release…',
      'hero.badgeFree': '100% Free',
      'hero.badgeAds': 'Zero Ads',
      'hero.badgeLocal': 'Local-Only',
      'hero.badgeSigned': 'Signed Releases',
      'hero.versionLine': 'Source version 1.2.1 (versionCode 16) · Android 8.0+',
      'hero.allReleases': 'All releases',
      'release.assetMeta': '{tag} · {file} · {size}',
      'release.assetMetaNoSize': '{tag} · {file}',
      'release.pageMeta': '{tag} · view release on GitHub',
      'release.errorMeta': 'Latest release: v{version} · open GitHub Releases',

      'sim.date': 'Fri, 22 Dec',
      'sim.dateShort': 'Fri, 22 Dec',
      'sim.today': 'Today',
      'sim.prevTrack': 'Previous track',
      'sim.nextTrack': 'Next track',
      'sim.playPause': 'Play or pause',
      'sim.playToast': 'Playing',
      'sim.pauseToast': 'Paused',
      'sim.prevToast': 'Previous track (demo)',
      'sim.nextToast': 'Next track (demo)',
      'sim.widgetWeather': 'Weather widget',
      'sim.widgetCalendar': 'Calendar agenda widget',
      'sim.widgetMusic': 'Music player widget',
      'sim.widgetDots': 'Widget stack pages',
      'sim.weatherSub': 'Partly cloudy · H 7° L 1°',
      'sim.event1': 'Design review',
      'sim.event2': 'Coffee with Ola',
      'sim.event3': 'Evening gym',
      'sim.favorites': 'Favorite apps',
      'sim.homeAria': 'Typeway Home preview',
      'sim.searchResultsAria': 'Typeway search results preview',
      'sim.webSearch': 'Search web',
      'sim.webMaps': 'Maps',
      'sim.webStore': 'Play Store',
      'sim.searchPlaceholder': 'Search apps',
      'sim.searchAria': 'Search apps',
      'sim.clear': 'Clear search',
      'sim.openApps': 'Open all apps drawer',
      'sim.openSettings': 'Open settings demo',
      'sim.keyboardAria': 'On-screen keyboard demo',
      'sim.keyboardHint': 'Type to search · press ↵ to launch',
      'sim.kbBackspace': 'Backspace',
      'sim.kbEnter': 'Enter — launch top result',
      'sim.kbSpace': 'Space',
      'sim.kbShift': 'Shift (decorative)',
      'sim.kbSymbols': 'Symbols (decorative)',
      'sim.drawerAria': 'All apps drawer preview',
      'sim.allApps': 'All apps',
      'sim.closeDrawer': 'Close app drawer',
      'sim.recent': 'Recently installed',
      'sim.railAria': 'A–Z quick-scrub alphabet rail',
      'sim.homeGesture': 'Home gesture — reset search, close overlays and show keyboard',
      'sim.homeToast': 'Home — search cleared, keyboard ready',
      'sim.settingsToast': 'Settings demo: use the palette and theme switcher above!',
      'sim.tryLabel': 'Try a query:',
      'sim.hint': 'Type with your keyboard or tap the phone keys, press ↵ to launch the top match, swipe the widget stack or favorites, and tap the Home bar to reset everything.',
      'sim.appToast': 'Opening {name}…',
      'sim.actionToast': 'Opening {name}…',
      'sim.webFallbackTitle': 'Search the web for “{query}”',
      'sim.webFallbackSub': 'Web search fallback',
      'sim.webToast': 'Opening web search for “{query}”…',
      'sim.webPillToast': 'Opening {name}…',
      'sim.hiddenSub': 'Hidden app',
      'sim.appSub': 'App',
      'sim.hiddenRevealToast': 'Hidden apps revealed',
      'sim.noResults': 'No matches — try “latarka”, “250*1.23”, “mapa” or “#tajne”.',
      'sim.calculatorTitle': 'Calculator',
      'sim.calculatorSub': 'Offline calculator',
      'sim.calcCopied': 'Result copied: {value}',
      'sim.launchCalculator': 'Calculator result: {value}',
      'sim.quickActionSub': 'Quick action',
      'sim.appDrawerToast': 'All apps — drag the A–Z rail',

      'actions.flashlight.title': 'Flashlight',
      'actions.flashlight.on': 'ON',
      'actions.flashlight.off': 'OFF',
      'actions.flashlight.subOn': 'Flashlight is ON — tap to turn it off',
      'actions.flashlight.subOff': 'Flashlight is OFF — tap to turn it on',
      'actions.wifi.title': 'Wi-Fi',
      'actions.wifi.sub': 'Open Wi-Fi & internet',
      'actions.bluetooth.title': 'Bluetooth',
      'actions.bluetooth.sub': 'Open Bluetooth settings',
      'actions.battery.title': 'Battery',
      'actions.battery.sub': 'Open battery usage & saver',
      'actions.sound.title': 'Sound & volume',
      'actions.sound.sub': 'Open sound & volume controls',
      'actions.display.title': 'Display & brightness',
      'actions.display.sub': 'Open display settings',
      'actions.apps.title': 'Apps',
      'actions.apps.sub': 'Open app settings',
      'actions.system.title': 'System settings',
      'actions.system.sub': 'Open phone system settings',
      'toast.flashOn': 'Flashlight ON',
      'toast.flashOff': 'Flashlight OFF',

      'app.maps': 'Maps',
      'app.settings': 'Settings',
      'app.calculator': 'Calculator',
      'app.calendar': 'Calendar',
      'app.camera': 'Camera',
      'app.clock': 'Clock',
      'app.contacts': 'Contacts',
      'app.files': 'Files',
      'app.gallery': 'Gallery',
      'app.messages': 'Messages',
      'app.music': 'Music',
      'app.notes': 'Notes',
      'app.phone': 'Phone',
      'app.weather': 'Weather',
      'app.browser': 'Browser',
      'app.recorder': 'Recorder',
      'app.bank': 'Bank',
      'app.journal': 'Journal',
      'app.vault': 'Vault',

      'video.kicker': 'Official promo video',
      'video.title': 'See Typeway in action',
      'video.lead': "Watch a quick tour of Typeway's keyboard-first flow — from instant bottom-up search, bangs and quick tools to a calm, distraction-free Home screen.",
      'video.playerAria': 'Typeway Launcher promotional video',
      'video.fallbackLink': 'Download promo video (MP4)',
      'video.caption': '9:16 vertical · 1080×1920 · local MP4 (zero YouTube trackers)',
      'video.point1': 'Instant search — apps, bangs (!yt, !m), calendar, contacts, notes & currency',
      'video.point2': 'Mindful focus — breathing pause, 5/15/30/60 min usage alerts & notification badges',
      'video.point3': 'Your style — Material You, 6 pastels, icon shapes, text-only dock & frosted glass',
      'video.point4': 'One-handed ergonomics — swipe gestures, rotation lock & 100% local-only privacy',
      'video.openDirect': 'Open video (MP4)',

      'features.kicker': 'Built for thumbs, tuned for privacy',
      'features.title': "Everything you need on Home — nothing you don't",
      'features.lead': 'A keyboard-first launcher that stays fast, quiet and completely local. Every feature is unlocked free for personal use.',
      'features.search.title': 'Bottom-up spotlight search & bangs',
      'features.search.desc': 'The #1 match sits right above the keyboard with Polish diacritics, acronyms, typo tolerance, aliases, frecency, search bangs (!g, !yt, !m, !w, !gh), in-app shortcuts, browser shortcuts and calendar search.',
      'features.calc.title': 'Calculator, currency, notes & timers',
      'features.calc.desc': 'Evaluate math and unit conversions offline, convert currencies (cached ECB rates), save quick notes (+note), set timers & alarms (timer 5m, alarm 7:30) or toggle the flashlight with zero camera permission.',
      'features.home.title': 'Calm Home, media panel & landscape',
      'features.home.desc': 'Height-aware Home keeps the search bar and horizontal favorites (1–2 rows) intact while a swipeable Now Playing & widget panel animates per-widget heights. Supports Home rotation lock and adaptive landscape.',
      'features.aToZ.title': 'Instant A–Z rail & app categories',
      'features.aToZ.desc': 'Touch any letter for zero-delay jumps with floating bubble, right/left rail, optional automatic category tabs (Games, Social, Tools…), Recently installed / Most used below Z, and direct app uninstall.',
      'features.wellbeing.title': 'Badges, mindful pause & usage alerts',
      'features.wellbeing.desc': 'See live notification count dots on icons, enable an optional 3–5 s breathing pause before distracting apps, and turn on per-app usage notifications firing after 5, 15, 30 and 60 minutes.',
      'features.themes.title': 'Material You, icon shapes & frosted glass',
      'features.themes.desc': 'Dynamic wallpaper colors, 6 pastel palettes, Monochrome & AMOLED true black, external icon packs, adaptive icon shapes (circle, squircle, teardrop…), text-only favorites, per-app rename/custom icons and Android 12+ blur.',
      'features.gestures.title': 'One-handed gestures & swipe actions',
      'features.gestures.desc': 'Swipe down for notifications, swipe up for A–Z, double-tap to lock, configure Home swipe left/right actions and swipe up on any Favorite icon to launch a secondary app or action.',
      'features.profiles.title': 'Work profiles, web shortcuts & Android 15+',
      'features.profiles.desc': 'Full Work Profile & Samsung Dual Messenger support, one-tap native & browser URL shortcut pinning, versioned local JSON Backup & Restore via SAF, and Android 15+ archived/suspended app badges.',
      'features.privacy.title': 'Private, local-first by design',
      'features.privacy.desc': 'No ads, trackers, analytics, telemetry or cloud account. Settings, notes, usage and backups stay in local DataStore/JSON; contacts, calendar and file indexes live in memory only. Sensitive permissions are strictly opt-in.',

      'showcase.kicker': 'A quick look',
      'showcase.title': "Designed to feel calm, built to stay out of the way",
      'showcase.lead': 'Real Typeway screenshots captured on device. Regenerate all framed EN/PL visuals and the showcase strip with python3 scripts/frame_screenshots.py.',
      'shots.home.title': 'Home',
      'shots.home.desc': 'At a Glance, horizontal favorites, search bar & SwiftKey keyboard',
      'shots.search.title': 'Spotlight search',
      'shots.search.desc': 'Bottom-up results with web pills & #1 match above the keyboard',
      'shots.apps.title': 'All apps',
      'shots.apps.desc': 'Most used strip, crisp icons & instant A–Z rail',
      'shots.nowplaying.title': 'Now Playing',
      'shots.nowplaying.desc': 'Material You media card integrated above your favorites',
      'showcase.replaceNote': 'Real Typeway device captures ship in docs/screenshots/ — regenerate all framed EN/PL visuals and the strip with scripts/frame_screenshots.py; see',

      'install.kicker': 'Easy setup',
      'install.title': 'Install Typeway in three steps',
      'install.lead': 'Android 8.0+ (API 26) · targetSdk 35 · signed release APKs published automatically by GitHub Actions.',
      'install.step1.title': 'Download the signed APK',
      'install.step1.desc': 'Grab the latest signed typeway-v<version>-github-release.apk from GitHub Releases right here or via the button above. Signed release builds install cleanly over previous versions.',
      'install.step2.title': 'Allow install & set Typeway Home',
      'install.step2.desc': 'Open the APK, allow “Install unknown apps” for your file manager or browser, install, then pick Typeway as your default Home app. You can switch back anytime in Android settings.',
      'install.step3.title': 'Stay updated',
      'install.step3.desc': 'Use Settings → Backup & Updates → Check for updates → Download & install for the built-in updater, or paste https://github.com/Filmowca/Typeway-Launcher into Obtainium to follow releases automatically.',
      'install.blocker': 'Using Samsung Auto Blocker? It may block sideloaded APKs. Temporarily turn off Auto Blocker (or allow the installer), install the signed Typeway release, then re-enable it. The built-in updater only downloads signed release assets and never installs anything without your confirmation.',

      'privacy.kicker': 'Privacy first',
      'privacy.title': 'Your phone, your data — nothing leaves the device',
      'privacy.lead': 'Typeway has no ads, trackers, analytics, telemetry, cloud sync, remote config, advertising IDs or paywalls. Network access is used only for weather you enable and manual GitHub update checks/downloads.',
      'privacy.local.title': 'Local by default',
      'privacy.local.desc': "Settings, favorites, usage/frecency, aliases, widget slots and weather cache live in local DataStore/JSON. Contacts and file indexes are memory-only, cloud backup is disabled, and backups use Android's Storage Access Framework.",
      'privacy.optin.title': 'Opt-in sensitive permissions',
      'privacy.optin.desc': 'Calendar, Contacts, coarse Location, Files, Notification Access and the optional Accessibility service are requested only after you enable the matching feature in Settings — never at startup. Typeway declares no camera permission for its flashlight.',
      'privacy.license.title': 'Source-Available & transparent',
      'privacy.license.desc': 'The source is published publicly for privacy and security inspection. It is Source-Available — Free for Personal Use (All Rights Reserved); copying, modifying, redistributing or commercial use requires prior written permission from Filmowca.',
      'privacy.license.link': 'Read the LICENSE',
      'privacy.readmeNote': 'Full permission-by-permission details are in the README:',
      'privacy.readmeLink': 'Privacy & permissions table',
      'privacy.policyNote': 'Read the full bilingual Privacy Policy:',
      'privacy.policyLink': 'Privacy Policy',
      'privacy.policyMarkdown': 'Markdown version',

      'support.kicker': '100% free · voluntary support',
      'support.title': 'Enjoying Typeway?',
      'support.body': 'Typeway is 100% free — no ads, no subscriptions, no paywalls. If it makes your day easier, you can voluntarily buy me a coffee to support development. Thank you!',
      'support.note': 'Support unlocks nothing — every feature is already free for personal use.',

      'footer.desc': 'Fast, private, keyboard-first Android launcher. Free for personal use, with no ads, trackers or paywalls.',
      'footer.linksTitle': 'Project',
      'footer.releases': 'Releases',
      'footer.privacy': 'Privacy Policy',
      'footer.licenseTitle': 'License',
      'footer.licenseText': 'Free for Personal Use — All Rights Reserved © 2026 Filmowca. Source code is published for transparency and security inspection only; copying, modification, redistribution and commercial use require prior written permission.',
      'footer.built': 'Built with Kotlin & Material 3 · Android 8.0+ · v1.2.1',
      'footer.noTrackers': 'No cookies · No analytics · No trackers'
    },
    pl: {
      'meta.title': 'Typeway Launcher — szybki, prywatny launcher z klawiaturą pod kciukiem',
      'meta.description': 'Typeway Launcher to szybki, prywatny launcher na Androida z klawiaturą na pierwszym miejscu. W 100% darmowy do użytku osobistego, bez reklam i trackerów, dane tylko na urządzeniu. Source-Available — Free for Personal Use (All Rights Reserved).',
      'a11y.skip': 'Przejdź do interaktywnego demo',
      'brand.subtitle': 'Launcher',
      'nav.aria': 'Nawigacja główna',
      'nav.demo': 'Demo',
      'nav.video': 'Wideo',
      'nav.features': 'Funkcje',
      'nav.showcase': 'Zrzuty ekranu',
      'nav.install': 'Instalacja',
      'nav.privacy': 'Prywatność',
      'nav.support': 'Wsparcie',
      'controls.language': 'Język',
      'controls.theme': 'Motyw',
      'controls.palette': 'Paleta kolorów',
      'theme.light': 'Jasny motyw',
      'theme.dark': 'Ciemny motyw',
      'theme.amoled': 'Motyw AMOLED — prawdziwa czerń',
      'theme.lightShort': 'Jasny',
      'theme.darkShort': 'Ciemny',
      'theme.amoledShort': 'AMOLED',
      'palette.sage': 'Paleta Szałwia',
      'palette.lavender': 'Paleta Lawenda',
      'palette.peach': 'Paleta Brzoskwinia',
      'palette.sky': 'Paleta Błękit',
      'palette.sand': 'Paleta Piasek',
      'palette.blush': 'Paleta Róż',
      'palette.monochrome': 'Paleta Monochromatyczna',

      'hero.eyebrow': 'Source-Available — Free for Personal Use (All Rights Reserved)',
      'hero.tagline': 'Szybki, prywatny launcher z klawiaturą zawsze pod kciukiem',
      'hero.lead': 'Wszystko na wyciągnięcie kciuka: wyszukiwanie od dołu ze skrótami (!yt, !m), notatkami i walutami, zunifikowany panel multimediów i widżetów, pauza uważności i alerty czasu, kształty ikon, matowe szkło, gesty i palety Material You. Bez reklam, trackerów i paywalli — Twoje dane zostają na urządzeniu.',
      'hero.download': 'Pobierz najnowszy APK',
      'hero.obtainium': 'Dodaj w Obtainium',
      'hero.github': 'Zobacz na GitHub',
      'hero.releaseFallback': 'Sprawdzanie najnowszego wydania na GitHub…',
      'hero.badgeFree': '100% darmowy',
      'hero.badgeAds': 'Zero reklam',
      'hero.badgeLocal': 'Tylko lokalnie',
      'hero.badgeSigned': 'Podpisane wydania',
      'hero.versionLine': 'Wersja źródeł 1.2.1 (versionCode 16) · Android 8.0+',
      'hero.allReleases': 'Wszystkie wydania',
      'release.assetMeta': '{tag} · {file} · {size}',
      'release.assetMetaNoSize': '{tag} · {file}',
      'release.pageMeta': '{tag} · zobacz wydanie na GitHub',
      'release.errorMeta': 'Najnowsze wydanie: v{version} · otwórz GitHub Releases',

      'sim.date': 'Pt, 22 gru',
      'sim.dateShort': 'Pt, 22 gru',
      'sim.today': 'Dziś',
      'sim.prevTrack': 'Poprzedni utwór',
      'sim.nextTrack': 'Następny utwór',
      'sim.playPause': 'Odtwórz lub wstrzymaj',
      'sim.playToast': 'Odtwarzanie',
      'sim.pauseToast': 'Wstrzymano',
      'sim.prevToast': 'Poprzedni utwór (demo)',
      'sim.nextToast': 'Następny utwór (demo)',
      'sim.widgetWeather': 'Widżet pogody',
      'sim.widgetCalendar': 'Widżet agendy kalendarza',
      'sim.widgetMusic': 'Widżet odtwarzacza muzyki',
      'sim.widgetDots': 'Strony stosu widżetów',
      'sim.weatherSub': 'Częściowe zachmurzenie · 7° / 1°',
      'sim.event1': 'Przegląd projektu',
      'sim.event2': 'Kawa z Olą',
      'sim.event3': 'Wieczorem siłownia',
      'sim.favorites': 'Ulubione aplikacje',
      'sim.homeAria': 'Podgląd pulpitu Typeway',
      'sim.searchResultsAria': 'Podgląd wyników wyszukiwania Typeway',
      'sim.webSearch': 'Szukaj w sieci',
      'sim.webMaps': 'Mapy',
      'sim.webStore': 'Sklep Play',
      'sim.searchPlaceholder': 'Szukaj aplikacji',
      'sim.searchAria': 'Szukaj aplikacji',
      'sim.clear': 'Wyczyść wyszukiwanie',
      'sim.openApps': 'Otwórz listę wszystkich aplikacji',
      'sim.openSettings': 'Otwórz demo ustawień',
      'sim.keyboardAria': 'Demo klawiatury ekranowej',
      'sim.keyboardHint': 'Pisz, aby szukać · ↵ uruchamia pierwszy wynik',
      'sim.kbBackspace': 'Usuń znak',
      'sim.kbEnter': 'Enter — uruchom pierwszy wynik',
      'sim.kbSpace': 'Spacja',
      'sim.kbShift': 'Shift (dekoracyjny)',
      'sim.kbSymbols': 'Symbole (dekoracyjne)',
      'sim.drawerAria': 'Podgląd listy wszystkich aplikacji',
      'sim.allApps': 'Wszystkie aplikacje',
      'sim.closeDrawer': 'Zamknij listę aplikacji',
      'sim.recent': 'Ostatnio zainstalowane',
      'sim.railAria': 'Pasek szybkiego przewijania A–Z',
      'sim.homeGesture': 'Gest Home — wyczyść wyszukiwanie, zamknij nakładki i wysuń klawiaturę',
      'sim.homeToast': 'Pulpit — wyczyszczono wyszukiwanie, klawiatura gotowa',
      'sim.settingsToast': 'Demo ustawień: użyj przełącznika palet i motywu powyżej!',
      'sim.tryLabel': 'Wypróbuj zapytanie:',
      'sim.hint': 'Pisz z klawiatury lub dotykaj klawiszy w telefonie, naciśnij ↵, aby uruchomić pierwszy wynik, przesuwaj stos widżetów i ulubione, a pasek Home zeruje wszystko.',
      'sim.appToast': 'Otwieranie: {name}…',
      'sim.actionToast': 'Otwieranie: {name}…',
      'sim.webFallbackTitle': 'Szukaj w sieci: „{query}”',
      'sim.webFallbackSub': 'Wyszukiwanie w sieci (zapasowe)',
      'sim.webToast': 'Otwieranie wyszukiwania w sieci: „{query}”…',
      'sim.webPillToast': 'Otwieranie: {name}…',
      'sim.hiddenSub': 'Ukryta aplikacja',
      'sim.appSub': 'Aplikacja',
      'sim.hiddenRevealToast': 'Ukryte aplikacje odsłonięte',
      'sim.noResults': 'Brak trafień — spróbuj „latarka”, „250*1.23”, „mapa” lub „#tajne”.',
      'sim.calculatorTitle': 'Kalkulator',
      'sim.calculatorSub': 'Kalkulator offline',
      'sim.calcCopied': 'Skopiowano wynik: {value}',
      'sim.launchCalculator': 'Wynik kalkulatora: {value}',
      'sim.quickActionSub': 'Szybka akcja',
      'sim.appDrawerToast': 'Wszystkie aplikacje — przeciągnij pasek A–Z',

      'actions.flashlight.title': 'Latarka',
      'actions.flashlight.on': 'WŁ.',
      'actions.flashlight.off': 'WYŁ.',
      'actions.flashlight.subOn': 'Latarka włączona — dotknij, aby wyłączyć',
      'actions.flashlight.subOff': 'Latarka wyłączona — dotknij, aby włączyć',
      'actions.wifi.title': 'Wi-Fi',
      'actions.wifi.sub': 'Otwórz Wi-Fi i internet',
      'actions.bluetooth.title': 'Bluetooth',
      'actions.bluetooth.sub': 'Otwórz ustawienia Bluetooth',
      'actions.battery.title': 'Bateria',
      'actions.battery.sub': 'Otwórz zużycie baterii i oszczędzanie',
      'actions.sound.title': 'Dźwięk i głośność',
      'actions.sound.sub': 'Otwórz sterowanie dźwiękiem i głośnością',
      'actions.display.title': 'Wyświetlacz i jasność',
      'actions.display.sub': 'Otwórz ustawienia wyświetlacza',
      'actions.apps.title': 'Aplikacje',
      'actions.apps.sub': 'Otwórz ustawienia aplikacji',
      'actions.system.title': 'Ustawienia telefonu',
      'actions.system.sub': 'Otwórz ustawienia systemowe telefonu',
      'toast.flashOn': 'Latarka włączona',
      'toast.flashOff': 'Latarka wyłączona',

      'app.maps': 'Mapy',
      'app.settings': 'Ustawienia',
      'app.calculator': 'Kalkulator',
      'app.calendar': 'Kalendarz',
      'app.camera': 'Aparat',
      'app.clock': 'Zegar',
      'app.contacts': 'Kontakty',
      'app.files': 'Pliki',
      'app.gallery': 'Galeria',
      'app.messages': 'Wiadomości',
      'app.music': 'Muzyka',
      'app.notes': 'Notatki',
      'app.phone': 'Telefon',
      'app.weather': 'Pogoda',
      'app.browser': 'Przeglądarka',
      'app.recorder': 'Dyktafon',
      'app.bank': 'Bank',
      'app.journal': 'Dziennik',
      'app.vault': 'Sejf',

      'video.kicker': 'Oficjalny materiał promocyjny',
      'video.title': 'Zobacz Typeway w akcji',
      'video.lead': 'Obejrzyj krótki przegląd Typeway w praktyce — od błyskawicznego wyszukiwania od dołu, skrótów i szybkich narzędzi po spokojny, minimalistyczny ekran główny.',
      'video.playerAria': 'Materiał wideo promujący Typeway Launcher',
      'video.fallbackLink': 'Pobierz wideo promocyjne (MP4)',
      'video.caption': 'Pionowe 9:16 · 1080×1920 · nagranie EN · lokalny plik MP4 (zero trackerów YouTube)',
      'video.point1': 'Błyskawiczne wyszukiwanie — apki, skróty (!yt, !m), kalendarz, kontakty, notatki i waluty',
      'video.point2': 'Świadomy fokus — pauza oddechowa, alerty czasu 5/15/30/60 min i kropki powiadomień',
      'video.point3': 'Twój styl — Material You, 6 pasteli, kształty ikon, tryb tekstowy i matowe szkło',
      'video.point4': 'Ergonomia jednej ręki — gesty przesunięcia, blokada obrotu i 100% prywatności lokalnie',
      'video.openDirect': 'Otwórz wideo (MP4)',

      'features.kicker': 'Zaprojektowany pod kciuk, utwardzony pod prywatność',
      'features.title': 'Wszystko, czego potrzebujesz na pulpicie — i nic zbędnego',
      'features.lead': 'Launcher stawiający klawiaturę na pierwszym miejscu: szybki, cichy i w pełni lokalny. Każda funkcja odblokowana za darmo do użytku osobistego.',
      'features.search.title': 'Wyszukiwanie od dołu i skróty (!bangs)',
      'features.search.desc': 'Najlepszy wynik #1 tuż nad klawiaturą — polskie znaki, akronimy, literówki, aliasy, frekwencja, skróty (!g, !yt, !m, !w, !gh), skróty wewnątrz aplikacji, skróty przeglądarki i wydarzenia kalendarza.',
      'features.calc.title': 'Kalkulator, waluty, notatki i minutniki',
      'features.calc.desc': 'Licz działania i przeliczaj jednostki offline, przeliczaj waluty (buforowane kursy EBC), zapisuj szybkie notatki (+notatka), ustawiaj minutniki i alarmy (timer 5m, budzik 7:30) lub włącz latarkę bez uprawnienia kamery.',
      'features.home.title': 'Spokojny pulpit, panel multimediów i poziom',
      'features.home.desc': 'Układ uwzględniający wysokość zachowuje pasek wyszukiwania i poziome ulubione (1–2 rzędy), a panel Teraz odtwarzane i widżetów płynnie animuje indywidualne wysokości. Obsługuje blokadę obrotu i układ poziomy.',
      'features.aToZ.title': 'Natychmiastowy pasek A–Z i kategorie',
      'features.aToZ.desc': 'Dotknij litery bez opóźnienia z pływającą bańką, wyborem strony paska, opcjonalnymi zakładkami kategorii (Gry, Społeczność, Narzędzia…), sekcją Ostatnio zainstalowane / Najczęściej używane pod Z i bezpośrednim odinstalowaniem.',
      'features.wellbeing.title': 'Kropki powiadomień, pauza i alerty czasu',
      'features.wellbeing.desc': 'Podgląd liczby powiadomień na ikonach, opcjonalna 3–5 s pauza oddechowa przed rozpraszającymi aplikacjami oraz przypomnienia o czasie korzystania po 5, 15, 30 i 60 minutach.',
      'features.themes.title': 'Material You, kształty ikon i matowe szkło',
      'features.themes.desc': 'Dynamiczne kolory tapety, 6 palet pastelowych, Monochrom i AMOLED, paczki ikon, kształty adaptacyjne (koło, squircle, łezka…), tekstowe ulubione, własne nazwy/ikony aplikacji oraz rozmycie tła Android 12+.',
      'features.gestures.title': 'Gesty jednej ręki i akcje przesunięcia',
      'features.gestures.desc': 'Przesuń w dół po powiadomienia, w górę po listę A–Z, stuknij dwukrotnie, aby zablokować ekran, ustaw gesty w lewo/prawo na pulpicie oraz gest w górę na wybranej ikonie Ulubionych.',
      'features.profiles.title': 'Profile służbowe, skróty WWW i Android 15+',
      'features.profiles.desc': 'Pełna obsługa Profilu służbowego i Samsung Dual Messenger, przypinanie skrótów natywnych i stron WWW, lokalna kopia JSON przez SAF oraz oznaczenia aplikacji zarchiwizowanych i wstrzymanych na Androidzie 15+.',
      'features.privacy.title': 'Prywatny i lokalny od podstaw',
      'features.privacy.desc': 'Bez reklam, trackerów, analityki, telemetrii i kont w chmurze. Ustawienia, notatki, użycie i kopie zostają w lokalnym DataStore/JSON; kontakty, kalendarz i indeks plików żyją tylko w pamięci. Wrażliwe uprawnienia są opcjonalne.',

      'showcase.kicker': 'Szybki rzut oka',
      'showcase.title': 'Spokojny wizualnie, zaprojektowany, by nie przeszkadzać',
      'showcase.lead': 'Prawdziwe zrzuty Typeway z urządzenia. Wygeneruj ponownie wszystkie obramowane grafiki EN/PL oraz pasek prezentacyjny przez python3 scripts/frame_screenshots.py.',
      'shots.home.title': 'Pulpit',
      'shots.home.desc': 'At a Glance, poziome ulubione, pasek wyszukiwania i klawiatura SwiftKey',
      'shots.search.title': 'Wyszukiwanie',
      'shots.search.desc': 'Wyniki od dołu ze skrótami web i najlepszym wynikiem nad klawiaturą',
      'shots.apps.title': 'Wszystkie apki',
      'shots.apps.desc': 'Pasek Najczęściej używane, ikony i natychmiastowy pasek A–Z',
      'shots.nowplaying.title': 'Teraz odtwarzane',
      'shots.nowplaying.desc': 'Karta multimedialna Material You nad ulubionymi',
      'showcase.replaceNote': 'Prawdziwe zrzuty Typeway z urządzenia są w docs/screenshots/ — wygeneruj ponownie grafiki EN/PL i pasek przez scripts/frame_screenshots.py; zobacz',

      'install.kicker': 'Prosta instalacja',
      'install.title': 'Zainstaluj Typeway w trzech krokach',
      'install.lead': 'Android 8.0+ (API 26) · targetSdk 35 · podpisane wydania APK publikowane automatycznie przez GitHub Actions.',
      'install.step1.title': 'Pobierz podpisany APK',
      'install.step1.desc': 'Pobierz najnowszy podpisany typeway-v<version>-github-release.apk z GitHub Releases tutaj lub przyciskiem powyżej. Podpisane wydania instalują się czysto na poprzednich wersjach.',
      'install.step2.title': 'Zezwól na instalację i ustaw pulpit',
      'install.step2.desc': 'Otwórz APK, zezwól na „Instalowanie nieznanych aplikacji” dla menedżera plików lub przeglądarki, zainstaluj i wybierz Typeway jako domyślny pulpit. Zawsze możesz wrócić w ustawieniach Androida.',
      'install.step3.title': 'Aktualizuj na bieżąco',
      'install.step3.desc': 'Użyj Ustawienia → Kopia zapasowa i aktualizacje → Sprawdź aktualizacje → Pobierz i zainstaluj albo wklej https://github.com/Filmowca/Typeway-Launcher w Obtainium, aby śledzić wydania automatycznie.',
      'install.blocker': 'Korzystasz z Samsung Auto Blocker? Może on blokować instalację APK z zewnątrz. Tymczasowo wyłącz Auto Blocker (lub zezwól instalatorowi), zainstaluj podpisane wydanie Typeway, a potem włącz go ponownie. Wbudowany aktualizator pobiera wyłącznie podpisane wydania i nic nie instaluje bez Twojego potwierdzenia.',

      'privacy.kicker': 'Prywatność przede wszystkim',
      'privacy.title': 'Twój telefon, Twoje dane — nic nie opuszcza urządzenia',
      'privacy.lead': 'Typeway nie ma reklam, trackerów, analityki, telemetrii, synchronizacji chmurowej, zdalnej konfiguracji, identyfikatorów reklamowych ani paywalli. Sieć służy tylko do włączonej pogody i ręcznego sprawdzania/pobierania aktualizacji z GitHuba.',
      'privacy.local.title': 'Domyślnie lokalnie',
      'privacy.local.desc': 'Ustawienia, ulubione, użycie/frekwencja, aliasy, widżety i cache pogody są w lokalnym DataStore/JSON. Kontakty i indeks plików żyją tylko w pamięci, kopia w chmurze jest wyłączona, a kopie zapasowe korzystają z SAF Androida.',
      'privacy.optin.title': 'Wrażliwe uprawnienia tylko opcjonalnie',
      'privacy.optin.desc': 'Kalendarz, Kontakty, przybliżona lokalizacja, Pliki, Dostęp do powiadomień i opcjonalna usługa Ułatwień dostępu są proszone dopiero po włączeniu funkcji w Ustawieniach — nigdy przy starcie. Typeway nie deklaruje uprawnienia kamery dla latarki.',
      'privacy.license.title': 'Kod jawny i przejrzysty',
      'privacy.license.desc': 'Kod źródłowy jest publiczny dla wglądu w prywatność i bezpieczeństwo. Jest Source-Available — Free for Personal Use (All Rights Reserved); kopiowanie, modyfikowanie, rozpowszechnianie lub użycie komercyjne wymaga uprzedniej pisemnej zgody Filmowca.',
      'privacy.license.link': 'Przeczytaj LICENSE',
      'privacy.readmeNote': 'Pełna tabela uprawnień znajduje się w README:',
      'privacy.readmeLink': 'Prywatność i uprawnienia',
      'privacy.policyNote': 'Przeczytaj pełną dwujęzyczną Politykę prywatności:',
      'privacy.policyLink': 'Polityka prywatności',
      'privacy.policyMarkdown': 'Wersja Markdown',

      'support.kicker': '100% darmowy · wsparcie dobrowolne',
      'support.title': 'Podoba Ci się Typeway?',
      'support.body': 'Typeway jest w 100% darmowy — bez reklam, subskrypcji i paywalli. Jeśli ułatwia Ci codzienność, możesz dobrowolnie postawić mi kawę i wesprzeć jego rozwój. Dziękuję!',
      'support.note': 'Wsparcie niczego nie odblokowuje — wszystkie funkcje są już darmowe do użytku osobistego.',

      'footer.desc': 'Szybki, prywatny launcher na Androida z klawiaturą na pierwszym miejscu. Darmowy do użytku osobistego, bez reklam, trackerów i paywalli.',
      'footer.linksTitle': 'Projekt',
      'footer.releases': 'Wydania',
      'footer.privacy': 'Polityka prywatności',
      'footer.licenseTitle': 'Licencja',
      'footer.licenseText': 'Free for Personal Use — All Rights Reserved © 2026 Filmowca. Kod źródłowy publikujemy wyłącznie dla przejrzystości i weryfikacji bezpieczeństwa; kopiowanie, modyfikowanie, rozpowszechnianie i użycie komercyjne wymagają uprzedniej pisemnej zgody.',
      'footer.built': 'Zbudowane w Kotlinie i Material 3 · Android 8.0+ · v1.2.1',
      'footer.noTrackers': 'Bez ciasteczek · Bez analityki · Bez trackerów'
    }
  };

  // ---------------------------------------------------------------------------------------
  // State
  // ---------------------------------------------------------------------------------------
  const state = {
    lang: 'en',
    theme: 'dark',
    palette: 'lavender',
    query: '',
    torchOn: false,
    drawerOpen: false,
    widgetPage: 0,
    musicPlaying: true,
    secretAnnounced: false,
    release: { status: 'loading' },
    results: [],
    railActive: false,
    railLastTarget: null
  };

  function readStorage(key) {
    try { return window.localStorage.getItem(key); } catch (e) { return null; }
  }
  function writeStorage(key, value) {
    try { window.localStorage.setItem(key, value); } catch (e) { /* file:// or private mode */ }
  }
  function t(key, vars) {
    const dict = I18N[state.lang] || I18N.en;
    let text = Object.prototype.hasOwnProperty.call(dict, key) ? dict[key] : (I18N.en[key] || key);
    if (vars) {
      Object.keys(vars).forEach(function (k) {
        text = text.split('{' + k + '}').join(String(vars[k]));
      });
    }
    return text;
  }
  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }
  function clamp(v, min, max) { return Math.max(min, Math.min(max, v)); }

  // ---------------------------------------------------------------------------------------
  // Static content data (apps, quick actions, hidden apps, icons)
  // ---------------------------------------------------------------------------------------
  const ICONS = {
    flashlight: '<path d="M8.6 2.6h6.8l1.2 3.3v3.2l-1.8 2.4v7.3c0 1-.8 1.8-1.8 1.8h-2c-1 0-1.8-.8-1.8-1.8v-7.3L7.4 9.1V5.9z" fill="currentColor"/><rect x="10.2" y="12.6" width="3.6" height="1.5" rx="0.7" fill="currentColor" opacity="0.35"/>',
    wifi: '<path d="M3.5 9.2a12.5 12.5 0 0 1 17 0M6.4 12.4a8.3 8.3 0 0 1 11.2 0M9.2 15.6a4.3 4.3 0 0 1 5.6 0" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><circle cx="12" cy="18.5" r="1.4" fill="currentColor"/>',
    bluetooth: '<path d="M8 7l8 10M16 7L8 17M12 2.8v18.4M12 2.8l4.4 4.2-8.8 9.8M12 21.2l4.4-4.2-8.8-9.8" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>',
    battery: '<rect x="3" y="7" width="16" height="10" rx="3" fill="none" stroke="currentColor" stroke-width="1.9"/><rect x="20" y="10" width="2" height="4" rx="1" fill="currentColor"/><path d="M12.5 8.8L9.8 12.6h3.4l-1.2 3.6 3.6-4.4h-3.4z" fill="currentColor"/>',
    volume: '<path d="M4 9.5h3.2L12 5.6v12.8l-4.8-3.9H4z" fill="currentColor"/><path d="M15 9a4.2 4.2 0 0 1 0 6M17.6 6.6a8 8 0 0 1 0 10.8" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
    brightness: '<circle cx="12" cy="12" r="3.8" fill="currentColor"/><g stroke="currentColor" stroke-width="1.9" stroke-linecap="round"><path d="M12 2.6v2M12 19.4v2M2.6 12h2M19.4 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M18.7 5.3l-1.4 1.4M6.7 17.3l-1.4 1.4"/></g>',
    settings: '<circle cx="12" cy="12" r="3.1" fill="none" stroke="currentColor" stroke-width="2"/><g stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 2.8v2.1M12 19.1v2.1M2.8 12h2.1M19.1 12h2.1M5.5 5.5l1.5 1.5M17 17l1.5 1.5M18.5 5.5L17 7M7 17l-1.5 1.5"/></g>',
    calculator: '<rect x="5" y="2.8" width="14" height="18.4" rx="3.2" fill="none" stroke="currentColor" stroke-width="1.9"/><rect x="8" y="6.2" width="8" height="3.2" rx="1" fill="currentColor"/><g fill="currentColor"><circle cx="8.4" cy="12.4" r="1"/><circle cx="12" cy="12.4" r="1"/><circle cx="15.6" cy="12.4" r="1"/><circle cx="8.4" cy="15.8" r="1"/><circle cx="12" cy="15.8" r="1"/><circle cx="15.6" cy="15.8" r="1"/><circle cx="8.4" cy="19" r="1"/><rect x="11" y="18" width="5.6" height="2" rx="1"/></g>',
    calendar: '<rect x="3.4" y="5" width="17.2" height="16" rx="3.2" fill="none" stroke="currentColor" stroke-width="1.9"/><path d="M3.4 9.6h17.2M8 3v4M16 3v4" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/><g fill="currentColor"><circle cx="8" cy="13.4" r="1.2"/><circle cx="12" cy="13.4" r="1.2"/><circle cx="16" cy="13.4" r="1.2"/><circle cx="8" cy="17.4" r="1.2"/><circle cx="12" cy="17.4" r="1.2"/></g>',
    camera: '<path d="M4 7.6h3l1.4-2h7.2l1.4 2h3A1.6 1.6 0 0 1 21.6 9.2v9A1.6 1.6 0 0 1 20 19.8H4a1.6 1.6 0 0 1-1.6-1.6v-9A1.6 1.6 0 0 1 4 7.6z" fill="currentColor"/><circle cx="12" cy="13.4" r="4" fill="none" stroke="currentColor" stroke-width="2"/><circle cx="17.6" cy="10.6" r="1" fill="currentColor" opacity="0.5"/>',
    clock: '<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.9"/><path d="M12 7v5.4l3.7 2.2" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>',
    contacts: '<circle cx="12" cy="8" r="3.8" fill="currentColor"/><path d="M4.8 20c.6-4 3.4-6 7.2-6s6.6 2 7.2 6z" fill="currentColor"/>',
    files: '<path d="M3.2 7.2c0-1.4 1.1-2.5 2.5-2.5h4l2.1 2.2h6.5c1.4 0 2.5 1.1 2.5 2.5v8.4c0 1.4-1.1 2.5-2.5 2.5H5.7c-1.4 0-2.5-1.1-2.5-2.5z" fill="currentColor"/>',
    gallery: '<rect x="3.4" y="4" width="17.2" height="16" rx="3.4" fill="none" stroke="currentColor" stroke-width="1.9"/><circle cx="8.4" cy="9" r="1.8" fill="currentColor"/><path d="M4.8 17.8l5.2-5.3 3.4 3.4 2.2-2.2 4.8 4.4z" fill="currentColor"/>',
    maps: '<path d="M12 21.2s-6.7-6-6.7-11.2a6.7 6.7 0 1 1 13.4 0C18.7 15.2 12 21.2 12 21.2z" fill="currentColor"/><circle cx="12" cy="10" r="2.4" fill="var(--primary-container, #fff)"/>',
    messages: '<path d="M5.2 4.2h13.6c1.5 0 2.7 1.2 2.7 2.7v7.5c0 1.5-1.2 2.7-2.7 2.7h-6.2l-4.6 3.5v-3.5H5.2c-1.5 0-2.7-1.2-2.7-2.7V6.9c0-1.5 1.2-2.7 2.7-2.7z" fill="currentColor"/><g fill="var(--primary-container, #fff)"><circle cx="7.8" cy="10.6" r="1.1"/><circle cx="12" cy="10.6" r="1.1"/><circle cx="16.2" cy="10.6" r="1.1"/></g>',
    music: '<path d="M18.6 3.6v11.1a3.4 3.4 0 1 1-2-3.1V7.2l-7.2 1.6v8.3a3.4 3.4 0 1 1-2-3.1V7z" fill="currentColor"/>',
    notes: '<rect x="5.2" y="2.8" width="13.6" height="18.4" rx="3.2" fill="none" stroke="currentColor" stroke-width="1.9"/><path d="M8.4 8h7.2M8.4 12h7.2M8.4 16h4.6" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/>',
    phone: '<path d="M6.4 3.2h2.9c.7 0 1.3.5 1.5 1.2l1.3 4.2c.2.6 0 1.2-.5 1.6l-2 1.5a13.6 13.6 0 0 0 4.7 4.7l1.5-2c.4-.5 1-.7 1.6-.5l4.2 1.3c.7.2 1.2.8 1.2 1.5v2.9c0 1.2-1 2.2-2.2 2.2C11.3 21.8 2.2 12.7 2.2 5.4c0-1.2 1-2.2 2.2-2.2z" fill="currentColor"/>',
    weather: '<circle cx="9" cy="8.4" r="4.1" fill="currentColor"/><path d="M5.8 17.2c0-2.1 1.7-3.8 3.8-3.8 1.5 0 2.8.8 3.4 2.1h.8c1.5 0 2.7 1.2 2.7 2.7H6.4c-.4-.4-.6-.7-.6-1z" fill="currentColor" opacity="0.78"/>',
    browser: '<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.9"/><ellipse cx="12" cy="12" rx="4" ry="9" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M3.4 12h17.2M4.9 7.6h14.2M4.9 16.4h14.2" fill="none" stroke="currentColor" stroke-width="1.4"/>',
    recorder: '<rect x="8.2" y="2.8" width="7.6" height="11.6" rx="3.8" fill="currentColor"/><path d="M5.4 11.2a6.6 6.6 0 0 0 13.2 0M12 17.8v3.4M8.4 21.2h7.2" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/>',
    bank: '<path d="M3 9.2L12 4l9 5.2v1.6H3zM5 12.4h2.4v6H5zM10.8 12.4h2.4v6h-2.4zM16.6 12.4H19v6h-2.4zM3.4 20h17.2" fill="currentColor"/><path d="M5 12.4h2.4v6H5zM10.8 12.4h2.4v6h-2.4zM16.6 12.4H19v6h-2.4z" fill="currentColor"/>',
    journal: '<path d="M5.2 4.2c0-1 .8-1.8 1.8-1.8h11.8v16.8H7c-1 0-1.8.8-1.8 1.8z" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"/><path d="M5.2 18.6c0-1 .8-1.8 1.8-1.8h11.8M9 7.2h6M9 10.8h6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
    vault: '<path d="M12 2.8l7.6 3.1v5.5c0 4.6-3.1 8.7-7.6 10.2-4.5-1.5-7.6-5.6-7.6-10.2V5.9z" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"/><rect x="9" y="10.2" width="6" height="5.2" rx="1.4" fill="currentColor"/><path d="M10.2 10.2V9a1.8 1.8 0 0 1 3.6 0v1.2" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
    globe: '<circle cx="12" cy="12" r="8.8" fill="none" stroke="currentColor" stroke-width="1.9"/><ellipse cx="12" cy="12" rx="4" ry="8.8" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M3.5 12h17M5 7.6h14M5 16.4h14" fill="none" stroke="currentColor" stroke-width="1.4"/>',
    pin: '<path d="M12 21s-6.5-6-6.5-11a6.5 6.5 0 1 1 13 0c0 5-6.5 11-6.5 11z" fill="none" stroke="currentColor" stroke-width="1.9"/><circle cx="12" cy="10" r="2.2" fill="currentColor"/>',
    store: '<path d="M4 8.5l8-4 8 4-8 4zM4 8.5v7l8 4 8-4v-7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/>',
    search: '<circle cx="10.5" cy="10.5" r="5.7" fill="none" stroke="currentColor" stroke-width="2"/><path d="M15 15l4.5 4.5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>'
  };

  const APPS = [
    { id: 'maps', icon: 'maps', tone: 0, aliases: ['mapa', 'mapy', 'maps', 'nawigacja', 'navigation', 'lokalizacja', 'location'], recent: true },
    { id: 'settings', icon: 'settings', tone: 1, aliases: ['ustawienia', 'settings', 'ustawienia typeway', 'typeway settings'] },
    { id: 'calculator', icon: 'calculator', tone: 2, aliases: ['kalkulator', 'calculator', 'calc', 'licz'] },
    { id: 'calendar', icon: 'calendar', tone: 0, aliases: ['kalendarz', 'calendar', 'wydarzenia', 'events'] },
    { id: 'camera', icon: 'camera', tone: 1, aliases: ['aparat', 'camera', 'zdjecia', 'zdjęcia'], recent: true },
    { id: 'clock', icon: 'clock', tone: 2, aliases: ['zegar', 'clock', 'alarm', 'budzik', 'timer'] },
    { id: 'contacts', icon: 'contacts', tone: 0, aliases: ['kontakty', 'contacts', 'osoby', 'people'] },
    { id: 'files', icon: 'files', tone: 1, aliases: ['pliki', 'files', 'menedzer plikow', 'menedżer plików', 'foldery'] },
    { id: 'gallery', icon: 'gallery', tone: 2, aliases: ['galeria', 'gallery', 'zdjecia', 'zdjęcia', 'photos'] },
    { id: 'messages', icon: 'messages', tone: 0, aliases: ['wiadomosci', 'wiadomości', 'messages', 'sms', 'czat'] },
    { id: 'music', icon: 'music', tone: 1, aliases: ['muzyka', 'music', 'odtwarzacz', 'player'], recent: true },
    { id: 'notes', icon: 'notes', tone: 2, aliases: ['notatki', 'notes', 'notatnik', 'notebook'], recent: true },
    { id: 'phone', icon: 'phone', tone: 0, aliases: ['telefon', 'phone', 'dialer', 'polaczenia', 'połączenia'] },
    { id: 'weather', icon: 'weather', tone: 1, aliases: ['pogoda', 'weather', 'forecast'] },
    { id: 'browser', icon: 'browser', tone: 2, aliases: ['przegladarka', 'przeglądarka', 'browser', 'internet', 'www'] },
    { id: 'recorder', icon: 'recorder', tone: 0, aliases: ['dyktafon', 'recorder', 'nagrywanie', 'voice'] }
  ];

  const HIDDEN_APPS = [
    { id: 'bank', icon: 'bank', tone: 1, aliases: [] },
    { id: 'journal', icon: 'journal', tone: 2, aliases: [] },
    { id: 'vault', icon: 'vault', tone: 0, aliases: [] }
  ];

  const FAVORITE_IDS = ['phone', 'messages', 'browser', 'camera', 'notes', 'maps', 'music', 'settings'];
  const RECENT_IDS = ['camera', 'music', 'weather', 'notes'];

  const QUICK_ACTIONS = [
    { id: 'flashlight', icon: 'flashlight', aliases: ['latarka', 'flashlight', 'torch', 'swiatlo', 'światło'] },
    { id: 'wifi', icon: 'wifi', aliases: ['wifi', 'wi-fi', 'internet', 'wlan', 'siec', 'sieć'] },
    { id: 'bluetooth', icon: 'bluetooth', aliases: ['bluetooth', 'bt', 'sluchawki', 'słuchawki'] },
    { id: 'battery', icon: 'battery', aliases: ['bateria', 'battery', 'akumulator', 'ladowanie', 'ładowanie'] },
    { id: 'sound', icon: 'volume', aliases: ['dzwiek', 'dźwięk', 'sound', 'volume', 'glosnosc', 'głośność'] },
    { id: 'display', icon: 'brightness', aliases: ['wyswietlacz', 'wyświetlacz', 'display', 'brightness', 'jasnosc', 'jasność'] },
    { id: 'apps', icon: 'settings', aliases: ['aplikacje', 'apps', 'app settings'] },
    { id: 'system', icon: 'settings', aliases: ['ustawienia telefonu', 'ustawienia systemowe', 'system settings', 'phone settings'] }
  ];

  const PALETTE_LABELS = {
    sage: { en: 'Sage', pl: 'Szałwia' },
    lavender: { en: 'Lavender', pl: 'Lawenda' },
    peach: { en: 'Peach', pl: 'Brzoskwinia' },
    sky: { en: 'Sky', pl: 'Błękit' },
    sand: { en: 'Sand', pl: 'Piasek' },
    blush: { en: 'Blush', pl: 'Róż' },
    monochrome: { en: 'Monochrome', pl: 'Monochromatyczny' }
  };

  // ---------------------------------------------------------------------------------------
  // DOM refs (resolved once the deferred script executes)
  // ---------------------------------------------------------------------------------------
  const root = document.documentElement;
  const metaDescription = document.querySelector('meta[name="description"]');
  const metaThemeColor = document.querySelector('meta[name="theme-color"]');
  const searchInput = document.getElementById('searchInput');
  const clearSearch = document.getElementById('clearSearch');
  const azButton = document.getElementById('azButton');
  const settingsButton = document.getElementById('settingsButton');
  const phoneScreen = document.getElementById('phoneScreen');
  const phoneStatusTime = document.getElementById('phoneStatusTime');
  const homeClock = document.getElementById('homeClock');
  const homeDate = document.getElementById('homeDate');
  const favRow = document.getElementById('favRow');
  const resultsList = document.getElementById('resultsList');
  const webPills = document.getElementById('webPills');
  const simKeyboard = document.getElementById('simKeyboard');
  const drawerLayer = document.getElementById('drawerLayer');
  const drawerList = document.getElementById('drawerList');
  const drawerClose = document.getElementById('drawerClose');
  const recentStrip = document.getElementById('recentStrip');
  const azRail = document.getElementById('azRail');
  const letterBubble = document.getElementById('letterBubble');
  const drawerListWrap = document.querySelector('.drawer-list-wrap');
  const phoneToast = document.getElementById('phoneToast');
  const homeGesture = document.getElementById('homeGesture');
  const widgetStack = document.getElementById('widgetStack');
  const widgetDots = document.getElementById('widgetDots');
  const npToggle = document.getElementById('npToggle');
  const npPrev = document.getElementById('npPrev');
  const npNext = document.getElementById('npNext');
  const downloadBtns = Array.from(document.querySelectorAll('[data-release-download]'));
  const releaseMetaText = document.getElementById('releaseMetaText');
  const demoChips = document.getElementById('demoChips');
  const langButtons = Array.from(document.querySelectorAll('[data-lang]'));
  const themeButtons = Array.from(document.querySelectorAll('[data-theme-choice]'));
  const paletteButtons = Array.from(document.querySelectorAll('[data-palette-choice]'));

  // ---------------------------------------------------------------------------------------
  // Utilities: normalize, fuzzy matching, expression parser, release formatting
  // ---------------------------------------------------------------------------------------
  function normalizeText(value) {
    return String(value == null ? '' : value)
      .toLowerCase()
      .replace(/ł/g, 'l').replace(/đ/g, 'd').replace(/ø/g, 'o').replace(/ß/g, 'ss')
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-z0-9#+\-*/^%().,\s]/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
  }

  function levenshtein(a, b) {
    if (a === b) return 0;
    if (!a.length) return b.length;
    if (!b.length) return a.length;
    let prev = [];
    for (let j = 0; j <= b.length; j++) prev[j] = j;
    for (let i = 1; i <= a.length; i++) {
      const cur = [i];
      for (let j = 1; j <= b.length; j++) {
        const cost = a[i - 1] === b[j - 1] ? 0 : 1;
        cur[j] = Math.min(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost);
      }
      prev = cur;
    }
    return prev[b.length];
  }

  function isSubsequence(query, target) {
    let qi = 0;
    for (let i = 0; i < target.length && qi < query.length; i++) {
      if (target[i] === query[qi]) qi++;
    }
    return qi === query.length;
  }

  function matchScore(query, rawLabel) {
    const q = normalizeText(query);
    if (!q) return 0;
    const label = normalizeText(rawLabel);
    if (!label) return 0;
    if (label === q) return 1000;
    if (label.startsWith(q)) return 820 - Math.min(120, (label.length - q.length) * 8);
    const words = label.split(' ').filter(Boolean);
    if (words.some(function (w) { return w.startsWith(q); })) return 730 - Math.min(80, (label.length - q.length) * 4);
    const initials = words.map(function (w) { return w[0]; }).join('');
    if (initials === q) return 690;
    if (label.indexOf(' ' + q) !== -1) return 620;
    if (label.includes(q)) return 560 - Math.min(60, (label.length - q.length) * 2);
    if (q.length >= 3) {
      if (isSubsequence(q, label)) return 390 - Math.min(60, label.length);
      const distance = levenshtein(q, label.slice(0, Math.max(q.length + 2, label.length)));
      if (distance <= 2) return 300 - distance * 40;
      const anyWordTypo = words.some(function (w) {
        return w.length >= 3 && Math.abs(w.length - q.length) <= 2 && levenshtein(q, w) <= 2;
      });
      if (anyWordTypo) return 280;
    }
    return 0;
  }

  function evaluateExpression(raw) {
    const src = String(raw || '').trim().replace(/,/g, '.').replace(/×/g, '*').replace(/÷/g, '/');
    if (!src || !/^[0-9+\-*/^().%\s]+$/.test(src)) return null;
    if (!/[0-9]/.test(src) || !/[+\-*/^%]/.test(src)) return null;
    const tokens = [];
    const re = /\s*(\d+(?:\.\d+)?|\.\d+|[()+\-*/^%])/g;
    let match;
    let consumed = 0;
    while ((match = re.exec(src)) !== null) {
      if (match.index !== consumed) return null;
      tokens.push(match[1]);
      consumed = re.lastIndex;
    }
    if (consumed !== src.length || tokens.length === 0) return null;

    let pos = 0;
    function peek() { return tokens[pos]; }
    function parseExpression() {
      let value = parseTerm();
      while (peek() === '+' || peek() === '-') {
        const op = tokens[pos++];
        const rhs = parseTerm();
        value = op === '+' ? value + rhs : value - rhs;
      }
      return value;
    }
    function parseTerm() {
      let value = parsePower();
      while (peek() === '*' || peek() === '/') {
        const op = tokens[pos++];
        const rhs = parsePower();
        value = op === '*' ? value * rhs : value / rhs;
      }
      return value;
    }
    function parsePower() {
      let value = parseUnary();
      if (peek() === '^') {
        pos++;
        value = Math.pow(value, parsePower());
      }
      return value;
    }
    function parseUnary() {
      if (peek() === '+') { pos++; return parseUnary(); }
      if (peek() === '-') { pos++; return -parseUnary(); }
      return parsePrimary();
    }
    function parsePrimary() {
      let value;
      const token = peek();
      if (token === '(') {
        pos++;
        value = parseExpression();
        if (peek() !== ')') throw new Error('unbalanced');
        pos++;
      } else if (token != null && /^\d|^\./.test(token)) {
        pos++;
        value = parseFloat(token);
      } else {
        throw new Error('unexpected token');
      }
      while (peek() === '%') {
        pos++;
        value /= 100;
      }
      return value;
    }
    try {
      const value = parseExpression();
      if (pos !== tokens.length || !Number.isFinite(value)) return null;
      return value;
    } catch (e) {
      return null;
    }
  }

  function formatResult(value) {
    const rounded = Math.round(value * 1e9) / 1e9;
    if (Object.is(rounded, -0)) return '0';
    return String(rounded);
  }

  function formatBytes(bytes) {
    if (typeof bytes !== 'number' || !isFinite(bytes) || bytes <= 0) return '';
    if (bytes >= 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(bytes >= 100 * 1024 * 1024 ? 0 : 1) + ' MB';
    if (bytes >= 1024) return Math.round(bytes / 1024) + ' KB';
    return bytes + ' B';
  }

  // ---------------------------------------------------------------------------------------
  // Theme / palette / language
  // ---------------------------------------------------------------------------------------
  function applyTheme(theme, persist) {
    if (!THEMES.includes(theme)) theme = 'light';
    state.theme = theme;
    root.setAttribute('data-theme', theme);
    themeButtons.forEach(function (btn) {
      const active = btn.dataset.themeChoice === theme;
      btn.setAttribute('aria-pressed', active ? 'true' : 'false');
    });
    if (metaThemeColor) {
      metaThemeColor.setAttribute('content', theme === 'light' ? '#f8f6fc' : (theme === 'amoled' ? '#000000' : '#121016'));
    }
    if (persist) writeStorage('typeway-theme', theme);
  }

  function applyPalette(palette, persist) {
    if (!PALETTES.includes(palette)) palette = 'lavender';
    state.palette = palette;
    root.setAttribute('data-palette', palette);
    paletteButtons.forEach(function (btn) {
      const active = btn.dataset.paletteChoice === palette;
      btn.setAttribute('aria-pressed', active ? 'true' : 'false');
      const label = PALETTE_LABELS[palette];
      if (label) btn.setAttribute('title', label[state.lang] || label.en);
    });
    if (persist) writeStorage('typeway-palette', palette);
  }

  function applyLanguage(lang, persist) {
    state.lang = lang === 'pl' ? 'pl' : 'en';
    root.setAttribute('lang', state.lang);
    document.title = t('meta.title');
    if (metaDescription) metaDescription.setAttribute('content', t('meta.description'));

    document.querySelectorAll('[data-i18n]').forEach(function (el) {
      el.textContent = t(el.dataset.i18n);
    });
    document.querySelectorAll('[data-i18n-aria]').forEach(function (el) {
      el.setAttribute('aria-label', t(el.dataset.i18nAria));
    });
    document.querySelectorAll('[data-i18n-title]').forEach(function (el) {
      el.setAttribute('title', t(el.dataset.i18nTitle));
    });
    document.querySelectorAll('[data-i18n-placeholder]').forEach(function (el) {
      el.setAttribute('placeholder', t(el.dataset.i18nPlaceholder));
    });
    langButtons.forEach(function (btn) {
      btn.setAttribute('aria-pressed', btn.dataset.lang === state.lang ? 'true' : 'false');
    });
    paletteButtons.forEach(function (btn) {
      const label = PALETTE_LABELS[btn.dataset.paletteChoice];
      if (label) btn.setAttribute('title', label[state.lang] || label.en);
    });

    updateClock();
    renderReleaseMeta();
    renderKeyboard();
    renderFavorites();
    renderRecentStrip();
    renderDrawer();
    renderResults();
    updateNowPlayingUi();
    if (persist) writeStorage('typeway-lang', state.lang);
  }

  // ---------------------------------------------------------------------------------------
  // Clock / date
  // ---------------------------------------------------------------------------------------
  function updateClock() {
    const now = new Date();
    const locale = state.lang === 'pl' ? 'pl-PL' : 'en-GB';
    let time = '';
    let date = '';
    try {
      time = new Intl.DateTimeFormat(locale, { hour: '2-digit', minute: '2-digit', hour12: false }).format(now);
      date = new Intl.DateTimeFormat(locale, { weekday: 'short', day: 'numeric', month: 'short' }).format(now);
    } catch (e) {
      time = '22:02';
      date = t('sim.date');
    }
    if (phoneStatusTime) phoneStatusTime.textContent = time;
    if (homeClock) homeClock.textContent = time;
    if (homeDate) homeDate.textContent = date;
  }

  // ---------------------------------------------------------------------------------------
  // GitHub release fetch (graceful fallback)
  // ---------------------------------------------------------------------------------------
  function pickSignedReleaseAsset(assets) {
    if (!Array.isArray(assets)) return null;
    const isValid = function (name) {
      return !/unsigned|debug|galaxy/i.test(name);
    };
    return assets.find(function (asset) {
      const name = String(asset.name || '');
      return /-github-release\.apk$/i.test(name) && isValid(name);
    }) || assets.find(function (asset) {
      const name = String(asset.name || '');
      return /-release\.apk$/i.test(name) && isValid(name);
    }) || null;
  }

  function setDownloadHref(url) {
    downloadBtns.forEach(function (btn) {
      btn.href = url;
    });
  }

  function renderReleaseMeta() {
    if (!releaseMetaText) return;
    const rel = state.release;
    if (rel.status === 'asset') {
      const size = formatBytes(rel.size);
      releaseMetaText.textContent = size
        ? t('release.assetMeta', { tag: rel.tag, file: rel.name, size: size })
        : t('release.assetMetaNoSize', { tag: rel.tag, file: rel.name });
    } else if (rel.status === 'page') {
      releaseMetaText.textContent = t('release.pageMeta', { tag: rel.tag });
    } else if (rel.status === 'error') {
      releaseMetaText.textContent = t('release.errorMeta', { version: FALLBACK_VERSION });
    } else {
      releaseMetaText.textContent = t('hero.releaseFallback');
    }
  }

  function fetchLatestRelease() {
    state.release = { status: 'loading' };
    setDownloadHref(LATEST_RELEASE_URL);
    renderReleaseMeta();
    if (!window.fetch) {
      state.release = { status: 'error' };
      renderReleaseMeta();
      return;
    }
    fetch('https://api.github.com/repos/' + REPO + '/releases/latest', {
      headers: { Accept: 'application/vnd.github+json' },
      cache: 'no-store'
    }).then(function (response) {
      if (!response.ok) throw new Error('HTTP ' + response.status);
      return response.json();
    }).then(function (data) {
      const tag = data && data.tag_name ? String(data.tag_name) : ('v' + FALLBACK_VERSION);
      const asset = pickSignedReleaseAsset(data && data.assets);
      if (asset && asset.browser_download_url) {
        state.release = {
          status: 'asset',
          tag: tag,
          name: String(asset.name || 'typeway-release.apk'),
          size: Number(asset.size || 0),
          url: String(asset.browser_download_url)
        };
        setDownloadHref(state.release.url);
      } else {
        const url = (data && typeof data.html_url === 'string' && data.html_url) ? data.html_url : LATEST_RELEASE_URL;
        state.release = { status: 'page', tag: tag, url: url };
        setDownloadHref(url);
      }
      renderReleaseMeta();
    }).catch(function () {
      state.release = { status: 'error' };
      setDownloadHref(LATEST_RELEASE_URL);
      renderReleaseMeta();
    });
  }

  // ---------------------------------------------------------------------------------------
  // Toast
  // ---------------------------------------------------------------------------------------
  let toastTimer = null;
  function showToast(message) {
    if (!phoneToast) return;
    phoneToast.textContent = message;
    phoneToast.classList.add('show');
    if (toastTimer) window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(function () {
      phoneToast.classList.remove('show');
    }, 1900);
  }

  // ---------------------------------------------------------------------------------------
  // Icon helpers
  // ---------------------------------------------------------------------------------------
  function iconSvg(name) {
    const inner = ICONS[name] || ICONS.search;
    return '<svg viewBox="0 0 24 24" aria-hidden="true">' + inner + '</svg>';
  }
  function appIconHtml(app, extraClass) {
    return '<span class="app-icon tone-' + app.tone + (extraClass ? ' ' + extraClass : '') + '">' + iconSvg(app.icon) + '</span>';
  }
  function appLabel(app) {
    return t('app.' + app.id) || app.id;
  }
  function getAppById(id) {
    return APPS.find(function (app) { return app.id === id; }) ||
      HIDDEN_APPS.find(function (app) { return app.id === id; }) || null;
  }
  function actionTitle(action) { return t('actions.' + action.id + '.title'); }
  function actionSubtitle(action) {
    if (action.id === 'flashlight') {
      return t(state.torchOn ? 'actions.flashlight.subOn' : 'actions.flashlight.subOff');
    }
    return t('actions.' + action.id + '.sub');
  }

  // ---------------------------------------------------------------------------------------
  // Search results
  // ---------------------------------------------------------------------------------------
  function isSecretQuery(query) {
    return query.trim().toLowerCase() === '#tajne';
  }

  function buildResults(query) {
    const raw = query.trim();
    if (!raw) return [];
    const qNorm = normalizeText(raw);
    const secret = isSecretQuery(raw);
    const items = [];

    // Calculator has top priority when the query is a valid math expression.
    const calcValue = evaluateExpression(raw);
    if (calcValue !== null) {
      const resultText = formatResult(calcValue);
      items.push({
        key: 'calculator',
        kind: 'calculator',
        score: 1200,
        title: t('sim.calculatorTitle'),
        subtitle: raw,
        resultText: resultText,
        icon: 'calculator',
        tone: 0
      });
    }

    // Hidden apps are revealed only by the exact secret phrase.
    if (secret) {
      HIDDEN_APPS.forEach(function (app, index) {
        items.push({
          key: 'hidden:' + app.id,
          kind: 'hidden',
          app: app,
          score: 1100 - index,
          title: appLabel(app),
          subtitle: t('sim.hiddenSub'),
          badge: t('sim.hiddenSub')
        });
      });
    } else if (qNorm) {
      // Quick system actions.
      QUICK_ACTIONS.forEach(function (action) {
        const best = Math.max.apply(null, action.aliases.concat([actionTitle(action)]).map(function (alias) {
          return matchScore(raw, alias);
        }));
        if (best > 0) {
          items.push({
            key: 'action:' + action.id,
            kind: 'action',
            action: action,
            score: best + 20,
            title: actionTitle(action),
            subtitle: actionSubtitle(action),
            icon: action.icon,
            tone: 0,
            badge: action.id === 'flashlight' ? t(state.torchOn ? 'actions.flashlight.on' : 'actions.flashlight.off') : null
          });
        }
      });

      // Installed apps (with both English and Polish labels + aliases).
      APPS.forEach(function (app) {
        const candidates = [appLabel(app)];
        if (I18N.en['app.' + app.id]) candidates.push(I18N.en['app.' + app.id]);
        if (I18N.pl['app.' + app.id]) candidates.push(I18N.pl['app.' + app.id]);
        Array.prototype.push.apply(candidates, app.aliases || []);
        const best = Math.max.apply(null, candidates.map(function (c) { return matchScore(raw, c); }));
        if (best > 0) {
          items.push({
            key: 'app:' + app.id,
            kind: 'app',
            app: app,
            score: best,
            title: appLabel(app),
            subtitle: t('sim.appSub'),
            badge: null
          });
        }
      });
    }

    // Sort deterministically: score desc, shorter title, key.
    items.sort(function (a, b) {
      if (b.score !== a.score) return b.score - a.score;
      if (a.title.length !== b.title.length) return a.title.length - b.title.length;
      if (a.title !== b.title) return a.title.localeCompare(b.title);
      return a.key.localeCompare(b.key);
    });

    // Web search fallback always sits at the top of the visual stack (lowest priority).
    if (!secret) {
      items.push({
        key: 'web',
        kind: 'web',
        score: -1,
        title: t('sim.webFallbackTitle', { query: raw }),
        subtitle: t('sim.webFallbackSub'),
        icon: 'globe',
        tone: 1
      });
    }
    return items;
  }

  function renderResults() {
    if (!resultsList) return;
    const query = state.query;
    const raw = query.trim();
    if (!raw) {
      state.results = [];
      resultsList.innerHTML = '';
      return;
    }
    const items = buildResults(query);
    state.results = items;
    if (!items.length) {
      resultsList.innerHTML = '<div class="result-card"><span class="result-body"><span class="result-sub">' +
        escapeHtml(t('sim.noResults')) + '</span></span></div>';
      return;
    }
    // DOM order = rank order; CSS column-reverse anchors rank 0 (index 0) at the bottom,
    // directly above the search bar and keyboard, while remaining results stack upward.
    resultsList.innerHTML = items.map(function (item, index) {
      const isTop = index === 0;
      let iconBlock = '';
      let titleHtml = '';
      let bodyExtra = '';
      let subtitle = item.subtitle || '';
      let badgeHtml = item.badge ? '<span class="result-badge">' + escapeHtml(item.badge) + '</span>' : '';

      if (item.kind === 'app' || item.kind === 'hidden') {
        iconBlock = appIconHtml(item.app);
        titleHtml = '<span class="result-title-row"><span class="result-title">' + escapeHtml(item.title) + '</span>' + badgeHtml + '</span>';
      } else if (item.kind === 'calculator') {
        iconBlock = '<span class="app-icon tone-0">' + iconSvg('calculator') + '</span>';
        titleHtml = '<span class="result-title-row"><span class="result-title">' + escapeHtml(item.title) + '</span>' +
          '<span class="result-badge">' + escapeHtml(item.subtitle) + '</span></span>';
        bodyExtra = '<span class="result-calc-value">' + escapeHtml(item.resultText) + '</span>';
        subtitle = t('sim.calculatorSub');
      } else if (item.kind === 'action') {
        iconBlock = '<span class="app-icon tone-0">' + iconSvg(item.icon) + '</span>';
        titleHtml = '<span class="result-title-row"><span class="result-title">' + escapeHtml(item.title) + '</span>' + badgeHtml + '</span>';
      } else {
        iconBlock = '<span class="app-icon tone-1">' + iconSvg(item.icon) + '</span>';
        titleHtml = '<span class="result-title-row"><span class="result-title">' + escapeHtml(item.title) + '</span></span>';
      }

      return '<button type="button" class="result-card' + (isTop ? ' top' : '') + '" data-result-index="' + index + '">' +
        iconBlock +
        '<span class="result-body">' + titleHtml + bodyExtra +
        (subtitle ? '<span class="result-sub">' + escapeHtml(subtitle) + '</span>' : '') +
        '</span>' +
        (isTop ? '<span class="result-enter" aria-hidden="true">↵</span>' : '') +
        '</button>';
    }).join('');
  }

  function copyText(text) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      return navigator.clipboard.writeText(text).catch(function () { return false; });
    }
    try {
      const area = document.createElement('textarea');
      area.value = text;
      area.setAttribute('readonly', '');
      area.style.position = 'fixed';
      area.style.opacity = '0';
      document.body.appendChild(area);
      area.select();
      const ok = document.execCommand('copy');
      document.body.removeChild(area);
      return Promise.resolve(ok);
    } catch (e) {
      return Promise.resolve(false);
    }
  }

  function toggleTorch() {
    state.torchOn = !state.torchOn;
    phoneScreen.classList.toggle('torch-on', state.torchOn);
    renderResults();
    return state.torchOn;
  }

  function launchItem(item, viaEnter) {
    if (!item) return;
    if (item.kind === 'calculator') {
      copyText(item.resultText);
      showToast(t('sim.calcCopied', { value: item.resultText }));
      return;
    }
    if (item.kind === 'action') {
      if (item.action.id === 'flashlight') {
        const on = toggleTorch();
        showToast(t(on ? 'toast.flashOn' : 'toast.flashOff'));
      } else {
        showToast(t('sim.actionToast', { name: item.title }));
      }
      return;
    }
    if (item.kind === 'web') {
      showToast(t('sim.webToast', { query: state.query.trim() }));
      return;
    }
    if (item.kind === 'app' || item.kind === 'hidden') {
      if (item.kind === 'app' && item.app.id === 'settings') {
        showToast(t('sim.settingsToast'));
      } else {
        showToast(t('sim.appToast', { name: item.title }));
      }
      return;
    }
    showToast(t('sim.appToast', { name: item.title }));
  }

  function launchTopResult() {
    if (!state.query.trim()) return;
    const top = state.results[0];
    if (top) launchItem(top, true);
  }

  // ---------------------------------------------------------------------------------------
  // Search input state
  // ---------------------------------------------------------------------------------------
  function setQuery(nextQuery, options) {
    const opts = options || {};
    state.query = String(nextQuery == null ? '' : nextQuery);
    if (searchInput && !opts.fromInput) searchInput.value = state.query;
    if (clearSearch) clearSearch.hidden = state.query.length === 0;
    const searching = state.query.trim().length > 0;
    phoneScreen.classList.toggle('is-searching', searching);
    if (searching) {
      const secret = isSecretQuery(state.query);
      if (secret && !state.secretAnnounced) {
        state.secretAnnounced = true;
        showToast(t('sim.hiddenRevealToast'));
      } else if (!secret) {
        state.secretAnnounced = false;
      }
    } else {
      state.secretAnnounced = false;
    }
    renderResults();
  }

  // ---------------------------------------------------------------------------------------
  // Favorites, recent strip, drawer & alphabet rail
  // ---------------------------------------------------------------------------------------
  function renderFavorites() {
    if (!favRow) return;
    favRow.innerHTML = FAVORITE_IDS.map(function (id) {
      const app = getAppById(id);
      if (!app) return '';
      return '<button type="button" class="fav-item" data-app-id="' + escapeHtml(id) + '" aria-label="' + escapeHtml(appLabel(app)) + '">' +
        appIconHtml(app) + '<span class="label">' + escapeHtml(appLabel(app)) + '</span></button>';
    }).join('');
  }

  function renderRecentStrip() {
    if (!recentStrip) return;
    recentStrip.innerHTML = RECENT_IDS.map(function (id) {
      const app = getAppById(id);
      if (!app) return '';
      return '<button type="button" class="strip-item" data-app-id="' + escapeHtml(id) + '">' +
        appIconHtml(app) + '<span class="label">' + escapeHtml(appLabel(app)) + '</span></button>';
    }).join('');
  }

  function sectionLetter(label) {
    const normalized = normalizeText(label).trim();
    const first = normalized.charAt(0).toUpperCase();
    return first >= 'A' && first <= 'Z' ? first : '#';
  }

  function renderDrawer() {
    if (!drawerList) return;
    const sorted = APPS.map(function (app) {
      return { app: app, label: appLabel(app) };
    }).sort(function (a, b) {
      return a.label.localeCompare(b.label, state.lang === 'pl' ? 'pl' : 'en', { sensitivity: 'base' });
    });
    const groups = [];
    const byLetter = {};
    sorted.forEach(function (entry) {
      const letter = sectionLetter(entry.label);
      if (!byLetter[letter]) {
        byLetter[letter] = [];
        groups.push({ letter: letter, entries: byLetter[letter] });
      }
      byLetter[letter].push(entry);
    });
    groups.sort(function (a, b) {
      if (a.letter === '#') return 1;
      if (b.letter === '#') return -1;
      return a.letter.localeCompare(b.letter);
    });

    drawerList.innerHTML = groups.map(function (group) {
      const rows = group.entries.map(function (entry) {
        return '<button type="button" class="drawer-app" data-app-id="' + escapeHtml(entry.app.id) + '">' +
          appIconHtml(entry.app) + '<span class="label">' + escapeHtml(entry.label) + '</span></button>';
      }).join('');
      return '<section class="drawer-section" data-section="' + escapeHtml(group.letter) + '">' +
        '<div class="drawer-section-title">' + escapeHtml(group.letter) + '</div>' + rows + '</section>';
    }).join('');

    const letters = [];
    for (let code = 65; code <= 90; code++) letters.push(String.fromCharCode(code));
    if (byLetter['#']) letters.push('#');
    const available = new Set(groups.map(function (g) { return g.letter; }));
    azRail.innerHTML = letters.map(function (letter) {
      return '<button type="button" class="az-letter' + (available.has(letter) ? ' available' : '') +
        '" data-letter="' + escapeHtml(letter) + '" aria-label="' + escapeHtml(letter) + '">' + escapeHtml(letter) + '</button>';
    }).join('');
  }

  function nearestAvailableLetter(letter, availableLetters, fullOrder) {
    if (!availableLetters.length) return null;
    if (availableLetters.indexOf(letter) !== -1) return letter;
    const order = fullOrder.indexOf('#') === -1 ? fullOrder.concat(['#']) : fullOrder;
    const reqIndex = order.indexOf(letter);
    const targetIndex = reqIndex === -1 ? order.length - 1 : reqIndex;
    let best = null;
    let bestDistance = Infinity;
    let bestFollow = Infinity;
    availableLetters.forEach(function (candidate) {
      const idx = order.indexOf(candidate);
      if (idx === -1) return;
      const distance = Math.abs(idx - targetIndex);
      const follow = idx >= targetIndex ? 0 : 1;
      if (distance < bestDistance || (distance === bestDistance && follow < bestFollow)) {
        best = candidate;
        bestDistance = distance;
        bestFollow = follow;
      }
    });
    return best;
  }

  function scrollDrawerToSection(letter) {
    if (!letter || !drawerList) return;
    const section = drawerList.querySelector('.drawer-section[data-section="' + letter + '"]');
    if (!section) return;
    const listRect = drawerList.getBoundingClientRect();
    const sectionRect = section.getBoundingClientRect();
    const target = drawerList.scrollTop + (sectionRect.top - listRect.top) - 2;
    drawerList.scrollTop = Math.max(0, target);
  }

  function hideLetterBubble() {
    if (letterBubble) letterBubble.classList.remove('show');
    if (azRail) {
      azRail.querySelectorAll('.az-letter.active').forEach(function (el) { el.classList.remove('active'); });
    }
    state.railLastTarget = null;
  }

  function positionBubble(letter, clientY) {
    if (!letterBubble || !drawerListWrap) return;
    letterBubble.textContent = letter;
    letterBubble.classList.add('show');
    const wrapRect = drawerListWrap.getBoundingClientRect();
    const bubbleSize = 52;
    const rightOffset = 52;
    const left = Math.max(8, wrapRect.width - rightOffset - bubbleSize - 10);
    const top = clamp(clientY - wrapRect.top - bubbleSize / 2, 4, Math.max(4, wrapRect.height - bubbleSize - 4));
    letterBubble.style.left = left + 'px';
    letterBubble.style.top = top + 'px';
  }

  function selectRailLetter(letter, clientY) {
    const railButtons = Array.from(azRail.querySelectorAll('.az-letter'));
    const allLetters = railButtons.map(function (btn) { return btn.dataset.letter; });
    const available = railButtons.filter(function (btn) { return btn.classList.contains('available'); })
      .map(function (btn) { return btn.dataset.letter; });
    const target = nearestAvailableLetter(letter, available, allLetters);
    if (!target) return;
    if (target !== state.railLastTarget) {
      state.railLastTarget = target;
      railButtons.forEach(function (btn) {
        btn.classList.toggle('active', btn.dataset.letter === target);
      });
      scrollDrawerToSection(target);
    }
    positionBubble(target, clientY);
  }

  function handleRailPointer(event, phase) {
    if (!azRail) return;
    if (phase === 'down') {
      state.railActive = true;
      try { azRail.setPointerCapture(event.pointerId); } catch (e) { /* ignore */ }
      azRail.dataset.pointerId = String(event.pointerId);
      hideLetterBubble();
    }
    if (!state.railActive) return;
    if (phase === 'up') {
      state.railActive = false;
      if (azRail.dataset.pointerId) delete azRail.dataset.pointerId;
      hideLetterBubble();
      return;
    }
    const rect = azRail.getBoundingClientRect();
    if (!rect.height) return;
    const railButtons = Array.from(azRail.querySelectorAll('.az-letter'));
    if (!railButtons.length) return;
    const letters = railButtons.map(function (btn) { return btn.dataset.letter; });
    const y = clamp(event.clientY - rect.top, 0, rect.height - 0.01);
    const fraction = y / rect.height;
    const index = clamp(Math.floor(fraction * letters.length), 0, letters.length - 1);
    const touched = letters[index];
    if (touched) {
      event.preventDefault();
      selectRailLetter(touched, event.clientY);
    }
  }

  function openDrawer() {
    if (!phoneScreen) return;
    state.drawerOpen = true;
    phoneScreen.classList.add('drawer-open', 'keyboard-hidden');
    drawerLayer.setAttribute('aria-hidden', 'false');
    if (searchInput) searchInput.blur();
    hideLetterBubble();
    renderDrawer();
  }

  function closeDrawer(restoreKeyboard) {
    if (!phoneScreen) return;
    state.drawerOpen = false;
    phoneScreen.classList.remove('drawer-open');
    if (restoreKeyboard !== false) phoneScreen.classList.remove('keyboard-hidden');
    drawerLayer.setAttribute('aria-hidden', 'true');
    hideLetterBubble();
  }

  // ---------------------------------------------------------------------------------------
  // Simulated keyboard
  // ---------------------------------------------------------------------------------------
  function renderKeyboard() {
    if (!simKeyboard) return;
    const rows = [
      ['q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'],
      ['a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'],
      [{ fn: true, label: '⇧', aria: t('sim.kbShift') }, 'z', 'x', 'c', 'v', 'b', 'n', 'm',
        { action: 'backspace', fn: true, label: '⌫', aria: t('sim.kbBackspace') }],
      [{ fn: true, label: '123', aria: t('sim.kbSymbols') },
        { key: ',', label: ',' },
        { action: 'space', space: true, label: t('sim.kbSpace') },
        { key: '.', label: '.' },
        { action: 'enter', accent: true, label: '↵', aria: t('sim.kbEnter') }]
    ];
    const html = ['<div class="kb-hint">' + escapeHtml(t('sim.keyboardHint')) + '</div>'];
    rows.forEach(function (row, rowIndex) {
      html.push('<div class="kb-row row-' + (rowIndex + 1) + '">');
      row.forEach(function (key) {
        if (typeof key === 'string') {
          html.push('<button type="button" class="kb-key" data-key="' + escapeHtml(key) + '">' + escapeHtml(key.toUpperCase()) + '</button>');
          return;
        }
        const classes = ['kb-key'];
        if (key.fn) classes.push('fn');
        if (key.space) classes.push('space');
        if (key.accent) classes.push('accent');
        const dataAttr = key.key != null ? ' data-key="' + escapeHtml(key.key) + '"' :
          (key.action ? ' data-action="' + escapeHtml(key.action) + '"' : ' data-decorative="true"');
        const aria = key.aria ? ' aria-label="' + escapeHtml(key.aria) + '"' : '';
        html.push('<button type="button" class="' + classes.join(' ') + '"' + dataAttr + aria + '>' + escapeHtml(key.label) + '</button>');
      });
      html.push('</div>');
    });
    simKeyboard.innerHTML = html.join('');
  }

  // ---------------------------------------------------------------------------------------
  // Widget stack, Now Playing, favorites & demo chips
  // ---------------------------------------------------------------------------------------
  function setWidgetPage(index) {
    const count = 3;
    const next = ((index % count) + count) % count;
    state.widgetPage = next;
    if (widgetStack) {
      widgetStack.querySelectorAll('.widget-slide').forEach(function (slide) {
        slide.classList.toggle('active', Number(slide.dataset.slide) === next);
      });
    }
    if (widgetDots) {
      widgetDots.querySelectorAll('.widget-dot').forEach(function (dot) {
        const active = Number(dot.dataset.widgetPage) === next;
        dot.classList.toggle('active', active);
        dot.setAttribute('aria-pressed', active ? 'true' : 'false');
      });
    }
  }

  function updateNowPlayingUi() {
    if (!npToggle) return;
    npToggle.classList.toggle('playing', state.musicPlaying);
    npToggle.setAttribute('aria-label', t('sim.playPause'));
  }

  // Home gesture: clear search, close overlays, restore keyboard, reset scroll & widgets.
  function resetHome() {
    closeDrawer(true);
    phoneScreen.classList.remove('is-searching', 'keyboard-hidden');
    state.secretAnnounced = false;
    if (searchInput) {
      searchInput.blur();
      searchInput.value = '';
    }
    if (clearSearch) clearSearch.hidden = true;
    state.query = '';
    renderResults();
    setWidgetPage(0);
    if (favRow) favRow.scrollTo({ left: 0, behavior: 'auto' });
    showToast(t('sim.homeToast'));
  }

  // ---------------------------------------------------------------------------------------
  // Event wiring
  // ---------------------------------------------------------------------------------------
  function initThemeAndPalette() {
    const savedTheme = readStorage('typeway-theme');
    const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    const initialTheme = THEMES.includes(savedTheme) ? savedTheme : (prefersDark ? 'dark' : 'light');
    const savedPalette = readStorage('typeway-palette');
    const initialPalette = PALETTES.includes(savedPalette) ? savedPalette : 'lavender';
    applyTheme(initialTheme, false);
    applyPalette(initialPalette, false);

    themeButtons.forEach(function (btn) {
      btn.addEventListener('click', function () { applyTheme(btn.dataset.themeChoice, true); });
    });
    paletteButtons.forEach(function (btn) {
      btn.addEventListener('click', function () { applyPalette(btn.dataset.paletteChoice, true); });
    });
  }

  function initLanguage() {
    const saved = readStorage('typeway-lang');
    const navLang = (navigator.language || 'en').toLowerCase();
    const initial = (saved === 'pl' || saved === 'en') ? saved : (navLang.indexOf('pl') === 0 ? 'pl' : 'en');
    langButtons.forEach(function (btn) {
      btn.addEventListener('click', function () { applyLanguage(btn.dataset.lang, true); });
    });
    state.lang = initial;
    applyLanguage(initial, false);
  }

  function initSimulator() {
    // Search input
    searchInput.addEventListener('input', function (event) {
      setQuery(event.target.value, { fromInput: true });
    });
    searchInput.addEventListener('keydown', function (event) {
      if (event.key === 'Enter') {
        event.preventDefault();
        launchTopResult();
      } else if (event.key === 'Escape') {
        event.preventDefault();
        setQuery('');
      }
    });
    clearSearch.addEventListener('click', function () {
      setQuery('');
      if (searchInput) searchInput.value = '';
    });
    azButton.addEventListener('click', function () { openDrawer(); });
    settingsButton.addEventListener('click', function () { showToast(t('sim.settingsToast')); });

    // Results click
    resultsList.addEventListener('click', function (event) {
      const card = event.target.closest('.result-card');
      if (!card) return;
      const index = Number(card.dataset.resultIndex);
      const item = state.results[index];
      if (item) launchItem(item, false);
    });

    // Web pills
    webPills.addEventListener('click', function (event) {
      const pill = event.target.closest('.web-pill');
      if (!pill) return;
      const names = { search: t('sim.webSearch'), maps: t('sim.webMaps'), store: t('sim.webStore') };
      showToast(t('sim.webPillToast', { name: names[pill.dataset.web] || '' }));
    });

    // Simulated keyboard clicks
    simKeyboard.addEventListener('click', function (event) {
      const key = event.target.closest('.kb-key');
      if (!key) return;
      if (key.dataset.decorative) {
        showToast(t('sim.keyboardHint'));
        return;
      }
      const action = key.dataset.action;
      if (action === 'enter') {
        launchTopResult();
        return;
      }
      let next = state.query;
      if (action === 'backspace') {
        next = Array.from(next).slice(0, -1).join('');
      } else if (action === 'space') {
        next += ' ';
      } else if (key.dataset.key != null) {
        next += key.dataset.key;
      } else {
        return;
      }
      setQuery(next, { fromKeyboard: true });
    });

    // Drawer close / open / app click
    drawerClose.addEventListener('click', function () { closeDrawer(true); });
    drawerLayer.addEventListener('click', function (event) {
      const appBtn = event.target.closest('.drawer-app');
      if (appBtn) {
        const app = getAppById(appBtn.dataset.appId);
        if (app) showToast(t('sim.appToast', { name: appLabel(app) }));
        return;
      }
      const letterBtn = event.target.closest('.az-letter');
      if (letterBtn) {
        const rect = letterBtn.getBoundingClientRect();
        selectRailLetter(letterBtn.dataset.letter, rect.top + rect.height / 2);
        window.setTimeout(hideLetterBubble, 500);
      }
    });

    // A–Z rail pointer scrubbing (instant on finger-down + drag)
    azRail.addEventListener('pointerdown', function (event) {
      if (event.button != null && event.button !== 0) return;
      event.preventDefault();
      handleRailPointer(event, 'down');
    });
    azRail.addEventListener('pointermove', function (event) {
      if (!state.railActive) return;
      event.preventDefault();
      handleRailPointer(event, 'move');
    });
    function endRail(event) {
      if (!state.railActive) return;
      handleRailPointer(event, 'up');
    }
    azRail.addEventListener('pointerup', endRail);
    azRail.addEventListener('pointercancel', endRail);
    azRail.addEventListener('lostpointercapture', function () { if (state.railActive) { state.railActive = false; hideLetterBubble(); } });

    // Favorites row: tap launch preview + mouse drag horizontal scroll
    favRow.addEventListener('click', function (event) {
      if (favRow.dataset.suppressClick === '1') {
        event.preventDefault();
        event.stopPropagation();
        return;
      }
      const item = event.target.closest('.fav-item');
      if (!item) return;
      const app = getAppById(item.dataset.appId);
      if (app) showToast(t('sim.appToast', { name: appLabel(app) }));
    });
    let favDrag = null;
    favRow.addEventListener('pointerdown', function (event) {
      if (event.pointerType === 'mouse' && event.button !== 0) return;
      favDrag = { x: event.clientX, scrollLeft: favRow.scrollLeft, moved: false, pointerId: event.pointerId };
    });
    favRow.addEventListener('pointermove', function (event) {
      if (!favDrag) return;
      const dx = event.clientX - favDrag.x;
      if (Math.abs(dx) > 4) {
        favDrag.moved = true;
        favRow.classList.add('dragging');
        if (event.pointerType === 'mouse') {
          try { favRow.setPointerCapture(favDrag.pointerId); } catch (e) { /* ignore */ }
          favRow.scrollLeft = favDrag.scrollLeft - dx;
        }
      }
    });
    function endFavDrag() {
      if (!favDrag) return;
      if (favDrag.moved) {
        favRow.dataset.suppressClick = '1';
        window.setTimeout(function () { delete favRow.dataset.suppressClick; }, 80);
      }
      favDrag = null;
      favRow.classList.remove('dragging');
    }
    favRow.addEventListener('pointerup', endFavDrag);
    favRow.addEventListener('pointercancel', endFavDrag);

    // Recent strip click
    recentStrip.addEventListener('click', function (event) {
      const item = event.target.closest('.strip-item');
      if (!item) return;
      const app = getAppById(item.dataset.appId);
      if (app) showToast(t('sim.appToast', { name: appLabel(app) }));
    });

    // Widget stack: dots + horizontal swipe
    widgetDots.addEventListener('click', function (event) {
      const dot = event.target.closest('.widget-dot');
      if (!dot) return;
      setWidgetPage(Number(dot.dataset.widgetPage));
    });
    let widgetDrag = null;
    widgetStack.addEventListener('pointerdown', function (event) {
      if (event.pointerType === 'mouse' && event.button !== 0) return;
      widgetDrag = { x: event.clientX, y: event.clientY, pointerId: event.pointerId };
    });
    widgetStack.addEventListener('pointerup', function (event) {
      if (!widgetDrag) return;
      const dx = event.clientX - widgetDrag.x;
      const dy = event.clientY - widgetDrag.y;
      widgetDrag = null;
      if (Math.abs(dx) > 28 && Math.abs(dx) > Math.abs(dy)) {
        setWidgetPage(state.widgetPage + (dx < 0 ? 1 : -1));
      }
    });
    widgetStack.addEventListener('pointercancel', function () { widgetDrag = null; });

    // Now Playing controls
    npToggle.addEventListener('click', function () {
      state.musicPlaying = !state.musicPlaying;
      updateNowPlayingUi();
      showToast(t(state.musicPlaying ? 'sim.playToast' : 'sim.pauseToast'));
    });
    npPrev.addEventListener('click', function () { showToast(t('sim.prevToast')); });
    npNext.addEventListener('click', function () { showToast(t('sim.nextToast')); });

    // Demo chips
    demoChips.addEventListener('click', function (event) {
      const chip = event.target.closest('.chip');
      if (!chip) return;
      if (state.drawerOpen) closeDrawer(true);
      phoneScreen.classList.remove('keyboard-hidden');
      setQuery(chip.dataset.query || '');
      if (searchInput) {
        searchInput.value = state.query;
      }
    });

    // Home gesture bar
    homeGesture.addEventListener('click', resetHome);

    // Initial simulator rendering
    renderFavorites();
    renderRecentStrip();
    renderDrawer();
    renderKeyboard();
    renderResults();
    updateNowPlayingUi();
    setWidgetPage(0);
  }

  // ---------------------------------------------------------------------------------------
  // Boot
  // ---------------------------------------------------------------------------------------
  initThemeAndPalette();
  initLanguage(); // also triggers clock, release meta, simulator renders
  initSimulator();
  updateClock();
  window.setInterval(updateClock, 30000);
  fetchLatestRelease();
})();
