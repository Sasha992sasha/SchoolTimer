#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
scheme=${1:-SchoolTimer}
case "$scheme" in
    SchoolTimer|SchoolTimerWidget) ;;
    *) echo "Unknown scheme: $scheme" >&2; exit 1 ;;
esac

temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
xcodebuild -project iosApp/SchoolTimer.xcodeproj -scheme "$scheme" \
  -configuration Release -sdk iphoneos -destination 'generic/platform=iOS' \
  -derivedDataPath "$temp/dd" CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build

app="$temp/dd/Build/Products/Release-iphoneos/SchoolTimer.app"
verify() {
    local bundle=$1 exe
    plutil -lint "$bundle/Info.plist"
    exe=$(/usr/libexec/PlistBuddy -c 'Print :CFBundleExecutable' "$bundle/Info.plist")
    test -x "$bundle/$exe"
    xcrun lipo "$bundle/$exe" -verify_arch arm64
    xcrun vtool -show-build "$bundle/$exe" | grep -E 'platform[[:space:]]+IOS[[:space:]]*$'
}
verify "$app"
find "$app" -name '*.cvr' -print | grep .
if [[ "$scheme" == SchoolTimerWidget ]]; then
    verify "$app/PlugIns/SchoolWidget.appex"
else
    test ! -e "$app/PlugIns/SchoolWidget.appex"
fi

mkdir "$temp/Payload"
ditto "$app" "$temp/Payload/SchoolTimer.app"
ipa="$scheme-unsigned.ipa"
(cd "$temp" && /usr/bin/zip -qry "$ipa" Payload)
unzip -tq "$temp/$ipa"
unzip -Z1 "$temp/$ipa" | grep -Fx 'Payload/SchoolTimer.app/Info.plist'
mv "$temp/$ipa" "$ipa"
shasum -a 256 "$ipa"
