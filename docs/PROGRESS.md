# Progress

Update this file at the end of every phase (see the end-of-phase protocol in CLAUDE.md).

**Current phase:** all done (v1.0.0). For later updates see `docs/UPDATING.md`.

| Phase | Status | Date |
|-------|--------|------|
| 0 Setup & decisions | ✅ done | 2026-11-27 |
| 1 Skeleton & game sync | ✅ done | 2026-11-27 |
| 2 Play one game | ✅ done | 2026-11-27 |
| 3 Launcher | ✅ done | 2026-11-27 |
| 4 Offline & device features | ✅ done | 2026-11-27 |
| 5 Special games | ✅ done | 2026-11-27 |
| 6 Polish & release | ✅ done | 2026-11-27 |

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

### Phase 2: Play one game (2026-11-27)
- Built: `GameActivity` plays any bundled game full-screen in a plain WebView served by
  `WebViewAssetLoader` (`https://appassets.androidplatform.net/assets/games/<slug>.html`). Immersive
  (bars hidden, swipe shows them transiently, re-hidden on focus), draws into the punch-hole
  (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`), keeps the screen on, white background. Back finishes.
  The placeholder launcher has a "Play Timber" button.
- Key files: `app/src/main/java/com/vikasdeswal/goofyfish/GameActivity.kt` (also holds `RequestHandler`,
  `AssetLoaderHandler`, `GameWebViewClient`, `ConsoleLoggingChromeClient`), `MainActivity.kt`.
- Verified on the S20 FE:
  - Owner played Timber, Ten Balls (hold) and Picnic Panic (swipe): input, sound, layout and smoothness all good.
  - Viewport is the whole screen: 360×800 CSS px at DPR 3. `useWideViewPort`/`loadWithOverviewMode` weren't needed.
  - Home → the WebView's AAudio player is released (checked with `dumpsys audio`); `visibilitychange` fires
    `hidden`/`visible` (checked with a test listener). Owner confirmed sound stops and resumes.
  - Timber best score (`localStorage` key `keepchopping.life`) survived `am force-stop`.
  - No JS console errors/warnings for chopping, hoops or slicing. The phone was online, so Google Fonts
    loaded; offline font failures are still expected until Phase 4.
- Problems & fixes / quirks:
  - Every game has an "← all games" link with `href="/"` `target="_top"`. Inside the app that would load a
    404 page, so `GameWebViewClient.shouldOverrideUrlLoading` treats any same-origin navigation outside
    `/assets/games/` as "leave game" and finishes the activity (same as Back). External links open in the
    system browser. Phase 3's launcher needs nothing extra for this.
  - No game listens for `visibilitychange` itself; pausing works because `webView.onPause()` + `pauseTimers()`
    hide the page and Chromium suspends audio output. No JS injection was needed.
  - `adb shell am start -n …/.MainActivity --es slug x` while the app is already running only brings the task
    forward (the slug is ignored). Use `am start -S …` (force-stop first). DEVICE.md updated.
  - Handy for later phases: the WebView DevTools socket can be scripted from the Mac with
    `adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>` and a small Node script calling
    `Runtime.evaluate` (read localStorage, fonts, element positions for `adb shell input tap`). See DEVICE.md.
- Notes for next phase:
  - Open a game with `Intent(ctx, GameActivity::class.java).putExtra(GameActivity.EXTRA_SLUG, slug)`. The slug
    must match `[a-z0-9-]+` or the activity just finishes.
  - Phase 4 adds its `OfflineInterceptor` as another `RequestHandler` in the `handlers` list passed to
    `GameWebViewClient` in `GameActivity.createWebView` (handlers are tried in order; first non-null wins).
  - Remove the temporary "Play Timber" button when the real grid replaces the placeholder (keep the slug
    forwarding in MainActivity for adb).

### Phase 3: Launcher (2026-11-27)
- Built: the real Compose launcher. A yellow (`#fde68a`) top bar with the upstream logo, "GoofyFish" in Balsamiq Sans
  and an About action, then a 2-column `LazyVerticalGrid` of 19 rounded white cards on off-white. Each card has
  the thumbnail (640x575 aspect), name, a 2-line tagline, a control pill (👆 Tap / ✊ Hold / 👉 Swipe / …) and a
  needs pill (📷 Camera, ⌨️ Keyboard). Press = ripple + 0.96 scale. The About screen shows the logo, app version, credit
  "Games by Kamran Ahmed · goofyfish.com · MIT License", repo and commit links (they open the browser),
  the upstream commit/date from `upstream.json` and the full MIT text (reflowed into paragraphs). Back closes About.
  The Phase 2 Timber button is gone, and the adb slug forwarding is kept. The owner approved the look as-is.
- Key files: `GameRepository.kt` (replaces `Games.kt`: games.json, `UpstreamInfo`, license text, `LruCache`d
  thumbnails/logo via `BitmapFactory`; singleton `GameRepository.get(ctx)`), `ui/Theme.kt` (`GoofyTheme`, colours,
  `Balsamiq` FontFamily), `ui/LauncherScreen.kt` (grid, cards, `AssetImage` that decodes on `Dispatchers.IO`),
  `ui/AboutScreen.kt`, `MainActivity.kt` (About toggle via `rememberSaveable` + `BackHandler`, no nav library).
  New assets from sync: `assets/LICENSE-goofyfish.txt`, `assets/logo.webp`, `res/font/balsamiq_sans.ttf`.
- Problems & fixes:
  - Android can't load woff2, so `sync-games.sh` now converts `balsamiq-sans.woff2` to TTF with `woff2_decompress`
    (**`brew install woff2`**, installed by the owner). If the tool is missing, the sync warns and keeps the committed TTF.
    The sync also refreshes the root `LICENSE-goofyfish` from upstream.
  - The launcher is always light: `enableEdgeToEdge(SystemBarStyle.light(...))` forces dark bar icons even in system
    dark mode (fixes the Phase 1 cosmetic issue). Grid content padding includes the status/nav-bar insets.
  - Material 3 no longer pulls in material-icons, so the About/Back actions are `TextButton`s (no icon dependency).
- Per-game check (2026-11-27, phone online; opened via the launcher, 5 s wait, screenshot, `GoofyWeb` W/E logs,
  then Back): **all 19 loaded to their start screen, logged no JS warnings/errors, and Back returned to MainActivity.**
  A real card tap (Timber) was also checked.

  | slug | loads | errors | notes |
  |------|-------|--------|-------|
  | punching | ✅ | none | |
  | rolling | ✅ | none | |
  | chopping | ✅ | none | best score from Phase 2 still shown |
  | stacks | ✅ | none | |
  | hoops | ✅ | none | |
  | skirmish | ✅ | none | |
  | gaps | ✅ | none | |
  | slowmo | ✅ | none | |
  | planks | ✅ | none | |
  | crossing | ✅ | none | |
  | typing | ✅ | none | shows "This one needs a keyboard / come back on a laptop": game detects no keyboard. Phase 5 |
  | bopping | ✅ | none | start card mentions Shift/↓ keys too; Tap controls exist |
  | stomping | ✅ | none | |
  | knockdown | ✅ | none | online only (planck from CDN); offline is fixed in Phase 4 |
  | slicing | ✅ | none | |
  | selves | ✅ | none | controls shown as arrow keys; check its touch controls in Phase 5 |
  | glider | ✅ | none | |
  | stones | ✅ | none | |
  | mirror | ✅ | none | start screen only (camera / "play by touch" not exercised). Phase 5 |
- Notes for next phase:
  - Thumbnails/logo/license are read through `GameRepository`. The per-game loop above is easy to re-run offline
    (airplane mode) for Phase 4: `am start -S … --es slug <s>`, sleep, `screencap`, `logcat -d GoofyWeb:V`.
  - Expect offline failures for Google Fonts (all games) and planck (knockdown). The new `OfflineInterceptor`
    could reuse the converted font, but the games request woff2 from gstatic, so serve upstream's
    `public/fonts/balsamiq-sans.woff2` for those requests.

### Phase 4: Offline & device features (2026-11-27)
- Built: every game runs in airplane mode. `OfflineInterceptor` (a second `RequestHandler` after the asset loader)
  serves bundled copies of the external dependencies; the upstream HTML is untouched. GameActivity now sets
  `volumeControlStream = STREAM_MUSIC` and asks for the fastest display mode at the current resolution (120 Hz).
- Key files: `app/src/main/java/com/vikasdeswal/goofyfish/OfflineInterceptor.kt`, `GameActivity.kt`
  (`requestHighestRefreshRate`, handler list), `scripts/fetch-vendor.sh` (called from `sync-games.sh` step 6),
  `app/src/main/assets/vendor/{fonts/balsamiq-sans.css,fonts/balsamiq-sans.woff2,planck/planck.min.js,planck/VERSION}`
  (committed, ~240 KB), `scripts/cdp-eval.mjs` (DevTools `Runtime.evaluate` helper), `app/build.gradle.kts`
  (`noCompress` now also covers css/js/woff2).
- Interceptor rules: `fonts.googleapis.com/css2?family=Balsamiq+Sans…` → local CSS whose `@font-face` points at
  `https://appassets.androidplatform.net/assets/vendor/fonts/balsamiq-sans.woff2`; `fonts.gstatic.com/*` → 204;
  `cdn.jsdelivr.net/npm/planck@1.0.6/dist/planck.min.js` → local JS. All with `Access-Control-Allow-Origin: *`.
  Anything else external is logged `W/GoofyWeb External request passed through to the network: <url>` and allowed.
  Sora/JetBrains Mono were not vendored because Boxline is excluded.
- Findings:
  - **Vibration works natively** in WebView 157: `navigator.vibrate(400)` showed up in
    `dumpsys vibrator_manager` as a finished 400 ms vibration from `com.vikasdeswal.goofyfish` (usage TOUCH). No bridge
    or polyfill was added. The owner felt buzzes in Timber and Goon Rush (offline).
  - **Cutout**: all games use `viewport-fit=cover` + `env(safe-area-inset-*)`; the WebView reports
    `safe-area-inset-top` = 30 CSS px (the punch hole is 88 px tall). Screenshots of Timber, Goon Rush, Keep Rolling,
    Past Selves, Knockdown and Mirror show every HUD below the hole, so `SHORT_EDGES` stays.
  - **Refresh rate**: the S20 FE has modes 1 (120 Hz) and 2 (60 Hz) at 1080x2400; mode 1 is requested. Motion smoothness
    on the phone is already Adaptive. Owner: smooth, keep 120 Hz.
  - **Audio**: owner confirmed sound from the first tap and that the volume keys show the media slider.
- Offline test (airplane mode on, `airplane_mode_on=1`, no active network; each game cold-started with `am start -S`,
  5 s wait, fonts checked via `document.fonts`, screenshot, `GoofyWeb` W/E logs):

  | slug | online (Phase 3) | offline | Balsamiq font | notes |
  |------|------------------|---------|---------------|-------|
  | punching | ✅ | ✅ | ✅ | owner played: haptics + sound |
  | rolling | ✅ | ✅ | ✅ | |
  | chopping | ✅ | ✅ | ✅ | owner played: haptics + sound |
  | stacks | ✅ | ✅ | ✅ | |
  | hoops | ✅ | ✅ | ✅ | |
  | skirmish | ✅ | ✅ | ✅ | |
  | gaps | ✅ | ✅ | ✅ | |
  | slowmo | ✅ | ✅ | ✅ | |
  | planks | ✅ | ✅ | ✅ | |
  | crossing | ✅ | ✅ | ✅ | |
  | typing | ✅ | ✅ | ✅ | still "needs a keyboard" screen. Phase 5 |
  | bopping | ✅ | ✅ | ✅ | |
  | stomping | ✅ | ✅ | ✅ | |
  | knockdown | ✅ | ✅ | ✅ | `typeof planck` = object; fired a shot and cleared level 3's pyramid offline |
  | slicing | ✅ | ✅ | ✅ | |
  | selves | ✅ | ✅ | ✅ | has on-screen ← → ↻ ↑ buttons (good news for Phase 5) |
  | glider | ✅ | ✅ | ✅ | |
  | stones | ✅ | ✅ | ✅ | |
  | mirror | ✅ | ✅ (touch) | ✅ | camera → "Camera blocked" (no permission handling yet); "Play by touch" works offline. Phase 5 |

  No `GoofyWeb` warnings/errors and no pass-through external requests for any game (Mirror only requests MediaPipe
  once camera mode actually starts, which it can't yet).
- Notes for next phase:
  - Mirror's camera: the WebView needs `WebChromeClient.onPermissionRequest` (grant `RESOURCE_VIDEO_CAPTURE` for the
    appassets origin only after the Android `CAMERA` runtime permission is granted) and `CAMERA` in the manifest.
    Its MediaPipe/model URLs will appear as `W/GoofyWeb External request passed through…`, which is expected (decision:
    model loaded online on first play). Consider letting the HTTP cache keep them, or add rules to OfflineInterceptor
    if Phase 5 bundles them.
  - Type Fight shows "needs a keyboard": probably a `matchMedia('(pointer: fine)')`/`hover` check or keydown detection.
    Fix it from the app side (document-start script), not by editing the HTML.
  - Use `scripts/cdp-eval.mjs` to inspect a running game. Remind the owner to turn airplane mode off when Mirror needs the network.

### Phase 5: Special games (2026-11-27)
- Built: Mirror's camera mode and Type Fight both work on the S20 FE; no upstream HTML was edited.
  - **Mirror**: `CAMERA` permission (+ optional `camera`/`camera.front` features) in the manifest. `GameChromeClient`
    passes `onPermissionRequest` to `GameActivity.onWebPermissionRequest`, which grants only `RESOURCE_VIDEO_CAPTURE`
    from `https://appassets.androidplatform.net`, after the Android runtime permission (Activity Result API); anything
    else is denied (the game asks for video only, `audio: false`). If the player refuses and Android won't ask again,
    a Toast says where to turn the camera on (`R.string.camera_denied_hint`).
  - **Type Fight**: `res/raw/typing_keyboard.js`, injected at document start by `GameShims.kt`
    (`WebViewCompat.addDocumentStartJavaScript`, only for slug `typing`, and the script checks the path too). It
    (1) answers the game's `matchMedia('(hover: none) and (pointer: coarse)')` "phone" check with `matches: false` so the
    level menu shows instead of "needs a keyboard", and (2) adds a hidden `<input>` whose `input` events are re-sent as
    synthetic `keydown`s on `window` (the only thing the game listens to). The input is focused inside the Fight/Again
    tap (so Android opens the keyboard) or any tap during a run, and blurred when the run ends.
  - Launcher: Mirror shows an extra "🌐 Online once" pill; Type Fight's "⌨️ Keyboard" pill is gone (its "⌨️ Type" stays).
- Key files: `GameActivity.kt` (permission flow, `GameChromeClient`), `GameShims.kt`, `res/raw/typing_keyboard.js`,
  `AndroidManifest.xml`, `res/values/strings.xml`, `ui/LauncherScreen.kt`.
- Findings:
  - **Worker requests do go through `shouldInterceptRequest`**: Mirror's blob worker fetches of `vision_bundle.cjs`,
    `wasm/vision_wasm_internal.js` and `.wasm` all show up as `W/GoofyWeb External request passed through…`, as does
    the model fetch from the page. Bundling them later via `OfflineInterceptor` would therefore work.
  - Mirror on the S20 FE: MediaPipe runs in the worker on the **GPU** delegate, ~57 ms per pose (~17 Hz), front camera
    720x1280. The model (`pose_landmarker_full`, 9 MB) is stored by the game in Cache Storage (`mirror-models`).
  - **After one online play, camera mode also worked in airplane mode** (model from Cache Storage, MediaPipe files from
    the WebView HTTP cache). Not guaranteed: clearing app data/cache or HTTP-cache eviction means online again.
    Offline without the cache the game shows its own "Tracker did not load" card with "Play by touch".
  - Type Fight with the Samsung Keyboard (Gboard isn't installed): soft-key keydowns arrive as `Unidentified`
    (ignored by the game, so no doubles); text arrives via `input` while composing one long "word". The shim emits only
    appended characters and clears the box past 24 chars (48 while composing); clearing mid-composition is fine.
    Automated test: 140 letters tapped on the keyboard = 140 received by the game, in order. If a keyboard sends real
    printable keydowns, the shim drops its own copy (`realKeys` de-dup).
  - The WebView isn't resized when the keyboard opens (`innerHeight` stays 800, `visualViewport.height` ≈ 458), but the
    fight is drawn in the top third, so nothing important is covered. No `adjustResize` change was needed.
- Owner playtest: Mirror deny → "Camera blocked" card → Play by touch worked offline; Mirror camera mirrored correctly
  and smooth enough ("keep it"); Type Fight playable incl. swipe keyboard away + tap to reopen and Shift for capitals ("keep it").
- APK size: debug APK **17.0 MB** (17,012,520 bytes); nothing was bundled for Mirror.
- Per-game status changes since Phase 4: typing ✅ (on-screen keyboard), mirror ✅ camera (online first time, then cached) + ✅ touch offline.
  All other games unchanged.
- Notes for next phase:
  - To re-test the camera dialog: `adb shell pm revoke com.vikasdeswal.goofyfish android.permission.CAMERA` then
    `adb shell pm clear-permission-flags com.vikasdeswal.goofyfish android.permission.CAMERA user-set user-fixed`.
  - Airplane mode can be toggled from adb: `adb shell cmd connectivity airplane-mode enable|disable`.
  - Release build (Phase 6): keep `res/raw/typing_keyboard.js` (raw resources aren't shrunk away unless unused; it's
    referenced from `GameShims`). R8 needs nothing special for the WebChromeClient subclass.
  - If upstream changes Type Fight's phone check or input handling, the shim's matchMedia rule or `keydown` dispatch
    may need updating; it logs nothing on its own, so re-test after `sync-games.sh --latest`.

### Phase 6: Polish & release (2026-11-27)
- Built: v1.0.0, a signed, minified release APK installed on the S20 FE.
  - **Icon**: adaptive icon (`res/mipmap-anydpi/ic_launcher{,_round}.xml`) = pale blue `#BAE6FD` background
    (`ic_launcher_background` in `res/values/colors.xml`) + the upstream fish (`favicon-512.png`) as the foreground +
    a line-art monochrome layer for themed icons. PNG layers for all densities come from `scripts/make-icons.py`
    (Pillow). The fish is 58 dp wide in the 108 dp layer; at 64 dp the tail touched One UI's squircle edge.
  - **Splash**: `androidx.core:core-splashscreen` 1.2.0. `Theme.GoofyFish.Starting` (MainActivity only) shows the fish
    foreground on the same blue, then `postSplashScreenTheme` = `Theme.GoofyFish`. `installSplashScreen()` before
    `super.onCreate`; no artificial delay.
  - **UX touches** (owner chose all three): `LauncherPrefs.kt` (SharedPreferences `launcher`) keeps the last-played slug
    and grid scroll (index/offset, saved with a 300 ms debounce). The last-played card gets a deep-yellow border and a
    "▶ Last played" badge; games with `addedAt` within 14 days of today get a "New" badge (11 of 19 on 2026-11-27, since
    upstream added them all in November; they age out on their own). Opening a game fades it in (`res/anim/game_fade_in`,
    launcher held with `res/anim/hold`); `GameActivity.finish()` fades it out (`overridePendingTransition`, since API 34's
    `overrideActivityTransition` isn't on the phone). A deep-yellow `ProgressBar` sits over the WebView until
    `onPageFinished` (`GameWebViewClient.onPageLoaded`); games load in < 150 ms, so it's rarely visible.
  - **Release build**: `versionName 1.0.0` (`versionCode 1`), `isMinifyEnabled` + `isShrinkResources`, `app/proguard-rules.pro`
    (`@JavascriptInterface` keep rule for future bridges; none exist today, plus kotlinx-serialization model rules).
    Signing reads `keystore.properties` only if it exists (`signingConfigs.findByName("release")`), so builds without it
    still work (release is then unsigned). Release APK **4.6 MB** (debug 17 MB). R8 obfuscates resource names; `res/raw`
    JS, the font and the mipmaps were all checked in the APK.
  - **Keystore**: created by the owner at `~/.android-keystores/goofyfish.jks` (alias `goofyfish`, RSA 4096, PKCS12,
    `CN=GoofyFish`). Certificate SHA-256 `365aef8b60c0d91fe323b2abe00ed2ff8ad7ee99ffc561c3475c22ba9726589f`.
    `keystore.properties` (gitignored, chmod 600) was filled by `scripts/set-keystore-password.sh`, which reads the
    password hidden, verifies it with `keytool -storepass:env` and writes it without putting it on a command line.
    Template: `keystore.properties.example` (committed, no secrets).
  - **Docs**: `docs/UPDATING.md` (sync, external-URL check, vendor + interceptor, version bump, build/install, test, keystore
    backup), README rewritten with build steps and screenshots in `docs/screenshots/`.
- Problems & fixes:
  - The owner couldn't copy a command from the question dialog into Terminal, and TextEdit didn't save the properties file.
    Running commands in the app's Terminal panel (`run_in_terminal`) plus the password script solved both.
  - The debug build was uninstalled (owner agreed; high scores and Mirror's cached model were reset) because debug and
    release are signed with different keys.
  - A screenshot automation swipe opened the notification shade; that image was deleted, never committed, and retaken.
    Swipe from mid-screen (y ≥ 1100) when scrolling the launcher from adb.
  - zsh doesn't word-split `$var` in `for s in $slugs`; run per-game loops with bash.
- Final per-game check on the **release** build (cold start via `am start -S … --es slug`, 5 s, screenshot, `GoofyWeb` W/E +
  `AndroidRuntime` E, Back). Run twice (before and after the final icon resize); identical results:

  | slug | name | loads (release) | JS W/E / crash | Back → launcher | notes |
  |------|------|-----------------|----------------|-----------------|-------|
  | punching | Goon Rush | ✅ | none | ✅ | owner: haptics + sound on release |
  | rolling | Keep Rolling | ✅ | none | ✅ | |
  | chopping | Timber | ✅ | none | ✅ | owner: haptics + sound on release |
  | stacks | Crane Drop | ✅ | none | ✅ | |
  | hoops | Ten Balls | ✅ | none | ✅ | |
  | skirmish | Skirmish | ✅ | none | ✅ | |
  | gaps | Mind the Gap | ✅ | none | ✅ | |
  | slowmo | Slow Mo Hop | ✅ | none | ✅ | |
  | planks | Chop Stack | ✅ | none | ✅ | |
  | crossing | Hop Across | ✅ | none | ✅ | |
  | typing | Type Fight | ✅ | none | ✅ | level menu shows (shim survives R8); owner: keyboard works |
  | bopping | Keep It Up | ✅ | none | ✅ | |
  | stomping | Floor Is Spikes | ✅ | none | ✅ | |
  | knockdown | Knockdown | ✅ | none | ✅ | |
  | slicing | Picnic Panic | ✅ | none | ✅ | |
  | selves | Past Selves | ✅ | none | ✅ | |
  | glider | Paper Glider | ✅ | none | ✅ | |
  | stones | Stepping Stones | ✅ | none | ✅ | |
  | mirror | Mirror | ✅ | none | ✅ | owner: camera permission re-asked on fresh install, camera mode works |

  Offline behaviour is unchanged since Phase 4 (no code in that path changed). The owner checked the fade, "Last played"
  and "New" badges: all good.
- Release APK: `app/build/outputs/apk/release/app-release.apk` (rebuild with `./gradlew assembleRelease`; APKs are gitignored).
