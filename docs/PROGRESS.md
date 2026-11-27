# Progress

Update this file at the end of every phase (see the end-of-phase protocol in CLAUDE.md).

**Current phase:** 2 (next)

| Phase | Status | Date |
|-------|--------|------|
| 0 Setup & decisions | ✅ done | 2026-11-27 |
| 1 Skeleton & game sync | ✅ done | 2026-11-27 |
| 2 Play one game | ⬜ not started | |
| 3 Launcher | ⬜ not started | |
| 4 Offline & device features | ⬜ not started | |
| 5 Special games | ⬜ not started | |
| 6 Polish & release | ⬜ not started | |

## Phase log

<!-- For each completed phase add:
### Phase N: <title> (YYYY-MM-DD)
- Built: ...
- Key files: ...
- Problems & fixes: ...
- Notes for next phase: ...
-->

### Phase 0: Setup & decisions (2026-11-27)
- Built: no app code. Toolchain verified, phone connected, decisions recorded, git initialised.
- Toolchain:
  | Tool | Status |
  |------|--------|
  | Android Studio | `/Applications/Android Studio.app` |
  | JBR (JAVA_HOME) | OpenJDK 25.0.4, `/Applications/Android Studio.app/Contents/jbr/Contents/Home` |
  | Android SDK | `~/Library/Android/sdk` (ANDROID_HOME already set in `~/.zshrc`, along with PATH for JBR, platform-tools and cmdline-tools) |
  | platform-tools / adb | 37.0.3 |
  | cmdline-tools | latest (23.0.0), installed by the owner via the Android Studio SDK Manager |
  | build-tools | 36.0.0, 37.0.0 (latest stable) |
  | platforms | android-37.0, 37.1, 37.2 (latest stable; 37.2-betas and canaries skipped) |
  | Homebrew / git / Node | 7.0.15 / 2.54.0 / Node 26.13.1 (installed with brew), npm 11.20.0 |
- Device: SM-G781B (S20 FE 5G), Android 13 / API 33, WebView 157, 1080x2400 @ 480 dpi,
  arm64-v8a, serial <serial>. USB debugging was already authorised. See `docs/DEVICE.md`.
- Decisions: the owner chose **use all defaults** (see `docs/DECISIONS.md`).
- Key files: `.gitignore`, `README.md`, `LICENSE-goofyfish` (fetched verbatim from upstream `main`).
- Problems & fixes: `sdkmanager` is now a deprecated wrapper around the new "Android CLI"
  (`cmdline-tools/latest/bin/android sdk ...`). It still works but prints a warning, and package
  ids in `--list` output use `/` (e.g. `build-tools/37.0.0`). Installing with the `;` form works.
  No license prompt came up when installing packages (licenses had already been accepted).
- Notes for next phase: `compileSdk`/`targetSdk` should be the latest stable platform (android-37.2
  is installed, so check what AGP supports). The phone is API 33, so `minSdk 26` is fine.
  Check the latest stable AGP/Kotlin/Gradle versions online; don't guess them.

### Phase 1: Skeleton & game sync (2026-11-27)
- Built: hand-written Gradle project (single `app` module) that builds and installs a placeholder
  Compose launcher showing "GoofyFish: 19 games bundled" on the S20 FE (screenshot checked), plus the
  upstream sync script.
- Versions (checked on Google Maven / Maven Central / services.gradle.org on 2026-11-27, all latest stable):
  Gradle 9.9.2 (wrapper), AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.11.01, activity-compose 1.13.0,
  core-ktx 1.19.1, webkit 1.18.0, kotlinx-serialization-json 1.13.0.
  compileSdk 37.2 (`compileSdk { version = release(37) { minorApiLevel = 2 } }`), targetSdk 37, minSdk 26.
- Key files: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`,
  `gradlew` + `gradle/wrapper/*`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`,
  `app/src/main/java/com/vikasdeswal/goofyfish/{MainActivity,GameActivity,Games}.kt`,
  `scripts/sync-games.sh`, `scripts/gen-games-json.mjs`, `scripts/excluded-games.txt`.
  Generated (and committed, so the app builds without running the sync): `app/src/main/assets/{games.json,
  upstream.json,games/*.html,thumbs/*.webp}` (2.9 MB).
- Problems & fixes:
  - **AGP 9 has Kotlin built in**: don't apply `org.jetbrains.kotlin.android` in the module. It's
    declared `apply false` in the root only to pin the Kotlin version; the module applies just the
    compose and serialization Kotlin plugins.
  - Compose 1.13 (BOM 2026.11.01) requires compileSdk ≥ 37.1; `compileSdk = 37` fails the AAR metadata
    check. Fixed with the minor-API-level syntax above (37.2).
  - Only JDK 25 (JBR) is installed, so there's no `jvmToolchain(17)` (that would need a JDK 17 download).
    Instead `compileOptions` and Kotlin `jvmTarget` are set to 17, and Gradle runs on JBR 25.
    Set `JAVA_HOME` to the JBR before running `./gradlew` (already in `~/.zshrc`).
  - Node prints an ExperimentalWarning for `stripTypeScriptTypes`; silenced with `--disable-warning`.
  - The phase file expected 18 games, but 20 upstream minus hidden Boxline is **19** (Mirror and Type
    Fight are included per DECISIONS.md). 19 is correct.
- Notes for next phase:
  - `Games.load(context)` parses `assets/games.json` into `List<Game>` (slug, name, tagline,
    description, controls, needs, addedAt). Reuse it.
  - `GameActivity` is an empty `ComponentActivity`, declared non-exported, portrait, with configChanges.
    Because it isn't exported, `adb shell am start -n …/.GameActivity` is refused (SecurityException,
    checked). The DEVICE.md shortcut needs a way in: e.g. have `MainActivity` forward an `--es slug x`
    extra to `GameActivity`, then use `adb shell am start -n com.vikasdeswal.goofyfish/.MainActivity --es slug chopping`.
  - assets are `noCompress` for html/webp/json (helps `WebViewAssetLoader` stream them).
  - Status-bar icons are light on the placeholder's light background (edge-to-edge with the phone in
    dark mode). Cosmetic; handle with the real theme in Phase 3.
