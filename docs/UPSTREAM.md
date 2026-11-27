# Upstream: nilbuild/goofyfish

- Repo: https://github.com/nilbuild/goofyfish (MIT © Kamran Ahmed). Site: https://goofyfish.com
- Surveyed at commit `80178e2c8880fd60c73c45e3d974419c8668b9f2` (2026-11-22). Phase 1 pins the
  commit actually used and records it here and in `scripts/sync-games.sh`.

## Layout that matters
- `public/games/<slug>.html`: **each game is one self-contained HTML file** (inline JS/CSS, about
  2.4 MB total for all of them). These are what the app bundles.
- `public/thumbs/<slug>.webp`: square-ish thumbnails used on the site's home page. Good for the launcher grid.
- `public/fonts/balsamiq-sans.woff2` (+ geist fonts used by the site shell).
- `public/logo.webp`, `public/favicon-512.png`: source art for the app icon.
- `app/lib/games.ts`: the game catalogue (`slug, name, tagline, description, addedAt, controls,
  needs?, hidden?`). Visible games = `allGames.filter(g => !g.hidden)`. Taglines can contain
  apostrophes inside double-quoted strings, so parse with a real TS/JS evaluator (e.g.
  strip the type annotations and `eval` in Node, or use `tsx`), not with a naive regex.
- The website (Astro) only wraps each game in a full-screen iframe with
  `allow='camera; microphone; fullscreen; autoplay; web-share; clipboard-write'` and passes
  `location.search` through. The app doesn't need the Astro site at all.

## Games (as surveyed)
| slug | name | controls | needs | hidden |
|------|------|----------|-------|--------|
| punching | Goon Rush | tap | | |
| rolling | Keep Rolling | tap | | |
| chopping | Timber | tap | | |
| stacks | Crane Drop | tap | | |
| hoops | Ten Balls | hold | | |
| skirmish | Skirmish | tap | | |
| gaps | Mind the Gap | draw | | |
| slowmo | Slow Mo Hop | tap | | |
| planks | Chop Stack | tap | | |
| crossing | Hop Across | swipe | | |
| typing | Type Fight | type | keyboard | |
| bopping | Keep It Up | tap | | |
| stomping | Floor Is Spikes | steer | | |
| knockdown | Knockdown | aim | | |
| slicing | Picnic Panic | swipe | | |
| selves | Past Selves | arrows | | |
| glider | Paper Glider | hold | | |
| stones | Stepping Stones | hold | | |
| mirror | Mirror | body | webcam | |
| boxline | Boxline | draw | | yes |

All 20 HTML files contain touch/pointer handlers. Mirror has a "Play by touch" fallback when no camera is available.

## Browser APIs the games use
- `localStorage` for high scores and settings. Keys are already namespaced per game
  (`keepchopping.*`, `knockdown.*`, `mirror.*`, ...), so a single shared origin is fine.
- `AudioContext` (Web Audio) for sound.
- `navigator.vibrate` in most games. **Android WebView may not implement the Vibration API.**
  Verify in Phase 4, and if it's missing, polyfill it through a JS bridge to the native Vibrator.
- `getUserMedia` + a Web Worker + `fetch` (Mirror only).

## External network dependencies (must be handled for offline play)
| What | URL | Used by |
|------|-----|---------|
| Google Fonts CSS (Balsamiq Sans 400) | `https://fonts.googleapis.com/css2?family=Balsamiq+Sans:wght@400&display=swap` | 19 games |
| Google Fonts CSS (Sora 500/600/800 + JetBrains Mono 600/700) | `https://fonts.googleapis.com/css2?family=Sora:wght@500;600;800&family=JetBrains+Mono:wght@600;700&display=swap` | boxline |
| Font files | `https://fonts.gstatic.com/...` | via the CSS above |
| planck.js physics | `https://cdn.jsdelivr.net/npm/planck@1.0.6/dist/planck.min.js` (a `<script src>`) | knockdown, which **won't run without it** |
| MediaPipe tasks-vision | `https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.14/` (`vision_bundle.cjs` fetched inside a worker, plus wasm files) | mirror |
| Pose model | `https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_full/float16/1/pose_landmarker_full.task` (and a `_heavy` variant) | mirror |

Strategy: bundle these under `assets/vendor/` and serve them from `shouldInterceptRequest`
whenever the WebView requests the matching URL. The game HTML stays unmodified.
Re-scan for new external URLs every time `sync-games.sh` runs (the script should print them).
