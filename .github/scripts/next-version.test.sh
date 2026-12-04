#!/usr/bin/env bash
set -uo pipefail
cd "$(dirname "$0")"
S=./next-version.sh
PASS=0; FAIL=0

ok() {
  local want="$1"; shift
  local got; got=$(bash "$S" "$@" 2>/dev/null)
  if [ "$got" = "$want" ]; then
    PASS=$((PASS + 1))
  else
    FAIL=$((FAIL + 1))
    printf '  FAIL: %s -> got %s, want %s\n' "$*" "${got:-<error>}" "$want"
  fi
}

no() {
  local why="$1"; shift
  if bash "$S" "$@" >/dev/null 2>&1; then
    FAIL=$((FAIL + 1))
    printf '  FAIL (expected error): %s (%s)\n' "$why" "$*"
  else
    PASS=$((PASS + 1))
  fi
}

ok 0.1.0         0.1.0         current release
ok 0.1.0-beta.1  0.1.0         current beta
ok 0.1.0-alpha.1 0.1.0-alpha.1 current alpha
ok 0.1.0         0.1.0-beta.1  current release

ok 0.1.1         0.1.0         patch   release
ok 0.2.0         0.1.0         minor   release
ok 1.0.0         0.1.0         major   release

ok 0.1.1-alpha.1 0.1.0         patch   alpha
ok 0.1.1-alpha.2 0.1.1-alpha.1 patch   alpha
ok 0.1.1-beta.1  0.1.1-alpha.2 patch   beta
ok 0.1.1-beta.2  0.1.1-beta.1  minor   beta
ok 0.1.1         0.1.1-beta.2  promote release

ok 0.5.0         0.1.0         custom  release 0.5.0
ok 0.5.0-rc.1    0.1.0         custom  beta    0.5.0-rc.1

no 'downgrade beta->alpha' 0.1.1-beta.2 patch   alpha
no 'promote stable'        0.1.0        promote release
no 'promote with beta'     0.1.1-beta.1 promote beta
no 'custom missing'        0.1.0        custom  release
no 'custom bad format'     0.1.0        custom  release v0.2.0
no 'bad current'           0.1          patch   release
no 'bad channel'           0.1.0        patch   nightly

if [ "$FAIL" != "0" ]; then
  printf '::error::next-version tests failed: %d/%d\n' "$FAIL" "$((PASS + FAIL))"
  exit 1
fi
printf 'next-version tests passed: %d assertions\n' "$PASS"
