# Phase 6: Polish & release

**Goal:** a finished-feeling app installed on the phone as a signed release build, plus a
documented way to pull in new games later.

## Tasks
1. **App icon**: adaptive icon (foreground + background, plus a monochrome layer for themed icons)
   made from upstream `public/favicon-512.png` / `logo.webp`. Generate the mipmaps with a script (sips/ImageMagick,
   or Python Pillow) or write a vector drawable if the logo is simple enough. Check it on the
   home screen (screenshot) with One UI's icon masks.
2. **Splash**: `androidx.core:core-splashscreen` with the icon on the background colour. No artificial delay.
3. **Small UX touches** (ask the owner which they want; keep it light):
   - Remember the last-played game and scroll position.
   - A "New" badge for games added recently (`addedAt` within 14 days).
   - A short fade between the launcher and the game. Loading indicator until `onPageFinished`.
4. **Release build**:
   - Signing: the **owner** creates the keystore themselves. Give them the exact `keytool -genkeypair`
     command for a location outside the repo (e.g. `~/.android-keystores/goofyfish.jks`) and let them
     type the passwords. Create a gitignored `keystore.properties` template for them to fill in. Read it in
     `app/build.gradle.kts` only if it exists, so debug builds still work without it.
   - `release` build type: `isMinifyEnabled = true`, `isShrinkResources = true`. Add ProGuard keep rules
     for the `@JavascriptInterface` methods (`-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }`)
     and the kotlinx-serialization models.
   - `./gradlew assembleRelease`, uninstall the debug build (warn the owner that **uninstalling clears
     high scores** and ask first), `adb install app/build/outputs/apk/release/app-release.apk`.
   - Retest a few games on the release build (minification can break the JS bridge).
5. **Docs**:
   - `docs/UPDATING.md`: how to pull new games (`./scripts/sync-games.sh --latest`, read the
     external-URL report, add any new CDN deps to the vendor script + interceptor, build, test,
     commit), how to build/install the release APK, and how to back up the keystore. Note: losing the
     keystore means future updates can't install over the app without uninstalling (and losing scores).
   - Update `README.md` with build/install steps and screenshots (adb screencaps of the launcher and a game).
6. **Final pass**: open every game on the release build once more. Final per-game table in PROGRESS.md.

## Exit criteria
- [ ] Signed release APK installed on the S20 FE, with the new icon and splash.
- [ ] All included games pass on the release build (JS bridge/vibration still works).
- [ ] `docs/UPDATING.md` and `README.md` are complete. The keystore isn't in git (`git status` / `git log` checked).
- [ ] Committed and tagged `v1.0.0`.

**At the end:** tell the owner the project is complete, give the APK path, remind them to back up
the keystore, and point them to `docs/UPDATING.md` for adding new games later.
