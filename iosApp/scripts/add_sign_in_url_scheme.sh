#!/bin/sh
# Xcode build step: Google's sign-in page sends the person back to the app through a URL scheme, the
# REVERSED_CLIENT_ID from GoogleService-Info.plist. That file is not in git, so the scheme is copied into the
# built app's Info.plist here instead of being typed into Anicca/Info.plist.
set -e
firebase_file="$SRCROOT/Anicca/GoogleService-Info.plist"
info="$TARGET_BUILD_DIR/$INFOPLIST_PATH"
if [ ! -f "$firebase_file" ]; then
  echo "warning: No Anicca/GoogleService-Info.plist, so Google sign-in will not work in this build"
  exit 0
fi
scheme=$(/usr/libexec/PlistBuddy -c "Print :REVERSED_CLIENT_ID" "$firebase_file")
/usr/libexec/PlistBuddy -c "Delete :CFBundleURLTypes" "$info" 2>/dev/null || true
/usr/libexec/PlistBuddy \
  -c "Add :CFBundleURLTypes array" \
  -c "Add :CFBundleURLTypes:0 dict" \
  -c "Add :CFBundleURLTypes:0:CFBundleURLSchemes array" \
  -c "Add :CFBundleURLTypes:0:CFBundleURLSchemes:0 string $scheme" \
  "$info"
