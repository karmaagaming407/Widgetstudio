# Test report

**Honest summary: no build, install or runtime test has been performed.** The authoring sandbox had JDK 21 only — no Android SDK,
no Gradle, no network, no device/emulator. Nothing below is claimed as passed unless stated.

## Performed (static checks only)
| Check | Result |
|---|---|
| Bracket/brace/paren balance in all 17 Kotlin files | pass |
| All XML (manifest, provider infos, layout, themes, drawables) well-formed | pass |
| Every `@string/@color/@drawable/@xml/@layout/@style/@mipmap` reference resolves to a resource | pass |
| Every class named in the manifest exists in the source | pass |
| `when` over `ElType` is exhaustive in renderer and default-element factory | pass (manual review) |

## v1.1 changes (plus-button flow, template system, editor) — also NOT compiled or run
Static checks re-run after the changes: brackets balanced, XML valid, no references to removed code. Nothing else verified.

## NOT performed — please run on your phone
Mark each after you test. Build first: `./gradlew assembleDebug` (expect possible compile fixes).

| # | Test | Status |
|---|---|---|
| 1 | Project compiles; both APKs are produced (`Easy-Widget-Debug.apk`, `Easy-Widget-Release.apk`) | not run |
| 2 | APK installs on Redmi Note 17 5G (HyperOS) | not run |
| 3 | All 7 widget sizes (incl. Compact 2×1, Tall 1×2) appear in the widget picker | not run |
| 4 | Add widget → design chooser → widget renders | not run |
| 5 | Add 3+ widgets with different designs; each independent | not run |
| 6 | Resize widget → layout switches (Small/Medium/Wide/Large) | not run |
| 7 | Rotate phone → widget re-renders | not run |
| 8 | Edit design in app → home screen widget updates after Save | not run |
| 9 | Remove a widget; remaining widgets unaffected; binding cleaned | not run |
| 10 | Delete a design used by a widget → placeholder shown | not run |
| 11 | Kill app / restart app → designs and widgets persist | not run |
| 12 | Reboot phone → widgets still show; clock keeps updating | not run |
| 13 | Missing background image (delete file / fresh install restore) → gradient fallback | not run |
| 14 | Weather offline → last cached data or "No weather data", no crash | not run |
| 15 | Weather location search + °C/°F | not run |
| 16 | Gallery image as background; zoom/position/brightness/overlay | not run |
| 17 | Calendar events element with and without permission | not run |
| 18 | Quick note: tap note widget, edit, save, widget updates | not run |
| 19 | "Add to home screen" pin flow on HyperOS launcher | not run |
| 20 | Clock accuracy with battery saver on/off, Autostart on/off | not run |
| 21 | Light / dark / AMOLED themes and accent change | not run |
| 22 | + button creates a widget, size picker, preview, Save → launcher placement dialog | not run |
| 23 | Placement on HyperOS: pin dialog appears (needs "Home screen shortcuts" permission) or fallback dialog is shown | not run |
| 24 | Placed pinned widget shows the saved design (PinResultReceiver / ConfigureActivity pending hand-over) | not run |
| 25 | Template detail → Add to Home Screen for each size | not run |
| 26 | All 28 templates render without clipping at 2×2, 4×1, 4×2, 4×4 | not run |
| 27 | Photo background covers whole widget at every size; drag-to-reposition; zoom | not run |
| 28 | Drag to move, corner dot to resize, + Photo element, "Use as background" | not run |
| 29 | JVM unit tests (`ModelsTest`: size classes, JSON round trip, template sanity) written but never executed | not run |
| 30 | Delete a design that a widget uses → widget shows placeholder; tapping it opens the chooser for that widget | not run |
| 31 | + button: add photo → covers the full widget at 2×2, 4×1, 4×2, 4×4 with corner radius 0 (no gaps at corners/edges) | not run |
| 32 | Templates list: Add button places the widget (launcher confirmation) and it shows the template | not run |
