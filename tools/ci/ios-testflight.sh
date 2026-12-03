#!/usr/bin/env bash
set -euo pipefail
umask 077

fail() {
    printf '::error::%s\n' "$1" >&2
    exit 1
}

release_dir="${RUNNER_TEMP:?}/kush-testflight"
ipa="$release_dir/export/Kush.ipa"

case "${1:-}" in
    archive)
        : "${IOS_DISTRIBUTION_P12:?Configure the distribution certificate environment secret}"
        : "${IOS_DISTRIBUTION_PASSWORD:?Configure the certificate password environment secret}"
        : "${IOS_PROVISIONING_PROFILE:?Configure the provisioning profile environment secret}"
        [[ "${IOS_TEAM_ID:-}" =~ ^[A-Z0-9]{10}$ ]] || fail 'Configure IOS_TEAM_ID with the Apple Team ID'
        [[ "${IOS_BUNDLE_ID:-}" =~ ^[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+$ ]] || fail 'Configure IOS_BUNDLE_ID with the registered explicit App ID'
        [[ "${GITHUB_RUN_NUMBER:-}" =~ ^[1-9][0-9]*$ && "${GITHUB_RUN_ATTEMPT:-}" =~ ^[1-9][0-9]?$ ]] ||
            fail 'Invalid GitHub Actions build sequence'
        major=$((1000 + GITHUB_RUN_NUMBER / 100))
        ((major <= 9999)) || fail 'Build number exceeds the version sequence range'
        build_number="$major.$((GITHUB_RUN_NUMBER % 100)).$GITHUB_RUN_ATTEMPT"

        mkdir -p "$release_dir"
        signing_dir="$(mktemp -d "$release_dir/signing.XXXXXX")"
        keychain="$signing_dir/signing.keychain-db"
        installed_profile=""
        cleanup_archive() {
            security delete-keychain "$keychain" >/dev/null 2>&1 || true
            if [[ -n "$installed_profile" ]]; then
                rm -f "$installed_profile"
            fi
            rm -rf "$signing_dir"
        }
        trap cleanup_archive EXIT

        printf '%s' "$IOS_DISTRIBUTION_P12" | base64 --decode > "$signing_dir/distribution.p12"
        printf '%s' "$IOS_PROVISIONING_PROFILE" | base64 --decode > "$signing_dir/distribution.mobileprovision"
        unset IOS_DISTRIBUTION_P12 IOS_PROVISIONING_PROFILE

        security cms -D -i "$signing_dir/distribution.mobileprovision" > "$signing_dir/profile.plist"
        profile_team="$(/usr/libexec/PlistBuddy -c 'Print :TeamIdentifier:0' "$signing_dir/profile.plist")"
        profile_app="$(/usr/libexec/PlistBuddy -c 'Print :Entitlements:application-identifier' "$signing_dir/profile.plist")"
        profile_uuid="$(/usr/libexec/PlistBuddy -c 'Print :UUID' "$signing_dir/profile.plist")"
        if [[ "$profile_team" != "$IOS_TEAM_ID" || "${profile_app#*.}" != "$IOS_BUNDLE_ID" ]]; then
            fail 'The provisioning profile does not match the configured team and bundle ID'
        fi
        [[ "$profile_uuid" =~ ^[0-9A-Fa-f-]{36}$ ]] || fail 'The provisioning profile has an invalid UUID'

        keychain_password="$(openssl rand -hex 24)"
        security create-keychain -p "$keychain_password" "$keychain"
        security set-keychain-settings -lut 7200 "$keychain"
        security unlock-keychain -p "$keychain_password" "$keychain"
        security import "$signing_dir/distribution.p12" -k "$keychain" -f pkcs12 \
            -P "$IOS_DISTRIBUTION_PASSWORD" -T /usr/bin/codesign -T /usr/bin/security
        unset IOS_DISTRIBUTION_PASSWORD
        security set-key-partition-list -S apple-tool:,apple: -s -k "$keychain_password" "$keychain" >/dev/null
        security list-keychains -d user -s "$keychain"

        profiles_dir="$HOME/Library/Developer/Xcode/UserData/Provisioning Profiles"
        mkdir -p "$profiles_dir"
        installed_profile="$profiles_dir/$profile_uuid.mobileprovision"
        cp "$signing_dir/distribution.mobileprovision" "$installed_profile"

        xcodebuild -version
        archive="$release_dir/Kush.xcarchive"
        xcodebuild -project iosApp/Kush.xcodeproj -scheme Kush -configuration Release \
            -destination 'generic/platform=iOS' -archivePath "$archive" \
            CODE_SIGN_STYLE=Manual CODE_SIGN_IDENTITY='Apple Distribution' \
            DEVELOPMENT_TEAM="$IOS_TEAM_ID" PROVISIONING_PROFILE_SPECIFIER="$profile_uuid" \
            PRODUCT_BUNDLE_IDENTIFIER="$IOS_BUNDLE_ID" CURRENT_PROJECT_VERSION="$build_number" archive

        options="$signing_dir/ExportOptions.plist"
        /usr/libexec/PlistBuddy \
            -c 'Add :method string app-store-connect' \
            -c 'Add :destination string export' \
            -c 'Add :signingStyle string manual' \
            -c 'Add :signingCertificate string Apple Distribution' \
            -c 'Add :manageAppVersionAndBuildNumber bool false' \
            -c 'Add :testFlightInternalTestingOnly bool false' \
            -c "Add :teamID string $IOS_TEAM_ID" \
            -c 'Add :provisioningProfiles dict' \
            -c "Add :provisioningProfiles:$IOS_BUNDLE_ID string $profile_uuid" "$options"
        xcodebuild -exportArchive -archivePath "$archive" -exportPath "$release_dir/export" -exportOptionsPlist "$options"
        test -s "$ipa"
        printf 'Signed and exported Kush build \`%s\`.\n' "$build_number" >> "$GITHUB_STEP_SUMMARY"
        ;;
    upload)
        : "${ASC_API_PRIVATE_KEY:?Configure the App Store Connect API private key environment secret}"
        [[ "${ASC_KEY_ID:-}" =~ ^[A-Z0-9]{10}$ ]] || fail 'Configure the App Store Connect API key ID'
        [[ "${ASC_ISSUER_ID:-}" =~ ^[0-9A-Fa-f-]{36}$ ]] || fail 'Configure the App Store Connect team API issuer ID'
        test -s "$ipa"
        private_keys_dir="$HOME/.appstoreconnect/private_keys"
        mkdir -p "$private_keys_dir"
        private_key="$private_keys_dir/AuthKey_$ASC_KEY_ID.p8"
        trap 'rm -f "$private_key"' EXIT
        printf '%s' "$ASC_API_PRIVATE_KEY" | base64 --decode > "$private_key"
        unset ASC_API_PRIVATE_KEY
        xcrun altool --upload-app --type ios --file "$ipa" --apiKey "$ASC_KEY_ID" --apiIssuer "$ASC_ISSUER_ID"
        printf '%s\n' 'Upload sent to App Store Connect for processing.' >> "$GITHUB_STEP_SUMMARY"
        ;;
    *) fail 'Use archive or upload' ;;
esac
