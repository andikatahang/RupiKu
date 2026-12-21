#!/usr/bin/env bash
# Pakai: scripts/shot.sh "<route>" <nama-file> [dark=false]
# Membuka route lewat intent extra (hanya build debug) lalu menyimpan screenshot ke build/shots.
set -euo pipefail
ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
DARK="${3:-false}"
"$ADB" shell am force-stop com.nucleus.rupiku
"$ADB" shell am start -n com.nucleus.rupiku/.MainActivity --es route "$1" --ez dark "$DARK" >/dev/null
sleep 2
mkdir -p build/shots
"$ADB" exec-out screencap -p > "build/shots/$2.png"
echo "build/shots/$2.png"
