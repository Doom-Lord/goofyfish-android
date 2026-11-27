# Progress

Update this file at the end of every phase (see the end-of-phase protocol in CLAUDE.md).

**Current phase:** 1 (next)

| Phase | Status | Date |
|-------|--------|------|
| 0 Setup & decisions | ✅ done | 2026-11-27 |
| 1 Skeleton & game sync | ⬜ not started | |
| 2 Play one game | ⬜ not started | |
| 3 Launcher | ⬜ not started | |
| 4 Offline & device features | ⬜ not started | |
| 5 Special games | ⬜ not started | |
| 6 Polish & release | ⬜ not started | |

## Phase log

<!-- For each completed phase add:
### Phase N: <title> (YYYY-MM-DD)
- Built: ...
- Key files: ...
- Problems & fixes: ...
- Notes for next phase: ...
-->

### Phase 0: Setup & decisions (2026-11-27)
- Built: no app code. Toolchain verified, phone connected, decisions recorded, git initialised.
- Toolchain:
  | Tool | Status |
  |------|--------|
  | Android Studio | `/Applications/Android Studio.app` |
  | JBR (JAVA_HOME) | OpenJDK 25.0.4, `/Applications/Android Studio.app/Contents/jbr/Contents/Home` |
  | Android SDK | `~/Library/Android/sdk` (ANDROID_HOME already set in `~/.zshrc`, along with PATH for JBR, platform-tools and cmdline-tools) |
  | platform-tools / adb | 37.0.3 |
  | cmdline-tools | latest (23.0.0), installed by the owner via the Android Studio SDK Manager |
  | build-tools | 36.0.0, 37.0.0 (latest stable) |
  | platforms | android-37.0, 37.1, 37.2 (latest stable; 37.2-betas and canaries skipped) |
  | Homebrew / git / Node | 7.0.15 / 2.54.0 / Node 26.13.1 (installed with brew), npm 11.20.0 |
- Device: SM-G781B (S20 FE 5G), Android 13 / API 33, WebView 157, 1080x2400 @ 480 dpi,
  arm64-v8a, serial <serial>. USB debugging was already authorised. See `docs/DEVICE.md`.
- Decisions: the owner chose **use all defaults** (see `docs/DECISIONS.md`).
- Key files: `.gitignore`, `README.md`, `LICENSE-goofyfish` (fetched verbatim from upstream `main`).
- Problems & fixes: `sdkmanager` is now a deprecated wrapper around the new "Android CLI"
  (`cmdline-tools/latest/bin/android sdk ...`). It still works but prints a warning, and package
  ids in `--list` output use `/` (e.g. `build-tools/37.0.0`). Installing with the `;` form works.
  No license prompt came up when installing packages (licenses had already been accepted).
- Notes for next phase: `compileSdk`/`targetSdk` should be the latest stable platform (android-37.2
  is installed, so check what AGP supports). The phone is API 33, so `minSdk 26` is fine.
  Check the latest stable AGP/Kotlin/Gradle versions online; don't guess them.
