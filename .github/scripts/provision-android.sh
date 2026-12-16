#!/usr/bin/env bash
set -euo pipefail

# Hosted runners may have an SDK but no sdkmanager on PATH. Use the same
# command-line tools for every image, including minor API level support.
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK root is required}}
tools=$(mktemp -d "$RUNNER_TEMP/android-tools.XXXXXX")
curl -fsSL --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip -o "$tools/sdk.zip"
echo "c71a5ad028f8cd0ed744b0876beb0007f93d082a7ba3e215685bb2b6420da9d3  $tools/sdk.zip" | sha256sum -c -
unzip -q "$tools/sdk.zip" -d "$tools"
manager="$tools/cmdline-tools/bin/sdkmanager"
packages=('platforms;android-37.0' 'platforms;android-37.2' 'build-tools;36.0.0' 'build-tools;37.0.0'
          'ndk;25.2.9519653' 'ndk;27.0.12077973')
"$manager" --sdk_root="$sdk" --install "${packages[@]}"
for package in "${packages[@]}"; do
    dir="$sdk/${package/;/\/}"
    test -s "$dir/package.xml" || { echo "::error::Missing metadata for $package"; exit 1; }
    case "$package" in
        platforms*) test -s "$dir/android.jar" ;;
        build-tools*) test -x "$dir/apksigner"; test -x "$dir/aapt2" ;;
        ndk*) test -x "$dir/ndk-build"
              grep -Fx "Pkg.Revision = ${package#*;}" "$dir/source.properties" ;;
    esac
done
printf 'ANDROID_HOME=%s\nANDROID_SDK_ROOT=%s\nANDROID_NDK_HOME=%s/ndk/27.0.12077973\n' "$sdk" "$sdk" "$sdk" >> "$GITHUB_ENV"
