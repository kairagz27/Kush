#!/usr/bin/env bash
set -euo pipefail

case "${1:-}" in
    debug) variant=debug; channel=ci-debug ;;
    signed) variant=release; channel=signed ;;
    *) printf 'Expected debug or signed\n' >&2; exit 1 ;;
esac

version="$(sed -n 's/^kushVersion=//p' gradle.properties)-preview"
version_code="$(sed -n 's/^kushPreviewVersionCode=//p' gradle.properties)"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+-preview$ && "$version_code" =~ ^[1-9][0-9]*$ ]]
sha="$(git rev-parse HEAD)"
build_tools="${ANDROID_HOME:?}/build-tools/35.0.0"
apk="composeApp/build/outputs/apk/$variant/composeApp-$variant.apk"
output_dir="${RUNNER_TEMP:?}/kush-android-preview"
filename="Kush-$version-${sha:0:7}-android-$channel.apk"

badging="$("$build_tools/aapt" dump badging "$apk")"
package="$(printf '%s\n' "$badging" | sed -n '/^package: /p')"
[[ "$package" == "package: name='kz.kush.preview' versionCode='$version_code' versionName='$version'"* ]]
cert="$("$build_tools/apksigner" verify --print-certs "$apk" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')"
[[ "$cert" =~ ^[0-9a-f]{64}$ ]]

if [[ "$variant" == release ]]; then
    expected="$(printf '%s' "${KUSH_PREVIEW_CERT_SHA256:?Configure the trusted certificate fingerprint}" | tr -d '[:space:]:' | tr '[:upper:]' '[:lower:]')"
    if [[ "$cert" != "$expected" ]]; then
        printf '::error::The signed Preview does not match the trusted certificate fingerprint\n' >&2
        exit 1
    fi
fi

mkdir -p "$output_dir"
cp "$apk" "$output_dir/$filename"
(cd "$output_dir" && sha256sum "$filename" > "$filename.sha256")
{
    printf '%s\n' "$package"
    printf 'Git commit: %s\n' "$sha"
    printf 'Signing certificate SHA-256: %s\n' "$cert"
} > "$output_dir/$filename.txt"
printf 'Built `%s` with signing certificate `%s`.\n' "$filename" "$cert" >> "$GITHUB_STEP_SUMMARY"
