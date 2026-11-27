# Phase 0: Setup & decisions

**Goal:** a working Android toolchain on the Mac, the phone reachable over adb, the owner's
choices recorded, and the folder under git. No app code yet.

## Tasks
1. **Check the toolchain** (`which`/`--version`, don't install anything yet):
   - Android Studio at `/Applications/Android Studio.app`, its JBR, `~/Library/Android/sdk`,
     `platform-tools/adb`, `cmdline-tools/latest/bin/sdkmanager`, Homebrew, git, Node (for parsing games.ts).
   - Report what's present and missing in a short table.
2. **Install what's missing**, with the owner's go-ahead:
   - Recommended: Android Studio (`brew install --cask android-studio`, or the download from
     developer.android.com), then have the owner open it once and finish the setup wizard
     (it installs the SDK, platform-tools and build-tools). Walk them through the wizard.
   - Make sure the SDK has the latest stable `platforms;android-XX`, `build-tools`,
     `platform-tools` and `cmdline-tools;latest` (`sdkmanager --list_installed`). Accepting SDK
     licenses: show the owner the `sdkmanager --licenses` command and let them accept it themselves.
   - Node: `brew install node` if missing.
   - Suggest adding `ANDROID_HOME` and `platform-tools` to PATH in `~/.zshrc`. Ask before editing
     their shell profile.
3. **Connect the phone**: walk the owner through `docs/DEVICE.md` → One-time phone setup.
   Run `adb devices` until the phone shows as `device`. Fill in the "Record from Phase 0" table in `docs/DEVICE.md`.
4. **Ask the owner for decisions** (AskUserQuestion, at most 4 questions per call; offer
   "use all defaults"): every row of `docs/DECISIONS.md`. Briefly explain the trade-offs:
   - Mirror: online model on first play (small app, needs internet for the camera mode) vs bundled
     model (+about 9–30 MB, fully offline) vs exclude. The touch fallback works either way.
   - Type Fight: on-screen keyboards often send odd key events to web games. The plan is to try it
     in Phase 5 and drop it if it's bad.
   - Play Store: sideloading is fine for personal use. Publishing under the goofyfish name needs the
     author's permission.
   Write the answers into `docs/DECISIONS.md`.
5. **Initialise the repo**: `git init`, plus a `.gitignore` for Android/Gradle/macOS (`.gradle/`,
   `build/`, `local.properties`, `*.jks`, `*.keystore`, `keystore.properties`, `.idea/`,
   `.DS_Store`, `vendor/`, `/tmp/`). Add a short `README.md` (what this is, credit + link to
   upstream, MIT, "see docs/PLAN.md"). Add `LICENSE-goofyfish` containing upstream's MIT license text.

## Exit criteria
- [ ] `java -version` (JBR, 17+) and `adb version` work from the shell Claude Code uses.
- [ ] `adb devices` lists the S20 FE as `device`, and DEVICE.md has the recorded values.
- [ ] `docs/DECISIONS.md` has every row filled in.
- [ ] git repo initialised with `.gitignore`, README, upstream license, first commit made.

**Next prompt:** `Read CLAUDE.md and start Phase 1.`
