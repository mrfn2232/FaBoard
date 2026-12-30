#!/usr/bin/env bash
# Run on the owner's trusted machine. Passwords are read without echo.
set -euo pipefail
test $# -eq 1 || { echo "Usage: bash tools/configure_release_secrets.sh /path/to/original.jks"; exit 1; }
key="$1";test -f "$key"; repo=mrfn2232/FaBoard
gh auth status
read -r -s -p "Original keystore password: " store; echo
read -r -s -p "Original key password (Enter if same): " pw; echo
pw="${pw:-$store}"
# Verify the selected keystore before saving it.
fingerprint="$(FABOARD_LOCAL_STORE="$store" LC_ALL=C keytool -list -v -keystore "$key" -storepass:env FABOARD_LOCAL_STORE -alias parsvoice | awk '/SHA256:/{gsub(/:/,"",$NF);print tolower($NF);exit}')"
[[ "$fingerprint" = '6f1a4354a0dc2e46aa819d026259214027887cab5e1fb13c44eacba7aac02656' ]] || { echo "Wrong signing certificate; abort."; exit 1; }
base64 < "$key" | tr -d '\n' | gh secret set FABOARD_KEYSTORE_B64 --repo "$repo"
printf '%s' "$store" | gh secret set FABOARD_STORE_PASS --repo "$repo"
printf '%s' "$pw" | gh secret set FABOARD_KEY_PASS --repo "$repo"
unset store pw
echo "Secrets configured. Do not share the original key."
