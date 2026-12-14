#!/usr/bin/env bash
set -euo pipefail
umask 077
repo=sargteapot/Fw-Satisfy
dir="$HOME/.fw-signing/fw-satisfy"
for cmd in gh keytool openssl gpg base64 tar; do command -v "$cmd" >/dev/null || { echo "Missing $cmd"; exit 1; }; done
gh auth status >/dev/null
command -v bash >/dev/null
releases=$(gh release list --repo "$repo" --limit 1)
secrets=$(gh secret list --repo "$repo")
variables=$(gh variable list --repo "$repo")
test -z "$releases" || { echo "Existing release: recover original identity instead."; exit 1; }
if grep -q '^FW_SATISFY_' <<< "$secrets" || grep -q '^FW_SATISFY_CERT_SHA256' <<< "$variables"; then echo "Existing signing configuration: stop and recover."; exit 1; fi
test ! -e "$dir" || { echo "Existing local signing directory: do not replace it."; exit 1; }
mkdir -p "$HOME/.fw-signing"
mkdir -m 700 "$dir"
cd "$dir"
openssl rand -hex 32 > key-password
openssl rand -hex 32 > recovery-password
export FW_SATISFY_PASS="$(cat key-password)"
keytool -genkeypair -keystore fw-satisfy.p12 -storetype PKCS12 -storepass:env FW_SATISFY_PASS -keypass:env FW_SATISFY_PASS -alias fw-satisfy -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=FW Satisfy,O=Ford Walls,C=NZ'
keytool -exportcert -keystore fw-satisfy.p12 -storepass:env FW_SATISFY_PASS -alias fw-satisfy | openssl dgst -sha256 -r | cut -d ' ' -f 1 > certificate-sha256
tar -cf - fw-satisfy.p12 key-password certificate-sha256 | gpg --batch --yes --pinentry-mode loopback --passphrase-file recovery-password --symmetric --cipher-algo AES256 --output fw-satisfy-recovery.tar.gpg
gpg --batch --pinentry-mode loopback --passphrase-file recovery-password --decrypt fw-satisfy-recovery.tar.gpg | tar -tf -
base64 -w0 fw-satisfy.p12 | gh secret set FW_SATISFY_KEYSTORE_B64 --repo "$repo"
gh secret set FW_SATISFY_KEY_PASSWORD --repo "$repo" < key-password
gh variable set FW_SATISFY_CERT_SHA256 --repo "$repo" --body "$(cat certificate-sha256)"
unset FW_SATISFY_PASS
echo "Permanent identity configured. Public certificate SHA-256:"
cat certificate-sha256
echo "PRIVATE local recovery files: $dir"
echo "Back up encrypted recovery archive to private vault, and keep recovery-password in a separate secure location. Never paste either here. No APK was published."
