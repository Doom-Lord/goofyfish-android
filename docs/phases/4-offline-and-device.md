# Phase 4: Offline & device features

**Goal:** every game (except Mirror's camera mode, which is handled in Phase 5) works in airplane
mode, with haptics, audio and smooth rendering on the S20 FE.

## Tasks
1. **Bundle external dependencies** (see the table in `docs/UPSTREAM.md`). Extend `sync-games.sh`
   (or a separate `scripts/fetch-vendor.sh` run by it) to populate `app/src/main/assets/vendor/`:
   - Fonts: Balsamiq Sans 400 from upstream `public/fonts/balsamiq-sans.woff2`. Sora 500/600/800 and
     JetBrains Mono 600/700 only if Boxline is included (fetch the woff2 from Google Fonts, or from npm
     `@fontsource/*`, which is easier to reach from scripts). Write local CSS files with `@font-face` rules that
     point at `https://appassets.androidplatform.net/assets/vendor/fonts/...`.
   - planck: `npm pack planck@1.0.6` (or download from the npm registry), then extract `dist/planck.min.js`.
   - Commit the vendored files (they're small) so builds don't need the network.
2. **OfflineInterceptor** in `shouldInterceptRequest`: a map from exact URL (or URL prefix) to an
   asset path + MIME type:
   - `fonts.googleapis.com/css2?family=Balsamiq+Sans...` → local CSS (`text/css`)
   - `fonts.googleapis.com/css2?family=Sora...` → local CSS
   - `fonts.gstatic.com/*` → return a 204/empty response (shouldn't be requested any more)
   - `cdn.jsdelivr.net/npm/planck@1.0.6/dist/planck.min.js` → local JS (`application/javascript`)
   - Add CORS headers (`Access-Control-Allow-Origin: *`) on intercepted responses.
   - Any **other** external request: log it under the `GoofyWeb` tag at WARN level, so new upstream
     dependencies show up. Let it through (Mirror needs that until Phase 5).
3. **Vibration**: test whether `navigator.vibrate` works in the WebView (a debug-only test page,
   or `evaluateJavascript("typeof navigator.vibrate")` + an actual call). If it's missing or a no-op,
   add a `@JavascriptInterface` bridge (`GoofyNative.vibrate(ms or pattern JSON)`) using
   `VibratorManager`/`Vibrator` with `VibrationEffect`, and inject a polyfill **at document start**
   with `WebViewCompat.addDocumentStartJavaScript` (check `WebViewFeature.DOCUMENT_START_SCRIPT`)
   that defines `navigator.vibrate` to call the bridge. Restrict the bridge to the appassets
   origin. Ask the owner to confirm they feel it in Timber or Goon Rush.
4. **Display**:
   - Ask for the highest refresh rate (`window.attributes.preferredDisplayModeId` for the
     best mode at the current resolution) in GameActivity. Ask the owner whether it feels smoother.
     If they can't tell, keep it as long as it doesn't hurt battery noticeably.
   - Display cutout: decide between `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` and the default by checking
     screenshots of 3–4 games. HUDs (scores at the top) mustn't sit under the punch hole.
     If games use `env(safe-area-inset-*)`, short-edges mode with proper insets is best.
5. **Audio**: confirm sound starts on the first tap in each game and that it respects the media
   volume keys (`volumeControlStream = AudioManager.STREAM_MUSIC`).
6. **Full offline test**: put the phone in airplane mode (ask the owner), force-stop the app,
   then open every included game. Update the per-game table in PROGRESS.md with an "offline" column.
   Logcat should show no blocked external requests except Mirror's.

## Exit criteria
- [ ] All included games except Mirror's camera mode work in airplane mode with the correct fonts.
- [ ] Knockdown's physics works offline.
- [ ] Haptics work (the owner confirms).
- [ ] No HUD clipped by the punch hole. Refresh-rate decision recorded.
- [ ] Committed, and the per-game table is updated.

**Next prompt:** `Read CLAUDE.md and start Phase 5.`
