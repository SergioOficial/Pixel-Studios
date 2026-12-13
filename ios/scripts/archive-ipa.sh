#!/bin/bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
: "${APPLE_TEAM_ID:?Define APPLE_TEAM_ID con el Team ID de Apple Developer}"
xcodegen generate --spec ios/project.yml
xcodebuild -project ios/AdoPets.xcodeproj -scheme AdoPets -configuration Release -destination "generic/platform=iOS" -archivePath "$ROOT/build/ios/ADO-Pets.xcarchive" -allowProvisioningUpdates DEVELOPMENT_TEAM="$APPLE_TEAM_ID" PRODUCT_BUNDLE_IDENTIFIER="com.sergiodev.adopets.ios" CODE_SIGN_STYLE=Automatic archive
xcodebuild -exportArchive -archivePath "$ROOT/build/ios/ADO-Pets.xcarchive" -exportPath "$ROOT/build/ios/export" -exportOptionsPlist ios/Signing/ExportOptions-AppStore.plist -allowProvisioningUpdates
echo "IPA generado en build/ios/export/"
