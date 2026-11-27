#!/usr/bin/env bash
# Pull the upstream goofyfish repo and regenerate the app's game assets.
#
#   ./scripts/sync-games.sh            # use the pinned UPSTREAM_COMMIT below
#   ./scripts/sync-games.sh --latest   # move the pin to origin/main, then sync
#
# Needs git, node and woff2 (brew install woff2) for the launcher font.
# Never hand-edit files under app/src/main/assets/games or thumbs: this script overwrites them.
set -euo pipefail

UPSTREAM_COMMIT=80178e2c8880fd60c73c45e3d974419c8668b9f2
UPSTREAM_URL=https://github.com/nilbuild/goofyfish

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
VENDOR=vendor/goofyfish
ASSETS=app/src/main/assets
SELF=scripts/sync-games.sh

latest=0
for arg in "$@"; do
  case "$arg" in
    --latest) latest=1 ;;
    -h|--help) sed -n '2,8p' "$SELF"; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; exit 2 ;;
  esac
done

command -v git >/dev/null || { echo "git is required" >&2; exit 1; }
command -v node >/dev/null || { echo "node is required (brew install node)" >&2; exit 1; }

# 1. Clone or fetch upstream
if [[ ! -d "$VENDOR/.git" ]]; then
  echo "==> Cloning $UPSTREAM_URL into $VENDOR"
  mkdir -p vendor
  git clone --quiet "$UPSTREAM_URL" "$VENDOR"
else
  echo "==> Fetching upstream"
  git -C "$VENDOR" fetch --quiet origin
fi

if [[ $latest -eq 1 ]]; then
  new="$(git -C "$VENDOR" rev-parse origin/main)"
  if [[ "$new" != "$UPSTREAM_COMMIT" ]]; then
    echo "==> Moving pin: $UPSTREAM_COMMIT -> $new"
    sed -i.bak "s/^UPSTREAM_COMMIT=.*/UPSTREAM_COMMIT=$new/" "$SELF" && rm -f "$SELF.bak"
  else
    echo "==> Already at origin/main"
  fi
  UPSTREAM_COMMIT="$new"
fi

git -C "$VENDOR" -c advice.detachedHead=false checkout --quiet --force "$UPSTREAM_COMMIT"
commit_date="$(git -C "$VENDOR" show -s --format=%cI HEAD)"
echo "==> Upstream at $UPSTREAM_COMMIT ($commit_date)"

# 2. Work out the included games and write games.json
excluded=()
while IFS= read -r line; do
  line="${line%%#*}"; line="${line//[[:space:]]/}"
  [[ -n "$line" ]] && excluded+=("$line")
done < scripts/excluded-games.txt

mkdir -p "$ASSETS"
slugs=()
while IFS= read -r s; do slugs+=("$s"); done < <(
  node --disable-warning=ExperimentalWarning scripts/gen-games-json.mjs "$VENDOR/app/lib/games.ts" "$ASSETS/games.json" ${excluded[@]+"${excluded[@]}"}
)
[[ ${#slugs[@]} -gt 0 ]] || { echo "No games found" >&2; exit 1; }

# 3. Copy game HTML and thumbnails (wipe first so removed games disappear)
rm -rf "$ASSETS/games" "$ASSETS/thumbs"
mkdir -p "$ASSETS/games" "$ASSETS/thumbs"
for s in "${slugs[@]}"; do
  html="$VENDOR/public/games/$s.html"
  thumb="$VENDOR/public/thumbs/$s.webp"
  [[ -f "$html" ]] || { echo "Missing $html" >&2; exit 1; }
  cp "$html" "$ASSETS/games/"
  if [[ -f "$thumb" ]]; then cp "$thumb" "$ASSETS/thumbs/"; else echo "WARNING: no thumbnail for $s" >&2; fi
done

# 4. Version info, license and logo for the launcher / About screen
printf '{\n  "commit": "%s",\n  "date": "%s"\n}\n' "$UPSTREAM_COMMIT" "$commit_date" > "$ASSETS/upstream.json"
cp "$VENDOR/LICENSE" "$ASSETS/LICENSE-goofyfish.txt"
cp "$VENDOR/LICENSE" LICENSE-goofyfish
cp "$VENDOR/public/logo.webp" "$ASSETS/logo.webp"

# 5. Balsamiq Sans for launcher headings. Android can't load woff2, so convert it to TTF
#    (needs `brew install woff2`). If the tool is missing, the committed TTF is kept.
FONT_DIR=app/src/main/res/font
mkdir -p "$FONT_DIR"
if command -v woff2_decompress >/dev/null; then
  tmp="$(mktemp -d)"
  cp "$VENDOR/public/fonts/balsamiq-sans.woff2" "$tmp/"
  woff2_decompress "$tmp/balsamiq-sans.woff2" >/dev/null
  cp "$tmp/balsamiq-sans.ttf" "$FONT_DIR/balsamiq_sans.ttf"
  rm -rf "$tmp"
else
  echo "WARNING: woff2_decompress not found (brew install woff2); keeping existing $FONT_DIR/balsamiq_sans.ttf" >&2
fi

# 6. Offline copies of external fonts/scripts (assets/vendor)
./scripts/fetch-vendor.sh

# 7. Report
echo
echo "==> ${#slugs[@]} games bundled:"
printf '    %s\n' "${slugs[@]}"
echo
echo "==> External URLs referenced by the bundled games (must be handled for offline play):"
grep -ohE 'https?://[^"'"'"' )<>`\\]+' "$ASSETS"/games/*.html \
  | grep -vE '^https?://(www\.w3\.org|appassets\.androidplatform\.net)' \
  | sed -E 's/[.,;]+$//' | sort | uniq -c | sort -rn | sed 's/^/    /'
echo
echo "Done. Assets in $ASSETS"
