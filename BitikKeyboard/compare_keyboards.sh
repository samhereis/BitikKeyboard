#!/usr/bin/env bash
# Boots two emulators side by side and installs the same debug build on both:
#   bitik_old (port 5554) -> the old View keyboard   (.keyboard.MyKeyboardService)
#   bitik_new (port 5556) -> the Compose keyboard    (.keyboard.KeyboardViewControllerBase)
# Usage: ./compare_keyboards.sh [--no-build]
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$SDK/platform-tools/adb"
APK=app/build/outputs/apk/debug/app-debug.apk
PKG=com.shoktuk.shoktukkeyboard
OLD_IME="$PKG/.keyboard.MyKeyboardService"
NEW_IME="$PKG/.keyboard.KeyboardViewControllerBase"

[[ "${1:-}" == "--no-build" ]] || gradle :app:assembleDebug -q

boot() { # avd port
  if ! "$ADB" -s "emulator-$2" get-state >/dev/null 2>&1; then
    nohup "$SDK/emulator/emulator" -avd "$1" -port "$2" -no-snapshot-save -no-boot-anim >/tmp/emu_$1.log 2>&1 &
  fi
}
setup() { # port ime
  local s="emulator-$1"
  "$ADB" -s "$s" wait-for-device
  until [[ "$("$ADB" -s "$s" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do sleep 2; done
  "$ADB" -s "$s" install -r "$APK" >/dev/null
  # The package manager registers the new input method a moment after install.
  until "$ADB" -s "$s" shell ime list -a -s | tr -d '\r' | grep -qx "$2"; do sleep 1; done
  "$ADB" -s "$s" shell ime enable "$2" >/dev/null
  "$ADB" -s "$s" shell ime set "$2" >/dev/null
  "$ADB" -s "$s" shell settings put secure show_ime_with_hard_keyboard 1
  echo "$s: $2"
}
boot bitik_old 5554
boot bitik_new 5556
setup 5554 "$OLD_IME" &
setup 5556 "$NEW_IME" &
wait
echo "Open any text field on both (e.g. Messages / Chrome) and compare."
