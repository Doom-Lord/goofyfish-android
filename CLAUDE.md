# GoofyFish for Android: project instructions for Claude Code

This folder builds a **plain native Android app** (Kotlin) that bundles the browser games from
the open-source repo https://github.com/nilbuild/goofyfish (MIT, by Kamran Ahmed) and plays
them offline in a WebView. The target device is the owner's **Samsung Galaxy S20 FE**.

You are working with the owner on a Mac (macOS, Claude Code desktop app). They are not
necessarily an Android developer, so explain anything they must do by hand (phone settings,
installers, passwords) in plain steps.

## How this project is run: one phase per session

The work is split into phases in `docs/phases/`. **Each session does exactly one phase.**

At the start of every session:
1. Read this file, then `docs/PROGRESS.md` (current state, decisions, gotchas from earlier phases).
2. Read `docs/DECISIONS.md` and `docs/UPSTREAM.md`.
3. Read only the phase file you were asked to start (for example `docs/phases/2-play-one-game.md`).
4. Check that the earlier phases are marked done in `docs/PROGRESS.md`. If one isn't, say so
   and ask the owner whether to finish it first.
5. Make a task list from the phase's tasks and work through it.

### Asking questions
- Ask the owner whenever a choice is theirs to make or you need something only they can do
  (plug in the phone, accept a prompt on the phone, play a game and report how it feels).
  Use the AskUserQuestion tool with clear options and a recommended default.
- Don't ask about things you can check yourself (tool versions, file contents, device properties via adb).
- Record every answer that affects later phases in `docs/DECISIONS.md`.

### End-of-phase protocol (always do all of these)
1. Check every item in the phase's **Exit criteria**. If something can't pass, stop and
   tell the owner what's blocking it. Don't mark the phase done.
2. Update `docs/PROGRESS.md`: mark the phase done and add a short entry covering what was
   built, key files, problems hit and how they were solved, and anything the next phase must know.
3. Commit everything with git: `Phase N: <short summary>`.
4. End your reply with this message and **stop. Don't start the next phase**:

   > ✅ Phase N complete. <one or two sentences about what now works>
   >
   > Please clear this session (type `/clear` or start a new session in this folder), then paste:
   >
   > `Read CLAUDE.md and start Phase N+1.`

   For the final phase, say the project is complete and point to `docs/UPDATING.md`.

## Tech stack (fixed, don't change without asking)
- Kotlin, Gradle Kotlin DSL, single `app` module, with the Gradle wrapper committed.
- Use the latest **stable** Android Gradle Plugin, Kotlin and AndroidX versions (check them,
  don't guess). Use a version catalog (`gradle/libs.versions.toml`).
- JDK 17+. Prefer Android Studio's bundled JBR:
  `/Applications/Android Studio.app/Contents/jbr/Contents/Home`.
- Android SDK at `~/Library/Android/sdk` (record the real path in `local.properties`, which is gitignored).
- `minSdk 26`, `targetSdk`/`compileSdk` = latest stable API. The S20 FE runs Android 13 (API 33)
  at most. Confirm with adb.
- UI: Jetpack Compose (Material 3) for the launcher. A plain `WebView` in its own Activity for games.
- Games are served through **`androidx.webkit.WebViewAssetLoader`** at
  `https://appassets.androidplatform.net/assets/...`. **Never load games via `file://`.** They need
  a secure https origin for localStorage, Web Audio, fetch, workers and getUserMedia.

## Golden rules
- **Don't hand-edit the upstream game HTML.** Game files are copied from `vendor/goofyfish` by
  `scripts/sync-games.sh`. Fix compatibility from the app side only: request interception in
  `shouldInterceptRequest`, scripts injected at document start
  (`WebViewCompat.addDocumentStartJavaScript`), or WebView settings. That keeps updating
  games a one-command job.
- Build and verify on the real phone: `./gradlew installDebug`, then launch with `adb shell am start`.
  Check with `adb exec-out screencap -p > /tmp/shot.png` (then look at the image) and
  `adb logcat` (game JS console messages are forwarded to logcat under the tag `GoofyWeb`).
- For anything that needs a human (feel, sound, haptics, touch), ask the owner to try it and report back.
- Keep secrets out of git: keystores, `keystore.properties` and `local.properties` are gitignored.
  The owner types keystore passwords themselves. Never put them in files you write or in chat.
- Keep the MIT license notice and credit to the original author in the app (About screen) and in the repo.
- Small, focused commits within a phase are fine. The end-of-phase commit is mandatory.

## Key files (created as phases progress)
- `docs/PLAN.md`: overview of all phases.
- `docs/PROGRESS.md`: live status. **Update this at the end of every phase.**
- `docs/DECISIONS.md`: the owner's choices.
- `docs/UPSTREAM.md`: facts about the goofyfish repo (games, dependencies, quirks).
- `docs/DEVICE.md`: phone setup and adb workflow.
- `docs/phases/*.md`: one file per phase.
- `scripts/sync-games.sh`: pulls upstream and regenerates the app's game assets.
