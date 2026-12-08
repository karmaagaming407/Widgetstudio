# Widget Studio

Create your own **real Android home screen widgets** (AppWidget system): clocks, calendars, weather (Open-Meteo, no API key),
battery, notes, device info and custom combinations, with a visual editor, template library, image backgrounds and a theme editor.
No ads, no account, no tracking. Permissions: `INTERNET` (weather), `RECEIVE_BOOT_COMPLETED` (re-arm refresh after reboot),
`READ_CALENDAR` (optional, asked only if you add "Upcoming events").

> **Status:** the source was written and statically checked (bracket balance, XML validity, resource references) but
> **has not been compiled or run on a device** — the authoring environment had no Android SDK, Gradle or network.
> Expect to fix a few compile errors on the first build. See `TEST_REPORT.md`.

## How it works
- Seven launcher entries: Small 2×2, Compact 2×1, Tall 1×2, Medium 4×2, Wide 4×1, Large 4×4, Extra large (flexible). All resizable.
- A widget is rendered to a bitmap at the *actual* size the launcher reports; the layout (Small/Compact/Medium/Wide/Large) is chosen from
  that size, element positions are fractions, and text shrinks to fit. The same renderer powers the editor preview.
- Each placed widget stores its own binding (appWidgetId → design) in DataStore, so several widgets work independently and survive
  app restarts and reboots. Editing a design in the app updates every widget that uses it.
- Refresh: one inexact, non-waking alarm (every minute only while a clock is on screen, 15 min for battery/calendar) + the system's
  30-minute update period. Weather is cached on disk and falls back to the last data offline.

## Build (pick one)
**A) Android Studio** — open this folder, let it sync (it uses Gradle 8.9 / AGP 8.7.3, JDK 17), then *Build > Build APK(s)*.
**B) Command line** (JDK 17 + Android SDK with platform 35 and build-tools):
```
gradle wrapper --gradle-version 8.9      # once; creates gradlew
./gradlew assembleDebug assembleRelease
```
Output: `release/Widget-Studio.apk` (copied automatically) and `app/build/outputs/apk/debug/app-debug.apk`.
**C) GitHub Actions** — push this folder to a GitHub repo; `.github/workflows/build.yml` builds both APKs and uploads them as the
artifact *Widget-Studio-APKs*.

### Signing
Without setup the release APK is signed with the local Android **debug** key — fine for installing on your own phone, not for Play Store.
For your own key: `keytool -genkeypair -v -keystore my-release-key.jks -alias widgetstudio -keyalg RSA -keysize 2048 -validity 10000`,
copy `keystore.properties.example` to `keystore.properties` and fill it in. Never commit the keystore (both are git-ignored).
For CI add secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## Install on the Redmi Note 17 5G (HyperOS)
1. Copy the APK to the phone, open it, allow "Install unknown apps" for your file manager/browser if asked.
2. Long-press the home screen → *Widgets* → *Widget Studio*, drag one out, pick a design. Or use *Add to home screen* on a widget card
   (needs the "Home screen shortcuts" permission in Settings > Apps > Widget Studio > Permissions on HyperOS).
3. For reliable minute-by-minute clocks: Settings > Apps > Widget Studio > Battery saver = *No restrictions*, and enable *Autostart*.

## Known limitations
- Widgets are images drawn by the app, so text isn't selectable and the "seconds" option is a snapshot refreshed ~once a minute
  (Android doesn't let widgets tick every second). Refreshes can be delayed in deep Doze or by aggressive HyperOS battery rules.
- Tapping a widget opens the editor (or the quick-note dialog for note widgets); there are no in-widget buttons.
- English-only UI strings; date formats follow the system locale.
- Calendar "Upcoming events" needs the optional calendar permission; all-day events use device time zone approximations.
