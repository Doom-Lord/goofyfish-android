# Decisions

Filled in during Phase 0 (and updated later if the owner changes their mind).
Defaults in brackets are used only if the owner says "use defaults".

2026-11-27 (Phase 0): the owner chose **use all defaults**.

| Topic | Decision | Default |
|-------|----------|---------|
| App display name | GoofyFish | [GoofyFish] |
| Application ID / package | com.vikasdeswal.goofyfish | [com.vikasdeswal.goofyfish] |
| Install method | USB cable with adb; wireless debugging as backup | [USB cable with adb; wireless debugging as backup] |
| Android Studio already installed? | Yes (with bundled JBR 25 and SDK at ~/Library/Android/sdk) | |
| Include **Mirror** (webcam pose game)? | Include, model loaded online on first play; touch fallback offline | [Include, model loaded online on first play; touch fallback offline] |
| Mirror model if bundled | N/A (not bundled); online model is pose_landmarker_full | [pose_landmarker_full, about 9 MB] |
| Include **Type Fight** (needs keyboard)? | Try with on-screen keyboard; drop it if unplayable | [Try with on-screen keyboard; drop it if unplayable] |
| Include **Boxline** (hidden upstream)? | Exclude | [Exclude] |
| Orientation | Portrait locked | [Portrait locked] |
| Launcher look | 2-column grid, upstream thumbnails, goofyfish yellow `#fde68a` accent | [2-column grid, upstream thumbnails, goofyfish yellow `#fde68a` accent] |
| Back button in a game | Returns to launcher immediately | [Returns to launcher immediately] |
| Play Store publishing planned? | No, sideload only | [No, sideload only. If yes, ask the upstream author first] |
| Refresh rate in games (Phase 4) | Ask for the fastest mode at the current resolution (120 Hz). Owner: "smooth, keep 120 Hz" | |
| Display cutout (Phase 4) | Keep `SHORT_EDGES`; games pad their HUD with `env(safe-area-inset-top)` (30 CSS px on the S20 FE) | |
| Vibration (Phase 4) | Native `navigator.vibrate` works in WebView 157; no JS bridge/polyfill. Owner felt it in Timber and Goon Rush | |
| Mirror camera (Phase 5) | Kept: online model on first play (cached afterwards), not bundled. Android camera permission asked on first camera play; deny → "Play by touch". Launcher pill "🌐 Online once". Owner: mirrored correctly, smooth enough, keep it | |
| Type Fight (Phase 5) | Kept: playable with the Samsung on-screen keyboard via the `typing_keyboard.js` document-start shim. Owner: "playable, keep it" | |
| Launcher UX touches (Phase 6) | All three: remember last game + scroll, "New" badge (`addedAt` ≤ 14 days), fade + loading spinner | |
| App icon / splash (Phase 6) | Upstream fish on pale blue `#BAE6FD`, line-art themed icon; same blue splash | |
| Debug → release switch (Phase 6) | Owner agreed to uninstall debug (scores reset) and install the signed release | |
| Release signing (Phase 6) | Owner-made keystore `~/.android-keystores/goofyfish.jks`, alias `goofyfish`, outside git; `keystore.properties` gitignored | |
| Upstream commit pinned | Latest main at Phase 1 (recorded in UPSTREAM.md then) | [latest main at Phase 1] |
