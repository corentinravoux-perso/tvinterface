#!/usr/bin/env bash
# Build Calme and install it on the Freebox Pop and the TV.
#   POP=ip:port TV=ip:port   override the devices
# The TV's Home guard (sends the Amazon home back to the Pop) is re-enabled
# each time: Android unbinds an accessibility service when its app is updated.
set -euo pipefail
cd "$(dirname "$0")"
ADB=../platform-tools/adb
POP=${POP:-192.168.1.155:5555}
TV=${TV:-192.168.1.165:5555}
APK=app/build/outputs/apk/release/app-release.apk
SERVICE=fr.tvinterface.calme/fr.tvinterface.calme.HomeGuard

./gradlew --console=plain -q testDebugUnitTest assembleRelease
for d in "$POP" "$TV"; do
    $ADB connect "$d" >/dev/null
    $ADB -s "$d" install -r "$APK"
done
$ADB -s "$POP" shell input keyevent KEYCODE_HOME
$ADB -s "$TV" shell settings put secure enabled_accessibility_services '""'
sleep 1
$ADB -s "$TV" shell settings put secure enabled_accessibility_services "$SERVICE"
$ADB -s "$TV" shell settings put secure accessibility_enabled 1
