# Phase 5: Special games (Mirror & Type Fight)

**Goal:** handle the two games with special needs according to `docs/DECISIONS.md`. If a
decision was "exclude", make sure it's excluded cleanly, record that, and move on.

## A. Mirror (webcam pose game)
1. **Camera permission**: `CAMERA` in the manifest (+ `<uses-feature android:name="android.hardware.camera" android:required="false"/>`).
   In `WebChromeClient.onPermissionRequest`: if the request is for `RESOURCE_VIDEO_CAPTURE` from the
   appassets origin, request the Android runtime permission (Activity Result API), then
   `grant`/`deny`. Deny anything else (microphone isn't needed unless the game asks for it; check the code).
   If the owner denies the permission, the game's "Play by touch" fallback must still work.
2. **MediaPipe loading**: check the code: it fetches `vision_bundle.cjs` from
   `https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.14/` inside a **Web Worker**, loads
   wasm from the same base, and fetches the `.task` model from storage.googleapis.com.
   - **Online mode (default)**: just verify it works with internet. Check whether WebView applies
     `shouldInterceptRequest` to worker requests (log them). Show a friendly message in the launcher
     card ("needs internet for camera mode") if that's the decision.
   - **Bundled mode**: vendor the tasks-vision package files that are actually requested
     (log them first: `vision_bundle.cjs`, `vision_wasm_internal.js/.wasm`, maybe the nosimd variants)
     and the chosen `.task` model into `assets/vendor/mediapipe/`, then map them in OfflineInterceptor.
     Serve `.wasm` as `application/wasm` with CORS headers. If worker requests aren't intercepted,
     tell the owner the options (online-only, or a minimal injected shim that rewrites `MP_BASE`/model
     URL at document start) and let them choose. Note: no editing of game HTML.
   - Watch for the app size and record it.
3. Front camera mirrored correctly? Frame rate acceptable on the S20 FE? Ask the owner to play a round.

## B. Type Fight (keyboard game)
1. Open it and check how it reads input (`keydown` on `window`/`document`? a hidden `<input>`?).
2. Test with the Samsung Keyboard and, if installed, Gboard. On-screen keyboards often send
   `keyCode 229` / `key: "Unidentified"` on keydown, with the real text only in `input` events.
3. If it doesn't work out of the box: open the keyboard when the game starts (focus the WebView,
   `InputMethodManager.showSoftInput`), and if needed inject a document-start shim with a hidden
   focused `<input>` that turns `input` events into synthetic `keydown`/`keypress` events with the
   right `key`. Check the layout still fits with the keyboard open (`adjustResize` vs `adjustPan`).
4. Ask the owner to play. If it's still bad, ask whether to drop it, and if so, add it to
   `scripts/excluded-games.txt`, re-run the sync and record it in DECISIONS.md.

## Exit criteria
- [ ] Mirror works as decided (camera mode works or is excluded; the touch fallback works offline).
- [ ] Type Fight is playable with the on-screen keyboard, or is excluded with the owner's agreement.
- [ ] DECISIONS.md and the per-game table are updated, along with the APK size.
- [ ] Committed.

**Next prompt:** `Read CLAUDE.md and start Phase 6.`
