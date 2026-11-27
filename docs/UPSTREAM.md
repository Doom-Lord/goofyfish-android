# Upstream: nilbuild/goofyfish

- Repo: https://github.com/nilbuild/goofyfish (MIT © Kamran Ahmed). Site: https://goofyfish.com
- **Pinned commit: `80178e2c8880fd60c73c45e3d974419c8668b9f2` (2026-11-22, "Drop figure picker,
  default to classic")**, pinned in Phase 1 (2026-11-27). It was still upstream `main` on that date, so
  it is the same commit as the survey and nothing differs from the tables below. The pin lives in
  `UPSTREAM_COMMIT` at the top of `scripts/sync-games.sh`; `--latest` moves it.
- Included in the app: 19 games (everything not hidden upstream). Boxline is hidden upstream and is also
  listed in `scripts/excluded-games.txt`.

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
- `navigator.vibrate` in 18 games (not knockdown), always behind an `if (navigator.vibrate)` guard.
  **Verified in Phase 4: it works natively in Android WebView 157** (fires a `USAGE_TOUCH` vibration through the
  app's `VIBRATE` permission), so there is no polyfill.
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

Done in Phase 4: `scripts/fetch-vendor.sh` (run by `sync-games.sh`) writes `assets/vendor/fonts/balsamiq-sans.{css,woff2}`
and `assets/vendor/planck/planck.min.js`, and `OfflineInterceptor.kt` serves them for the Google Fonts CSS and jsDelivr
planck URLs (gstatic gets a 204). Any other external URL is logged as `W/GoofyWeb External request passed through…`.
If upstream bumps the planck version or adds a font, update `PLANCK_VERSION`/the CSS in fetch-vendor.sh **and** the
rules in OfflineInterceptor.

Original strategy: bundle these under `assets/vendor/` and serve them from `shouldInterceptRequest`
whenever the WebView requests the matching URL. The game HTML stays unmodified.
`sync-games.sh` prints every external URL in the bundled HTML on each run. At the pinned commit it
found exactly the URLs above (fonts.googleapis.com/gstatic.com in all 19, planck in knockdown,
tasks-vision + the full/heavy pose models in mirror). Check that list after every `--latest`.

## games.ts parsing
`scripts/gen-games-json.mjs` uses Node's built-in `module.stripTypeScriptTypes` (Node 22.13+; the
Mac has Node 26) to strip the types, then imports the module from a `data:` URL. `allGames` is
module-private upstream, so the script appends `export const __allGames = allGames;` before importing.
If upstream renames `allGames`, this is the line to fix.

## Phase 5 notes (special games)
- **Mirror** asks for `getUserMedia({ video: { facingMode: 'user', … }, audio: false })` (no microphone). It stores
  the model in Cache Storage (`mirror-models`) and loads MediaPipe inside a blob Web Worker (`fetch` of
  `vision_bundle.cjs` + `importScripts`), falling back to the main thread (`vision_bundle.mjs`) if the worker fails.
  WebView routes the worker's requests through `shouldInterceptRequest`, so they could be bundled later.
  `?model=heavy` selects the 30 MB model; the app never passes it.
- **Type Fight** hides its menu when `matchMedia('(hover: none) and (pointer: coarse)')` matches (`const PHONE`, body
  class `phone`) and reads input only from `keydown` on `window` (`e.key.length === 1`, case-sensitive: later levels
  use capitalised names). The app's `res/raw/typing_keyboard.js` shim depends on both facts.
