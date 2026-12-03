#!/usr/bin/env bash
set -euo pipefail

[[ "${GITHUB_RUN_NUMBER:-}" =~ ^[1-9][0-9]*$ && "${GITHUB_RUN_ATTEMPT:-}" =~ ^[1-9][0-9]?$ ]]
major=$((32 + GITHUB_RUN_NUMBER / 100))
((major <= 9999))
build_number="$major.$((GITHUB_RUN_NUMBER % 100)).$GITHUB_RUN_ATTEMPT"
sha="$(git rev-parse HEAD)"
short_sha="${sha:0:7}"
work_dir="${RUNNER_TEMP:?}/kush-sidestore"
output_dir="$work_dir/output"
mkdir -p "$work_dir/Payload" "$output_dir"

xcodebuild -version
xcodebuild -project iosApp/Kush.xcodeproj -scheme Kush -configuration Release \
    -sdk iphoneos -destination 'generic/platform=iOS' -derivedDataPath "$work_dir/build" \
    ARCHS=arm64 ONLY_ACTIVE_ARCH=YES CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO \
    PRODUCT_BUNDLE_IDENTIFIER=kz.kush CURRENT_PROJECT_VERSION="$build_number" build

app="$work_dir/Payload/Kush.app"
ditto "$work_dir/build/Build/Products/Release-iphoneos/Kush.app" "$app"
plist="$app/Info.plist"
binary="$app/$(/usr/libexec/PlistBuddy -c 'Print :CFBundleExecutable' "$plist")"
version="$(/usr/libexec/PlistBuddy -c 'Print :CFBundleShortVersionString' "$plist")"
test "$version" = "$(sed -n 's/^kushVersion=//p' gradle.properties)"
test "$(/usr/libexec/PlistBuddy -c 'Print :CFBundleIdentifier' "$plist")" = kz.kush
test "$(/usr/libexec/PlistBuddy -c 'Print :CFBundleSupportedPlatforms:0' "$plist")" = iPhoneOS
test "$(/usr/libexec/PlistBuddy -c 'Print :CFBundleVersion' "$plist")" = "$build_number"
test "$(xcrun lipo -archs "$binary")" = arm64
build_info="$(xcrun vtool -show-build "$binary")"
printf '%s\n' "$build_info" | grep -Eq '^[[:space:]]*platform[[:space:]]+(IOS|iOS|2)[[:space:]]*$'

if codesign -d "$binary" >/dev/null 2>&1; then
    codesign --remove-signature "$binary"
fi
test ! -e "$app/_CodeSignature"
test ! -e "$app/embedded.mobileprovision"
if codesign -d "$binary" >/dev/null 2>&1; then
    printf '::error::The SideStore executable still has a signature\n' >&2
    exit 1
fi

ipa="Kush-$version-$build_number-$short_sha-SideStore-unsigned.ipa"
ditto -c -k --norsrc --keepParent "$work_dir/Payload" "$output_dir/$ipa"
unzip -tq "$output_dir/$ipa"
unzip -p "$output_dir/$ipa" Payload/Kush.app/Info.plist | cmp - "$plist"
(cd "$output_dir" && shasum -a 256 "$ipa" > "$ipa.sha256")
printf 'Built `%s` for `iphoneos` arm64 with bundle ID `kz.kush`.\n' "$ipa" >> "$GITHUB_STEP_SUMMARY"
