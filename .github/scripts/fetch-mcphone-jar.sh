#!/usr/bin/env bash
# Resolves the MCphone host JAR for a given build target into platforms/<target>/libs/.
# Priority:
#   1. Already present locally (or restored from Actions cache) -> reuse as-is.
#   2. Download from latest GitHub Releases:
#        - november521/mcphone (official upstream)
#        - Beijingdragon233/mcphone_fabric (26.x / community ports)
#   3. Fallback: shallow-clone the source repo that owns platforms/<target> and build
#      the MCphone JAR from source (used for unreleased upstream targets like 1.21.11-*).
set -euo pipefail

TARGET="${1:?Usage: fetch-mcphone-jar.sh <target>}"
REPO_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
LIBS_DIR="${REPO_ROOT}/platforms/${TARGET}/libs"
mkdir -p "$LIBS_DIR"

existing=$(find "$LIBS_DIR" -maxdepth 1 -type f -name 'mcphone-*.jar' | head -n 1 || true)
if [ -n "$existing" ]; then
  echo "Reusing existing MCphone jar: $existing"
  exit 0
fi

AUTH_ARGS=()
if [ -n "${GH_TOKEN:-}" ]; then
  AUTH_ARGS=(-H "Authorization: Bearer ${GH_TOKEN}")
fi

try_download_from_release() {
  local repo="$1"
  local api_url="https://api.github.com/repos/${repo}/releases/latest"
  local json
  if ! json=$(curl -fsSL -H "Accept: application/vnd.github+json" "${AUTH_ARGS[@]}" "$api_url" 2>/dev/null); then
    echo "Notice: could not query latest release of ${repo}" >&2
    return 1
  fi

  local match
  match=$(printf '%s' "$json" | jq -r --arg t "$TARGET" '
    .assets[]?
    | select(.name | test("^mcphone-.*-" + ($t | gsub("\\."; "\\\\.")) + "\\.jar$"))
    | "\(.name)\t\(.browser_download_url)"
  ' | head -n 1 || true)

  if [ -z "$match" ]; then
    return 1
  fi

  local name url
  IFS=$'\t' read -r name url <<< "$match"
  echo "Downloading ${name} from ${repo} latest release..."
  curl -fsSL -L "${AUTH_ARGS[@]}" -o "${LIBS_DIR}/${name}" "$url"
  ls -lh "${LIBS_DIR}/${name}"
  return 0
}

# 1. Official upstream release first, then community 26.x fork release
if try_download_from_release "november521/mcphone"; then
  exit 0
fi
if try_download_from_release "Beijingdragon233/mcphone_fabric"; then
  exit 0
fi

# 2. Fallback: build MCphone from source for unreleased targets (e.g. 1.21.11-fabric / 1.21.11-neoforge)
try_build_from_source() {
  local repo="$1"
  local branch="$2"
  local check_url="https://api.github.com/repos/${repo}/contents/platforms/${TARGET}?ref=${branch}"
  if ! curl -fsSL -H "Accept: application/vnd.github+json" "${AUTH_ARGS[@]}" "$check_url" >/dev/null 2>&1; then
    return 1
  fi

  local tmpdir
  tmpdir=$(mktemp -d)
  trap 'rm -rf "$tmpdir"' RETURN

  echo "No published release asset for ${TARGET}; building MCphone from ${repo}@${branch}..."
  git clone --depth 1 --branch "$branch" "https://github.com/${repo}.git" "$tmpdir/mcphone"

  local mcphone_ver
  mcphone_ver=$(grep -E '^mod_version=' "$tmpdir/mcphone/gradle.properties" | cut -d= -f2- | tr -d '[:space:]')
  local target_java
  target_java=$(jq -r --arg t "$TARGET" '.[$t].java // 21' "$tmpdir/mcphone/versions/targets.json" 2>/dev/null || echo 21)

  # Match MCphone Gradle JVM requirement (1.20.1-fabric uses Gradle 9.7.1 -> JDK 21)
  local gradle_java="$target_java"
  if [ "$TARGET" = "1.20.1-fabric" ]; then
    gradle_java=21
  fi

  local java_home_var="JAVA_HOME_${gradle_java}_X64"
  local build_java_home="${!java_home_var:-${JAVA_HOME:-}}"
  if [ -z "$build_java_home" ]; then
    echo "::error::JAVA_HOME for Java ${gradle_java} is not set while building MCphone ${TARGET}" >&2
    return 1
  fi

  local from_env=""
  for v in JAVA_HOME_17_X64 JAVA_HOME_21_X64 JAVA_HOME_25_X64; do
    if [ -n "${!v:-}" ]; then
      from_env="${from_env:+${from_env},}${v}"
    fi
  done

  (
    cd "$tmpdir/mcphone/platforms/${TARGET}"
    chmod +x ./gradlew
    JAVA_HOME="$build_java_home" ./gradlew assemble --no-daemon \
      ${from_env:+"-Porg.gradle.java.installations.fromEnv=${from_env}"}
  )

  local built_jar="$tmpdir/mcphone/platforms/${TARGET}/build/libs/mcphone-${mcphone_ver}.jar"
  if [ ! -f "$built_jar" ]; then
    built_jar=$(find "$tmpdir/mcphone/platforms/${TARGET}/build/libs" -maxdepth 1 -type f -name 'mcphone-*.jar' \
      ! -name '*-sources.jar' ! -name '*-dev.jar' ! -name '*-slim.jar' | head -n 1 || true)
  fi
  if [ -z "$built_jar" ] || [ ! -f "$built_jar" ]; then
    echo "::error::Failed to locate built MCphone jar for ${TARGET}" >&2
    ls -la "$tmpdir/mcphone/platforms/${TARGET}/build/libs" >&2 || true
    return 1
  fi

  local out_jar="${LIBS_DIR}/mcphone-${mcphone_ver}-${TARGET}.jar"
  cp "$built_jar" "$out_jar"
  ls -lh "$out_jar"
  return 0
}

if try_build_from_source "november521/mcphone" "main"; then
  exit 0
fi
if try_build_from_source "Beijingdragon233/mcphone_fabric" "port/26.x-unified"; then
  exit 0
fi

echo "::error::Could not resolve MCphone jar for target '${TARGET}' from GitHub Releases or upstream source." >&2
exit 1
