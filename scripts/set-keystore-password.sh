#!/usr/bin/env bash
# Asks for the release keystore password (hidden), checks it against the keystore and writes it into
# keystore.properties (gitignored) as storePassword and keyPassword. Run it yourself in a terminal:
#   ./scripts/set-keystore-password.sh
set -euo pipefail
cd "$(dirname "$0")/.."

PROPS=keystore.properties
[ -f "$PROPS" ] || cp keystore.properties.example "$PROPS"
chmod 600 "$PROPS"

store=$(sed -n 's/^storeFile=//p' "$PROPS")
store=${store/#\~/$HOME}
alias=$(sed -n 's/^keyAlias=//p' "$PROPS")
KEYTOOL=keytool
JBR_KEYTOOL="/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool"
[ -x "$JBR_KEYTOOL" ] && KEYTOOL=$JBR_KEYTOOL

read -r -s -p "Keystore password: " GOOFY_KS_PW
echo
export GOOFY_KS_PW

if ! "$KEYTOOL" -list -keystore "$store" -alias "$alias" -storepass:env GOOFY_KS_PW >/dev/null 2>&1; then
  echo "That password doesn't open $store (alias $alias). Nothing was changed."
  exit 1
fi

# Pass the password through the environment, not the command line.
tmp=$(mktemp)
awk '
  /^storePassword=/ { print "storePassword=" ENVIRON["GOOFY_KS_PW"]; next }
  /^keyPassword=/   { print "keyPassword="   ENVIRON["GOOFY_KS_PW"]; next }
  { print }
' "$PROPS" > "$tmp"
mv "$tmp" "$PROPS"
chmod 600 "$PROPS"
unset GOOFY_KS_PW
echo "Password checked and saved in $PROPS. You can close this tab."
