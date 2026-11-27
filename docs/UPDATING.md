# Updating GoofyFish

How to pull in new games from upstream, build and install a new release, and look after the signing key.
Commands are run from the project folder in a Mac terminal. `JAVA_HOME` must point at Android Studio's JBR
(it's already set in `~/.zshrc`):

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

## 1. Pull new games

```bash
./scripts/sync-games.sh --latest
```

This moves the pinned commit (`UPSTREAM_COMMIT` at the top of `scripts/sync-games.sh`) to upstream `main`, then
regenerates `app/src/main/assets/` (games, thumbnails, `games.json`, `upstream.json`, license, logo, font and the
vendored offline files). Without `--latest` it re-syncs the pinned commit.

Then check the output:

- **"N games bundled"**: new games appear automatically in the launcher. To leave one out, add its slug to
  `scripts/excluded-games.txt` and run the sync again.
- **"External URLs referenced by the bundled games"**: compare this list with the table in `docs/UPSTREAM.md`.
  Today it should only list Google Fonts (Balsamiq Sans), planck `1.0.6` on jsDelivr, and Mirror's MediaPipe/model URLs.
  If something **new** shows up (another CDN script, a new font, a new planck version), the game will break offline:
  1. Download it in `scripts/fetch-vendor.sh` into `app/src/main/assets/vendor/...`.
  2. Add a rule for its URL in `app/src/main/java/com/vikasdeswal/goofyfish/OfflineInterceptor.kt`.
  3. Update the table in `docs/UPSTREAM.md`.
- Look at `git diff --stat` to see what changed. Never hand-edit files in `assets/games/`; the next sync overwrites them.
  Fix game problems from the app side (`OfflineInterceptor`, `GameShims` + `res/raw/*.js`, WebView settings).

**Type Fight** depends on a shim (`res/raw/typing_keyboard.js`) that answers the game's phone check and turns
on-screen-keyboard input into `keydown` events. If upstream changed `typing.html`, test it again (see step 3).

## 2. Build and install

Bump the version in `app/build.gradle.kts` first. `versionCode` must go up every release, or Android refuses to
install over the old one:

```kotlin
versionCode = 2
versionName = "1.1.0"
```

Debug build, for trying things out (installs as a separate signature, see the warning below):

```bash
./gradlew installDebug
```

Signed release build (needs `keystore.properties`, see section 4):

```bash
./gradlew assembleRelease
```

The APK is `app/build/outputs/apk/release/app-release.apk`. With the phone plugged in (USB debugging on):

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

`-r` replaces the installed app and **keeps** high scores, as long as it's signed with the same key.

> **Warning:** debug and release builds are signed with different keys. Switching between them needs
> `adb uninstall com.vikasdeswal.goofyfish`, which **deletes all high scores** (and Mirror's cached model).
> Normally just stay on release builds.

Without a cable you can copy the APK to the phone (Google Drive, Quick Share, USB file transfer) and tap it in
My Files. Allow "Install unknown apps" for that app when Android asks.

## 3. Test

Open each game once on the phone. The quick way, from the Mac:

```bash
adb shell am start -S -n com.vikasdeswal.goofyfish/.MainActivity --es slug chopping
```

```bash
adb logcat -s GoofyWeb:W
```

The slug is the game's file name (`assets/games/<slug>.html`). `GoofyWeb` shows the games' JavaScript warnings
and errors; `External request passed through to the network` means a game fetched something that isn't bundled
yet (see section 1). Also try one game in airplane mode, Type Fight with the on-screen keyboard, and Mirror's
camera if `mirror.html` changed. `docs/DEVICE.md` has more adb tips.

Then commit:

```bash
git add -A && git commit -m "Sync upstream games (<short commit>)"
```

```bash
git tag v1.1.0
```

## 4. The signing key (important)

- Keystore: `~/.android-keystores/goofyfish.jks`, alias `goofyfish`. It is **not** in git and must never be.
- `keystore.properties` (gitignored, in the project folder) tells Gradle where the keystore is and holds its
  password. To create it again (new Mac, lost file):

  ```bash
  cp keystore.properties.example keystore.properties
  ```

  ```bash
  ./scripts/set-keystore-password.sh
  ```

  The script asks for the password (hidden), checks it against the keystore and writes it into the file.
- **Back up the keystore**: copy `~/.android-keystores/goofyfish.jks` to somewhere safe that isn't this Mac
  (a password manager's file attachment, an encrypted USB stick, or private cloud storage), and keep the password
  in your password manager. In Finder: Go → Go to Folder… → `~/.android-keystores`.
- **If the keystore or its password is lost**, new builds can't be installed over the current app. The only way
  forward is a new keystore plus `adb uninstall`, which **deletes all high scores**.
- Check the signing certificate of an APK:

  ```bash
  ~/Library/Android/sdk/build-tools/37.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
  ```

  v1.0.0's certificate SHA-256 starts with `365aef8b60c0d91f`.

## 5. Other maintenance

- **App icon**: regenerate the layers from upstream `public/favicon-512.png` with `scripts/make-icons.py`
  (needs Pillow; instructions at the top of the script). The background colour is `ic_launcher_background` in
  `res/values/colors.xml` (also used by the splash screen).
- **Library versions**: in `gradle/libs.versions.toml`. Only use stable releases; build and run the per-game test after bumping.
