# Plan: GoofyFish native Android app

**Goal:** one installable Android app with a native launcher listing the goofyfish games.
Tapping a game opens it full-screen in a WebView. Everything works offline, high scores
persist, sound and haptics work, and the app is tuned for a Samsung Galaxy S20 FE.

## Architecture

```
app/
  MainActivity (Compose)       game grid: thumbnail, name, tagline, control chip, badges
  AboutScreen (Compose)        credit + MIT license, upstream commit, app version
  GameActivity (WebView)       one game, full-screen, immersive
    WebViewAssetLoader         https://appassets.androidplatform.net/assets/games/<slug>.html
    OfflineInterceptor         maps fonts.googleapis/gstatic + cdn.jsdelivr URLs to bundled files
    NativeBridge (JS iface)    navigator.vibrate polyfill -> Android Vibrator (if needed)
  assets/
    games/*.html               copied unmodified from upstream public/games
    thumbs/*.webp              copied from upstream public/thumbs
    games.json                 generated from upstream app/lib/games.ts
    vendor/                    fonts css+woff2, planck.min.js, (mediapipe, if chosen)
scripts/sync-games.sh          clone/pull upstream at a pinned commit -> regenerate assets
vendor/goofyfish/              upstream clone (gitignored)
```

## Phases

| # | File | Outcome |
|---|------|---------|
| 0 | `phases/0-setup.md` | Toolchain installed and verified, phone connected over adb, owner's decisions recorded, git initialized |
| 1 | `phases/1-skeleton-and-sync.md` | Gradle project builds; sync script pulls upstream and generates assets + games.json; a blank app installs on the phone |
| 2 | `phases/2-play-one-game.md` | GameActivity plays one game (Timber) full-screen from bundled assets, with lifecycle, back button, scores persisting |
| 3 | `phases/3-launcher.md` | Native launcher grid lists all included games; each one opens and plays; About screen |
| 4 | `phases/4-offline-and-device.md` | Works fully in airplane mode; vibration, audio, keep-awake, 120 Hz, cutout; every game checked on the phone |
| 5 | `phases/5-special-games.md` | Mirror (camera) and Type Fight (keyboard) handled per the owner's decisions |
| 6 | `phases/6-polish-and-release.md` | App icon, splash, signed release APK installed; `docs/UPDATING.md` explains how to pull new games |

Each phase ends with a commit and a prompt for the owner to clear the session and start the next one.
