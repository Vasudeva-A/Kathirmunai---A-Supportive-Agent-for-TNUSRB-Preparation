#!/usr/bin/env bash
# Kathirmunai (கதிர்முனை) - Disk space usage report (POSIX / Git Bash / Linux / macOS)
# Usage: ./scripts/report-space.sh [--markdown]

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MARKDOWN=0
if [[ "${1:-}" == "--markdown" ]]; then
  MARKDOWN=1
fi

size_kb() {
  local target="$1"
  if [[ -e "$target" ]]; then
    du -sk "$target" 2>/dev/null | awk '{print $1}'
  else
    echo 0
  fi
}

fmt_kb() {
  local kb="$1"
  awk -v k="$kb" 'BEGIN {
    if (k >= 1048576) printf "%.2f GB", k/1048576;
    else if (k >= 1024) printf "%.2f MB", k/1024;
    else printf "%d KB", k;
  }'
}

TOTAL_KB="$(size_kb "$PROJECT_ROOT")"
TOOLS_KB="$(size_kb "$PROJECT_ROOT/.tools")"
CACHE_KB="$(size_kb "$PROJECT_ROOT/.cache")"
MODELS_KB="$(size_kb "$PROJECT_ROOT/models")"
GIT_KB="$(size_kb "$PROJECT_ROOT/.git")"

BUILD_KB=0
while IFS= read -r d; do
  [[ -z "$d" ]] && continue
  s="$(size_kb "$d")"
  BUILD_KB=$((BUILD_KB + s))
done < <(find "$PROJECT_ROOT" -type d -name build \
  -not -path "$PROJECT_ROOT/.tools/*" \
  -not -path "$PROJECT_ROOT/.cache/*" 2>/dev/null)

OTHER_KB=$((TOTAL_KB - TOOLS_KB - CACHE_KB - MODELS_KB - BUILD_KB - GIT_KB))
if (( OTHER_KB < 0 )); then OTHER_KB=0; fi

TS="$(date '+%Y-%m-%d %H:%M:%S %z')"

if [[ "$MARKDOWN" -eq 1 ]]; then
  echo "| Folder | Size |"
  echo "|---|---:|"
  echo "| \`.tools/\` (portable JDK, Android SDK, Gradle) | $(fmt_kb "$TOOLS_KB") |"
  echo "| \`.cache/\` (Gradle, Android, tool caches) | $(fmt_kb "$CACHE_KB") |"
  echo "| \`models/\` (offline AI models) | $(fmt_kb "$MODELS_KB") |"
  echo "| \`build/\` (all project build outputs) | $(fmt_kb "$BUILD_KB") |"
  echo "| \`.git/\` (repository metadata) | $(fmt_kb "$GIT_KB") |"
  echo "| Source, scripts & docs | $(fmt_kb "$OTHER_KB") |"
  echo "| **Total project folder** | **$(fmt_kb "$TOTAL_KB")** |"
  echo ""
  echo "_Generated on $TS by \`scripts/report-space.sh\`._"
else
  echo "Kathirmunai Disk Usage Report ($TS)"
  printf "  .tools/ : %12s\n" "$(fmt_kb "$TOOLS_KB")"
  printf "  .cache/ : %12s\n" "$(fmt_kb "$CACHE_KB")"
  printf "  models/ : %12s\n" "$(fmt_kb "$MODELS_KB")"
  printf "  build/  : %12s\n" "$(fmt_kb "$BUILD_KB")"
  printf "  .git/   : %12s\n" "$(fmt_kb "$GIT_KB")"
  printf "  Other   : %12s\n" "$(fmt_kb "$OTHER_KB")"
  printf "  TOTAL   : %12s\n" "$(fmt_kb "$TOTAL_KB")"
fi
