# Phase 1: Project skeleton & game sync

**Goal:** a Gradle Android project that builds and installs a placeholder app on the phone, and
a sync script that puts the upstream games into the app's assets.

## Tasks
1. **Scaffold the project** by hand (no Android Studio wizard needed):
   - `settings.gradle.kts`, root `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`,
     Gradle wrapper (generate it with a Gradle install or copy it from Android Studio's bundled Gradle,
     then commit `gradlew`, `gradlew.bat` and `gradle/wrapper/*`).
   - `app/build.gradle.kts`: applicationId and app name from DECISIONS.md, minSdk 26,
     compile/target = latest stable, Kotlin + Compose (Compose compiler Gradle plugin), Java 17
     toolchain, `buildConfig = true`. Dependencies: activity-compose, compose BOM + material3,
     `androidx.webkit:webkit`, core-ktx, kotlinx-serialization-json (for games.json).
   - Look up the current stable versions of AGP, Kotlin, Compose BOM, webkit and activity. Don't guess.
   - `AndroidManifest.xml`: `MainActivity` (launcher), `GameActivity` (not exported,
     `screenOrientation` per DECISIONS, `configChanges` covering orientation|screenSize|keyboardHidden|keyboard|uiMode
     so the WebView isn't recreated), `INTERNET` permission (needed for Mirror online mode;
     harmless otherwise), `VIBRATE`.
   - Placeholder `MainActivity` with Compose showing "GoofyFish: N games bundled" (read from games.json).
   - Placeholder `GameActivity` (empty for now).
2. **Write `scripts/sync-games.sh`** (bash, `set -euo pipefail`, runnable from the repo root):
   - Clone `https://github.com/nilbuild/goofyfish` into `vendor/goofyfish` if missing, else fetch.
     Check out `UPSTREAM_COMMIT` (a variable at the top; `--latest` flag moves it to
     `origin/main` and prints the new hash). Pin the commit used now.
   - Wipe and recreate `app/src/main/assets/games/` and `assets/thumbs/`. Copy `public/games/*.html`
     and `public/thumbs/*.webp` for **included** games only (included = not hidden upstream,
     minus exclusions from DECISIONS.md; keep the exclusion list in a variable or a small
     `scripts/excluded-games.txt`).
   - Generate `app/src/main/assets/games.json` from `vendor/goofyfish/app/lib/games.ts` with a small
     Node script (`scripts/gen-games-json.mjs`): load the TS by stripping the type-only lines and
     evaluating it, or use `npx tsx`. Output fields: slug, name, tagline, description, controls,
     needs, addedAt. Keep upstream's order (newest first).
   - Print a report: number of games, the slugs, and **every external `http(s)://` URL found in the
     copied HTML** (so new CDN dependencies get noticed).
   - Also write `app/src/main/assets/upstream.json` with `{commit, date}` for the About screen.
3. Run the sync, build with `./gradlew assembleDebug`, install with `./gradlew installDebug`, launch on
   the phone, and take an adb screenshot to confirm the placeholder text and game count.
4. Update `docs/UPSTREAM.md` with the pinned commit and any differences from the survey.

## Exit criteria
- [ ] `./scripts/sync-games.sh` runs cleanly from a fresh clone (with `vendor/` deleted first).
- [ ] `games.json` is valid and has the expected included games (18 if only Boxline is excluded).
- [ ] `./gradlew assembleDebug` succeeds with no errors.
- [ ] The placeholder app runs on the S20 FE and shows the right game count (screenshot checked).
- [ ] Committed.

**Next prompt:** `Read CLAUDE.md and start Phase 2.`
