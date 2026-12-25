#!/usr/bin/env sh
set -eu

VERSION="9.9.3"
DIST="gradle-${VERSION}-bin.zip"
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/nova-wrapper"
INSTALL_DIR="${BASE}/gradle-${VERSION}"
GRADLE_BIN="${INSTALL_DIR}/bin/gradle"

if [ ! -x "$GRADLE_BIN" ]; then
  mkdir -p "$BASE"
  ZIP_PATH="${BASE}/${DIST}"
  URL="https://services.gradle.org/distributions/${DIST}"
  if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
    echo "NOVA needs curl and unzip to bootstrap Gradle ${VERSION}." >&2
    exit 1
  fi
  echo "Downloading Gradle ${VERSION}..."
  curl -fsSL "$URL" -o "$ZIP_PATH"
  curl -fsSL "${URL}.sha256" -o "${ZIP_PATH}.sha256"
  EXPECTED="$(tr -d '[:space:]' < "${ZIP_PATH}.sha256")"
  if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL="$(sha256sum "$ZIP_PATH" | awk '{print $1}')"
  else
    ACTUAL="$(shasum -a 256 "$ZIP_PATH" | awk '{print $1}')"
  fi
  if [ "$EXPECTED" != "$ACTUAL" ]; then
    echo "Gradle distribution checksum mismatch." >&2
    rm -f "$ZIP_PATH" "${ZIP_PATH}.sha256"
    exit 1
  fi
  unzip -q "$ZIP_PATH" -d "$BASE"
  rm -f "$ZIP_PATH" "${ZIP_PATH}.sha256"
fi

exec "$GRADLE_BIN" "$@"
