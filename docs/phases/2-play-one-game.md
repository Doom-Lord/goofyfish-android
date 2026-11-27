# Phase 2: Play one game

**Goal:** `GameActivity` plays a single game (start with **Timber**, slug `chopping`)
full-screen from bundled assets, behaving like a native game screen.

## Tasks
1. **GameActivity**: takes the `slug` extra and hosts one `WebView` (a plain View, not wrapped in Compose).
   - `WebViewAssetLoader` with an `AssetsPathHandler` on `/assets/`. Load
     `https://appassets.androidplatform.net/assets/games/<slug>.html`.
   - A custom `WebViewClient` whose `shouldInterceptRequest` delegates to the asset loader. Structure
     it so Phase 4 can add an `OfflineInterceptor` for external URLs. Open any navigation to a
     non-appassets URL (links in games) in the external browser instead of inside the game.
   - Settings: `javaScriptEnabled`, `domStorageEnabled`, `mediaPlaybackRequiresUserGesture = false`,
     `allowFileAccess = false`, `allowContentAccess = false`, `setSupportZoom(false)`,
     `textZoom = 100` (stop the system font size from breaking game layouts), `useWideViewPort` +
     `loadWithOverviewMode` only if needed (test it).
   - `WebChromeClient.onConsoleMessage` → `Log` with tag `GoofyWeb` (level mapped).
   - `WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)`.
   - Background colour white (matches games) to avoid a flash while loading.
2. **Full-screen and immersive**: edge-to-edge, hide status and navigation bars with
   `WindowInsetsControllerCompat` (behaviour: show transient bars by swipe), re-apply in
   `onWindowFocusChanged`. `FLAG_KEEP_SCREEN_ON` while a game is open.
3. **Lifecycle**: `onPause` → `webView.onPause()` + `pauseTimers()`. `onResume` → the reverse.
   `onDestroy` → `destroy()`. Confirm the game's audio stops when the app goes to the background
   and resumes cleanly. Games may listen for `visibilitychange`, so check that it fires.
4. **Back button**: `OnBackPressedDispatcher` → behaviour from DECISIONS.md (default: finish).
5. **Temporary entry point**: a button in the placeholder MainActivity that opens Timber.
6. **Check on the phone**:
   - Launch via `adb shell am start ... --es slug chopping`, screenshot it, check logcat for JS errors.
   - Ask the owner to play a couple of rounds and confirm: taps register, sound plays,
     the layout fills the screen properly (punch-hole/cutout OK?), no lag.
   - Get a high score, kill the app (`adb shell am force-stop <appId>`), reopen, and check the score persisted.
   - Also try one `hold` game (Ten Balls) and one `swipe` game (Picnic Panic) to catch input differences early.

## Exit criteria
- [ ] Timber plays full-screen with sound, and the owner confirms it feels right.
- [ ] High score survives a force-stop.
- [ ] Backgrounding pauses audio; returning resumes.
- [ ] No uncaught JS errors in logcat for the three games tried (font load failures are expected
      offline and get fixed in Phase 4. Note them).
- [ ] Committed, and PROGRESS.md notes any game-specific quirks seen.

**Next prompt:** `Read CLAUDE.md and start Phase 3.`
