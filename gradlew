#!/usr/bin/env sh
set -eu
APP_HOME="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
PROP="$APP_HOME/gradle/wrapper/gradle-wrapper.properties"
URL="$(sed -n 's/^distributionUrl=//p' "$PROP" | sed 's/\\:/\:/g')"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST_DIR="$GRADLE_USER_HOME/wrapper/manual"
GRADLE_DIR="$DIST_DIR/gradle-8.9"
mkdir -p "$DIST_DIR"
if [ ! -x "$GRADLE_DIR/bin/gradle" ]; then
  echo "Mengunduh Gradle 8.9..."
  if command -v curl >/dev/null 2>&1; then curl -fL "$URL" -o "$DIST_DIR/gradle.zip"
  elif command -v wget >/dev/null 2>&1; then wget -O "$DIST_DIR/gradle.zip" "$URL"
  else echo "Pasang curl atau wget terlebih dahulu."; exit 1; fi
  unzip -q -o "$DIST_DIR/gradle.zip" -d "$DIST_DIR"
  rm -f "$DIST_DIR/gradle.zip"
fi
exec "$GRADLE_DIR/bin/gradle" -p "$APP_HOME" "$@"
