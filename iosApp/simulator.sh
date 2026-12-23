#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
# Use a fresh app container for each pass on the CI simulator.
device=$(xcrun simctl list devices available -j | python3 -c '
import json, sys
devices = json.load(sys.stdin)["devices"]
print(next(d["udid"] for runtime, group in devices.items() if "iOS-" in runtime
           for d in group if d["name"].startswith("iPhone")))')
dd="$RUNNER_TEMP/SchoolTimerSim"
xcodebuild -project iosApp/SchoolTimer.xcodeproj -scheme SchoolTimer \
  -configuration Debug -sdk iphonesimulator -destination "id=$device" \
  -derivedDataPath "$dd" ARCHS=arm64 ONLY_ACTIVE_ARCH=YES build
xcrun simctl bootstatus "$device" -b
app="$dd/Build/Products/Debug-iphonesimulator/SchoolTimer.app"
identifier=com.schooltimer.app
xcrun simctl install "$device" "$app"
capture() {
    local pid
    pid=$(xcrun simctl launch "$device" "$identifier" | awk '{print $NF}')
    sleep 10
    kill -0 "$pid"
    xcrun simctl io "$device" screenshot "$1.png"
    xcrun simctl terminate "$device" "$identifier"
}
capture onboarding
container=$(xcrun simctl get_app_container "$device" "$identifier" data)
mkdir -p "$container/Library/Application Support"
cp docs/example.json "$container/Library/Application Support/schedule.json"
capture home
