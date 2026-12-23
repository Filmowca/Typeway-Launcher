# Typeway Launcher Privacy Policy / Polityka prywatności Typeway Launcher

**Effective date:** December 23, 2026 · **Data ważności:** 23 grudnia 2026

Live version / Wersja online: <https://filmowca.github.io/typeway-launcher/privacy.html>

---

## English

### Summary

**Typeway Launcher is a 100% local-only, privacy-first Android launcher.** It has **no analytics,
no ads, no tracking SDKs, no user accounts, no cloud sync, and no remote configuration.** Typeway
does **not collect, transmit, sell, rent or share personal data**. There is no developer-operated
server or database for Typeway user data.

- **No personal data collected:** Typeway does not collect names, email addresses, phone numbers,
  contacts, calendar contents, files, precise location, advertising IDs or device identifiers on
  any server.
- **Local-only processing:** Settings, favorites/folders, local launch usage/frecency, custom
  aliases, hidden apps, widget slots, weather cache and support-reminder state are stored only in
  the app's private on-device storage (Jetpack Preferences DataStore + local JSON). Contacts and
  local-file search indexes are kept in memory only and are never written to disk by Typeway.
- **No accounts:** Typeway has no sign-in, no cloud profile and no synchronization.
- **No ads or trackers:** No advertising networks, analytics libraries, crash-reporting SDKs,
  trackers or Google Play Services are included.
- **No selling of data:** Typeway does not sell, trade or share any personal data.

### Optional permissions and how they work

Typeway never requests a sensitive permission at app startup. Every optional permission is
explained in Settings and requested only when you enable the matching feature. If you deny or
revoke a permission, the related feature gracefully stops working and the rest of the launcher
continues normally.

| Permission / component | When it is used | What it does (and does not do) |
| --- | --- | --- |
| `QUERY_ALL_PACKAGES` | Required for core launcher functionality | Lists installed launchable apps, labels/icons, app shortcuts and installed icon packs so they can appear in search, favorites, folders and the A–Z drawer, and launches the app you choose. This data stays on your device and is never uploaded. |
| `INTERNET` | Only when you use an online feature | Used by **Open-Meteo** and **MET Norway** weather (when you enable one of those weather modes) and manual Open-Meteo city search. In the **GitHub edition**, it is also used only when you tap **Check for updates** / **Download & install update** to contact GitHub Releases. In the **Galaxy Store edition**, the in-app GitHub updater is disabled and hidden; weather requests still happen only if you enable an online weather mode. No ads, analytics or tracking endpoints are contacted. |
| `REQUEST_INSTALL_PACKAGES` | **GitHub edition only**, opt-in via Android's “Install unknown apps” screen | Allows the GitHub edition's optional in-app updater to hand a user-downloaded signed update APK to Android's package installer, and only after you tap Download & install. This permission is **not declared** in the Samsung Galaxy Store edition, and updates there are delivered through the Galaxy Store. |
| `READ_CALENDAR` | Opt-in only (Calendar events in At a Glance) | Reads local calendar events occurring in the next 48 hours so Typeway can show the next 1–2 events. Events are processed locally on the device and are not uploaded or saved by Typeway. Requested only when you enable calendar events in Settings. |
| `READ_CONTACTS` | Opt-in only (Contacts search) | Searches contacts locally by name and phone digits when you type a query, so Typeway can show matching contacts with Call / SMS / WhatsApp actions. Contacts are cached in memory only, never persisted by Typeway and never uploaded. Requested only when you enable Contacts search in Settings. |
| Local files via Android SAF, or `MANAGE_EXTERNAL_STORAGE` / `READ_EXTERNAL_STORAGE` (Android 8–12, maxSdk 32) | Opt-in only (Local Files search) | **Selected folders** mode uses Android's Storage Access Framework (`OpenDocumentTree`) and needs no broad storage permission. **All local files** mode is available only when you explicitly choose it and grant system access; Typeway indexes up to 4 directory levels / 3,000 files in memory, skips hidden dot-folders and `Android/`, and opens files with the viewer app you choose. File names/indexes are never uploaded. |
| `ACCESS_COARSE_LOCATION` | Opt-in only (automatic weather location) | Reads coarse device location only when you select automatic weather location, and sends only approximate coordinates to your chosen weather provider (Open-Meteo or MET Norway) to fetch local weather. Manual city search requires no location permission. Typeway never collects background, precise or continuous location. |
| `USE_BIOMETRIC` | Normal install-time permission; protection is off by default | Used only for the optional hidden-apps unlock, which delegates authentication to Android's framework `BiometricPrompt` / device credential screen. Typeway never receives or stores biometric templates; authentication happens inside Android's system UI. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (Notification Access) | Opt-in via Android system settings | Guards `TypewayNotificationListenerService`. It does not read or store notification content. The user-granted Notification Access is used for notification status / dots and for locally displaying the active media session's **Now Playing** state (title, artist, app label, album artwork downsampled on-device, playback status and progress) with prev/play-pause/next controls via Android's `MediaSessionManager`. Nothing is uploaded or saved outside the app's local state. |
| `BIND_ACCESSIBILITY_SERVICE` (Accessibility) | Strictly optional, **off by default**, enabled only by the user in Android settings | Guards `TypewayAccessibilityService`, declared with `canRetrieveWindowContent="false"`. It is used **solely** for manual gestures you enable: swipe-down notification-shade expansion and double-tap screen lock (`GLOBAL_ACTION_NOTIFICATIONS` / `GLOBAL_ACTION_LOCK_SCREEN`). It performs **zero screen reading**, does not inspect window content, and stores no data. If disabled, the launcher works normally with its reflection/fallback behavior. |

**No camera permission:** The flashlight quick action toggles the torch using Android's
`CameraManager.setTorchMode()` — Typeway declares no `CAMERA` permission.

**App widgets and media:** Native Android widgets are hosted locally via `AppWidgetHost`; widget
providers run inside your device according to their own privacy practices. Media metadata used
for the Now Playing card is read locally from the active media session through the Notification
Access you grant and is never sent anywhere.

### Backups, exports and data deletion

- **Backup & Restore** is fully user-initiated via Android's Storage Access Framework
  (`CreateDocument` / `OpenDocument`). The exported JSON file is written only to the location you
  choose and contains your Typeway configuration, favorites/folders, aliases/hidden apps,
  optional usage statistics and support-reminder settings. Device-bound widget IDs are not
  exported.
- Android cloud backup is disabled (`android:allowBackup="false"`).
- Typeway does not hold any server-side account or data to delete. To remove local Typeway data,
  clear the app's storage in Android Settings or uninstall the app; you can also clear local
  usage history from Settings or overwrite your backups as you wish.

### Third-party services you may choose to contact

- **Open-Meteo** — weather data and city geocoding, only when you enable Open-Meteo weather or
  search for a city. City search queries and approximate weather coordinates are sent directly
  from your device to Open-Meteo; no Typeway account/identifier is included.
- **MET Norway (api.met.no)** — weather data only when you choose the MET Norway mode; requests
  include a Typeway User-Agent as required by their terms.
- **GitHub** — in the GitHub edition, only when you tap Check for updates / open the release page
  or a support/GitHub link. GitHub's own privacy policy applies to those requests.

Typeway does not embed advertising, analytics, tracking or crash-reporting SDKs.

### Children and changes

Typeway does not knowingly collect personal data from anyone, including children. If this policy
changes, the updated version will be published in the repository and at the live Privacy Policy
URL above with a new effective date. Material changes will also be noted in the project
changelog.

### Contact

Questions about this Privacy Policy or Typeway's privacy practices? Please contact the developer
via GitHub Issues:

**<https://github.com/Filmowca/typeway-launcher/issues>**

No personal email address is published here.

---

## Polski

### Podsumowanie

**Typeway Launcher to w 100% lokalny, dbający o prywatność launcher Androida.** Nie zawiera
**żadnej analityki, reklam, SDK śledzących, kont użytkowników, synchronizacji w chmurze ani
zdalnej konfiguracji.** Typeway **nie zbiera, nie przesyła, nie sprzedaje, nie wynajmuje ani nie
udostępnia danych osobowych**. Nie istnieje serwer ani baza danych prowadzona przez twórcę dla
danych użytkowników Typeway.

- **Brak zbierania danych osobowych:** Typeway nie zbiera imion, adresów e-mail, numerów
  telefonów, kontaktów, treści kalendarza, plików, dokładnej lokalizacji, identyfikatorów
  reklamowych ani identyfikatorów urządzenia na żadnym serwerze.
- **Przetwarzanie wyłącznie lokalnie:** Ustawienia, ulubione/foldery, lokalna frekwencja i
  historia użycia, własne aliasy, ukryte aplikacje, sloty widżetów, cache pogody i stan
  przypomnień o wsparciu są przechowywane tylko w prywatnej pamięci aplikacji na urządzeniu
  (Jetpack Preferences DataStore + lokalny JSON). Kontakty i indeksy plików lokalnych istnieją
  wyłącznie w pamięci i nigdy nie są zapisywane przez Typeway na dysku.
- **Brak kont:** Typeway nie ma logowania, profilu w chmurze ani synchronizacji.
- **Brak reklam i trackerów:** Projekt nie zawiera sieci reklamowych, bibliotek analitycznych,
  SDK raportowania awarii, trackerów ani Google Play Services.
- **Brak sprzedaży danych:** Typeway nie sprzedaje, nie handluje ani nie udostępnia danych
  osobowych.

### Opcjonalne uprawnienia i sposób ich działania

Typeway nigdy nie prosi o wrażliwe uprawnienia przy starcie aplikacji. Każde opcjonalne
uprawnienie jest opisane w Ustawieniach i proszone dopiero wtedy, gdy włączysz pasującą funkcję.
Jeśli odmówisz lub cofniesz uprawnienie, powiązana funkcja przestanie działać w sposób
bezpieczny, a pozostała część launchera działa normalnie.

| Uprawnienie / komponent | Kiedy jest używane | Co robi (i czego nie robi) |
| --- | --- | --- |
| `QUERY_ALL_PACKAGES` | Wymagane do podstawowego działania launchera | Listuje zainstalowane aplikacje, ich nazwy/ikony, skróty aplikacji oraz zainstalowane paczki ikon, aby mogły pojawiać się w wyszukiwaniu, ulubionych, folderach i liście A–Z, oraz uruchamia wybraną aplikację. Dane zostają na urządzeniu i nigdy nie są wysyłane. |
| `INTERNET` | Tylko gdy korzystasz z funkcji online | Używane przez pogodę **Open-Meteo** i **MET Norway** (po włączeniu jednego z tych trybów pogody) oraz ręczne wyszukiwanie miast Open-Meteo. W **wydaniu GitHub** jest też używane wyłącznie po dotknięciu **Sprawdź aktualizacje** / **Pobierz i zainstaluj aktualizację**, aby połączyć się z GitHub Releases. W **wydaniu Galaxy Store** wbudowany aktualizator GitHuba jest wyłączony i ukryty; zapytania pogodowe nadal występują tylko po włączeniu trybu pogody online. Nie są kontaktowane żadne endpointy reklamowe, analityczne ani śledzące. |
| `REQUEST_INSTALL_PACKAGES` | **Tylko wydanie GitHub**, opcjonalnie przez systemowy ekran „Instaluj nieznane aplikacje” | Pozwala opcjonalnemu aktualizatorowi wydania GitHub przekazać pobrany przez użytkownika podpisany APK aktualizacji do systemowego instalatora Androida — wyłącznie po dotknięciu Pobierz i zainstaluj. To uprawnienie **nie jest deklarowane** w wydaniu Samsung Galaxy Store, gdzie aktualizacje dostarcza Galaxy Store. |
| `READ_CALENDAR` | Tylko opcjonalnie (wydarzenia w At a Glance) | Odczytuje lokalne wydarzenia kalendarza z najbliższych 48 godzin, aby pokazać 1–2 następne wydarzenia. Wydarzenia są przetwarzane lokalnie na urządzeniu i nie są wysyłane ani zapisywane przez Typeway. Proszone tylko po włączeniu wydarzeń kalendarza w Ustawieniach. |
| `READ_CONTACTS` | Tylko opcjonalnie (wyszukiwanie kontaktów) | Wyszukuje lokalnie kontakty po nazwie i cyfrach numeru podczas wpisywania zapytania, aby pokazać pasujące kontakty z akcjami Zadzwoń / SMS / WhatsApp. Kontakty są buforowane wyłącznie w pamięci, nigdy nie są zapisywane przez Typeway ani wysyłane. Proszone tylko po włączeniu wyszukiwania kontaktów w Ustawieniach. |
| Pliki lokalne przez Android SAF lub `MANAGE_EXTERNAL_STORAGE` / `READ_EXTERNAL_STORAGE` (Android 8–12, maxSdk 32) | Tylko opcjonalnie (wyszukiwanie plików lokalnych) | Tryb **Wybrane foldery** korzysta z Storage Access Framework Androida (`OpenDocumentTree`) i nie wymaga szerokiego uprawnienia do pamięci. Tryb **Wszystkie pliki lokalne** jest dostępny tylko po jego wybraniu i przyznaniu dostępu systemowego; Typeway indeksuje w pamięci maks. 4 poziomy katalogów / 3000 plików, pomija ukryte foldery z kropką i `Android/`, a pliki otwiera w wybranej aplikacji. Nazwy plików i indeksy nigdy nie są wysyłane. |
| `ACCESS_COARSE_LOCATION` | Tylko opcjonalnie (automatyczna lokalizacja pogody) | Odczytuje przybliżoną lokalizację urządzenia tylko po wybraniu automatycznej lokalizacji pogody i wysyła wyłącznie przybliżone współrzędne do wybranego dostawcy pogody (Open-Meteo lub MET Norway), aby pobrać lokalną pogodę. Ręczne wyszukiwanie miasta nie wymaga lokalizacji. Typeway nigdy nie zbiera lokalizacji w tle, dokładnej ani ciągłej. |
| `USE_BIOMETRIC` | Normalne uprawnienie przy instalacji; ochrona domyślnie wyłączona | Używane tylko do opcjonalnego odblokowania ukrytych aplikacji, które przekazuje uwierzytelnianie do systemowego okna Android `BiometricPrompt` / blokady urządzenia. Typeway nigdy nie otrzymuje ani nie przechowuje szablonów biometrycznych; uwierzytelnianie odbywa się w systemowym interfejsie Androida. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (Dostęp do powiadomień) | Opcjonalnie w systemowych ustawieniach Androida | Chroni `TypewayNotificationListenerService`. Nie odczytuje ani nie zapisuje treści powiadomień. Przyznany przez użytkownika Dostęp do powiadomień jest używany do statusu/kropek powiadomień oraz do lokalnego wyświetlania stanu aktywnej sesji multimedialnej **Teraz odtwarzane** (tytuł, wykonawca, nazwa aplikacji, okładka zmniejszana na urządzeniu, stan odtwarzania i postęp) z przyciskami poprzedni/odtwarzaj-pauzuj/następny przez `MediaSessionManager`. Nic nie jest wysyłane ani zapisywane poza lokalnym stanem aplikacji. |
| `BIND_ACCESSIBILITY_SERVICE` (Ułatwienia dostępu) | Wyłącznie opcjonalne, **domyślnie wyłączone**, włączane tylko przez użytkownika w ustawieniach Androida | Chroni `TypewayAccessibilityService` zadeklarowany z `canRetrieveWindowContent="false"`. Służy **wyłącznie** do ręcznych gestów włączonych przez użytkownika: rozwijania panelu powiadomień gestem w dół i blokowania ekranu podwójnym dotknięciem (`GLOBAL_ACTION_NOTIFICATIONS` / `GLOBAL_ACTION_LOCK_SCREEN`). Nie odczytuje ekranu, nie sprawdza zawartości okien i nie zapisuje żadnych danych. Po wyłączeniu launcher działa normalnie dzięki mechanizmom zapasowym. |

**Brak uprawnienia do kamery:** Szybka akcja latarki przełącza latarkę przez
`CameraManager.setTorchMode()` — Typeway nie deklaruje uprawnienia `CAMERA`.

**Widżety i multimedia:** Natywne widżety Androida są hostowane lokalnie przez `AppWidgetHost`;
dostawcy widżetów działają na Twoim urządzeniu zgodnie z własnymi zasadami prywatności. Metadane
multimediów dla karty Teraz odtwarzane są odczytywane lokalnie z aktywnej sesji medialnej przez
przyznany Dostęp do powiadomień i nigdy nie są nigdzie wysyłane.

### Kopie zapasowe, eksport i usuwanie danych

- **Kopia zapasowa i przywracanie** są w pełni inicjowane przez użytkownika przez Storage Access
  Framework Androida (`CreateDocument` / `OpenDocument`). Wyeksportowany plik JSON jest zapisywany
  tylko w wybranej przez Ciebie lokalizacji i zawiera konfigurację Typeway, ulubione/foldery,
  aliasy/ukryte aplikacje, opcjonalne statystyki użycia oraz ustawienia przypomnień o wsparciu.
  Identyfikatory widżetów powiązane z urządzeniem nie są eksportowane.
- Kopia w chmurze Androida jest wyłączona (`android:allowBackup="false"`).
- Typeway nie przechowuje żadnych danych ani kont po stronie serwera, więc nie ma czego usuwać
  zdalnie. Aby usunąć lokalne dane Typeway, wyczyść pamięć aplikacji w ustawieniach Androida lub
  odinstaluj aplikację; historię użycia możesz też wyczyścić w Ustawieniach, a kopie zapasowe
  nadpisać lub usunąć według uznania.

### Usługi zewnętrzne, z którymi możesz się połączyć

- **Open-Meteo** — dane pogodowe i geokodowanie miast tylko po włączeniu pogody Open-Meteo lub
  wyszukaniu miasta. Zapytania wyszukiwania miast i przybliżone współrzędne pogody są wysyłane
  bezpośrednio z urządzenia do Open-Meteo; nie zawierają konta ani identyfikatora Typeway.
- **MET Norway (api.met.no)** — dane pogodowe tylko po wybraniu trybu MET Norway; zapytania
  zawierają User-Agent Typeway zgodnie z ich zasadami.
- **GitHub** — w wydaniu GitHub tylko po dotknięciu Sprawdź aktualizacje / otwarciu strony
  wydania lub linku wsparcia/GitHuba. Do tych zapytań mają zastosowanie zasady prywatności GitHuba.

Typeway nie osadza żadnych SDK reklamowych, analitycznych, śledzących ani raportujących awarie.

### Dzieci i zmiany

Typeway nie zbiera świadomie danych osobowych od nikogo, w tym od dzieci. Jeśli niniejsza
polityka ulegnie zmianie, zaktualizowana wersja zostanie opublikowana w repozytorium oraz pod
powyższym adresem strony Polityki prywatności z nową datą wejścia w życie. Istotne zmiany będą
również opisane w changelogu projektu.

### Kontakt

Pytania dotyczące niniejszej Polityki prywatności lub praktyk prywatności Typeway? Skontaktuj się
z twórcą przez GitHub Issues:

**<https://github.com/Filmowca/typeway-launcher/issues>**

Nie publikujemy tutaj żadnego prywatnego adresu e-mail.
