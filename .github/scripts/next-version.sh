#!/usr/bin/env bash
# Computes the next semantic version for mcphone-modern-ui releases.
# Usage: next-version.sh <current> <bump: current|patch|minor|major|promote|custom> <channel: release|beta|alpha> [custom_version]
set -euo pipefail

CURRENT="${1:?Usage: next-version.sh <current> <bump> <channel> [custom]}"
BUMP="${2:?}"
CHANNEL="${3:?}"
CUSTOM="${4:-}"

die() { printf '::error::%s\n' "$1" >&2; exit 1; }

BASE="${CURRENT%%-*}"
SUFFIX="${CURRENT#"$BASE"}"
printf '%s' "$BASE" | grep -qE '^[0-9]+\.[0-9]+\.[0-9]+$' \
  || die "Current version '$CURRENT' is not valid semver (x.y.z or x.y.z-suffix)"

case "$CHANNEL" in
  release) NEWRANK=3 ;;
  beta)    NEWRANK=2 ;;
  alpha)   NEWRANK=1 ;;
  *) die "Unknown release channel: $CHANNEL" ;;
esac

CUR_CH=""; CUR_N=0; CURRANK=3
if [ -n "$SUFFIX" ]; then
  if printf '%s' "$SUFFIX" | grep -qE '^-(alpha|beta)\.[0-9]+$'; then
    CUR_CH="${SUFFIX#-}"; CUR_CH="${CUR_CH%%.*}"
    CUR_N="${SUFFIX##*.}"
    case "$CUR_CH" in beta) CURRANK=2 ;; alpha) CURRANK=1 ;; esac
  else
    CURRANK=1
  fi
fi

if [ "$BUMP" = "current" ]; then
  if [ "$CHANNEL" = "release" ]; then
    printf '%s\n' "$BASE"
  elif [ -n "$SUFFIX" ]; then
    printf '%s\n' "$CURRENT"
  else
    printf '%s-%s.1\n' "$BASE" "$CHANNEL"
  fi
  exit 0
fi

if [ "$BUMP" = "custom" ]; then
  [ -n "$CUSTOM" ] || die "custom_version is required when bump=custom"
  printf '%s' "$CUSTOM" | grep -qE '^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$' \
    || die "custom_version='$CUSTOM' must match x.y.z or x.y.z-suffix (e.g. 0.2.0 or 0.2.0-beta.1)"
  printf '%s\n' "$CUSTOM"
  exit 0
fi

if [ "$BUMP" = "promote" ]; then
  [ -n "$SUFFIX" ] || die "Current version '$CURRENT' has no prerelease suffix to promote"
  [ "$CHANNEL" = "release" ] || die "promote requires release_type=release (got $CHANNEL)"
fi

if [ -n "$SUFFIX" ]; then
  NEWBASE="$BASE"
  [ "$NEWRANK" -ge "$CURRANK" ] \
    || die "Cannot downgrade channel from $CURRENT to $CHANNEL; use custom to start a new base"
else
  IFS=. read -r MA MI PA <<< "$BASE"
  case "$BUMP" in
    major) MA=$((MA + 1)); MI=0; PA=0 ;;
    minor) MI=$((MI + 1)); PA=0 ;;
    patch) PA=$((PA + 1)) ;;
    *) die "Unknown bump type: $BUMP" ;;
  esac
  NEWBASE="$MA.$MI.$PA"
fi

if [ "$CHANNEL" = "release" ]; then
  printf '%s\n' "$NEWBASE"
else
  if [ "$CHANNEL" = "$CUR_CH" ]; then N=$((CUR_N + 1)); else N=1; fi
  printf '%s-%s.%s\n' "$NEWBASE" "$CHANNEL" "$N"
fi
