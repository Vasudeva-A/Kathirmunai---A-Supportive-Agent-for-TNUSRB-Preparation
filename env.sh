#!/usr/bin/env bash
# Kathirmunai (கதிர்முனை) - Session-only portable environment setup (POSIX / Git Bash / Linux / macOS)
# Usage: source ./env.sh
# Does NOT modify global shell profiles or user-level folders.

KATHIRMUNAI_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

mkdir -p \
  "$KATHIRMUNAI_ROOT/.tools" \
  "$KATHIRMUNAI_ROOT/.cache/gradle" \
  "$KATHIRMUNAI_ROOT/.cache/android" \
  "$KATHIRMUNAI_ROOT/.cache/home" \
  "$KATHIRMUNAI_ROOT/.cache/temp" \
  "$KATHIRMUNAI_ROOT/.cache/pip" \
  "$KATHIRMUNAI_ROOT/.cache/npm" \
  "$KATHIRMUNAI_ROOT/.cache/xdg/cache" \
  "$KATHIRMUNAI_ROOT/.cache/xdg/data" \
  "$KATHIRMUNAI_ROOT/.cache/xdg/config" \
  "$KATHIRMUNAI_ROOT/models"

export KATHIRMUNAI_ROOT
export JAVA_HOME="$KATHIRMUNAI_ROOT/.tools/jdk-17"
export ANDROID_HOME="$KATHIRMUNAI_ROOT/.tools/android-sdk"
export ANDROID_SDK_ROOT="$KATHIRMUNAI_ROOT/.tools/android-sdk"
export GRADLE_HOME="$KATHIRMUNAI_ROOT/.tools/gradle-8.13"

# Pin ALL caches and user-level tool state inside the project folder
export GRADLE_USER_HOME="$KATHIRMUNAI_ROOT/.cache/gradle"
export ANDROID_USER_HOME="$KATHIRMUNAI_ROOT/.cache/android"
export ANDROID_EMULATOR_HOME="$KATHIRMUNAI_ROOT/.cache/android/emulator"
export ANDROID_AVD_HOME="$KATHIRMUNAI_ROOT/.cache/android/avd"
export PIP_CACHE_DIR="$KATHIRMUNAI_ROOT/.cache/pip"
export NPM_CONFIG_CACHE="$KATHIRMUNAI_ROOT/.cache/npm"
export XDG_CACHE_HOME="$KATHIRMUNAI_ROOT/.cache/xdg/cache"
export XDG_DATA_HOME="$KATHIRMUNAI_ROOT/.cache/xdg/data"
export XDG_CONFIG_HOME="$KATHIRMUNAI_ROOT/.cache/xdg/config"
export TMPDIR="$KATHIRMUNAI_ROOT/.cache/temp"
export JAVA_TOOL_OPTIONS="-Duser.home=$KATHIRMUNAI_ROOT/.cache/home -Djava.io.tmpdir=$KATHIRMUNAI_ROOT/.cache/temp"

export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$GRADLE_HOME/bin:$PATH"

export DO_NOT_TRACK=1

echo "[Kathirmunai] Portable session environment loaded."
echo "  Project Root     : $KATHIRMUNAI_ROOT"
echo "  JAVA_HOME        : $JAVA_HOME"
echo "  ANDROID_HOME     : $ANDROID_HOME"
echo "  GRADLE_USER_HOME : $GRADLE_USER_HOME"
echo "  ANDROID_USER_HOME: $ANDROID_USER_HOME"
