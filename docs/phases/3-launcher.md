# Phase 3: Launcher

**Goal:** a native home screen listing every included game, opening each one in GameActivity.

## Tasks
1. **Data**: a `GameRepository` that reads `assets/games.json` (kotlinx-serialization) and the
   thumbnails from `assets/thumbs/<slug>.webp` (decode with `ImageDecoder`/`BitmapFactory`, cached;
   no image library needed).
2. **MainActivity (Compose, Material 3)**:
   - Top bar: app name + small logo, plus an About action.
   - `LazyVerticalGrid`, 2 columns (check it looks good at 1080 px wide / about 412 dp). Each card shows
     the thumbnail, name, tagline (2 lines max), a control chip (Tap / Hold / Swipe / Aim / Steer /
     Draw / Arrows / Type / Body) and badges for `needs` (📷 camera, ⌨️ keyboard).
   - Card tap → `GameActivity` with the slug. Small press feedback (ripple/scale).
   - Style: white/off-white background, goofyfish yellow `#fde68a` accent, rounded cards. Use
     Balsamiq Sans (bundled from upstream `public/fonts/balsamiq-sans.woff2`; convert to TTF if
     Compose can't load woff2 directly) for headings, to match the games' house style.
   - Edge-to-edge with correct insets (status bar and gesture bar shouldn't cover content).
   - Remove the temporary Timber button from Phase 2.
3. **About screen**: credit ("Games by Kamran Ahmed · goofyfish.com · MIT License"), the full MIT
   text from `LICENSE-goofyfish` (copy into assets during sync), the upstream commit and date from
   `upstream.json`, and the app version. Links open in the browser.
4. **Check on the phone**: scroll the grid, open **every** game once, and check for each that it
   loads (screenshot) and shows no fatal JS errors in logcat. Make a table in PROGRESS.md:
   slug | loads | errors | notes. Knockdown is expected to fail offline (planck from CDN) and is
   fixed in Phase 4. Check it with internet on for now.
5. Ask the owner to look at the launcher and request any visual changes before finishing.

## Exit criteria
- [ ] Launcher shows all included games with correct thumbnails and text.
- [ ] Every game opens from the launcher, and back returns to the launcher.
- [ ] About screen shows the license and credit.
- [ ] The per-game check table is in PROGRESS.md.
- [ ] The owner is happy with the launcher look.
- [ ] Committed.

**Next prompt:** `Read CLAUDE.md and start Phase 4.`
