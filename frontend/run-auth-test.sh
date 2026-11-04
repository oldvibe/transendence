#!/usr/bin/env sh
set -eu

if [ "$#" -ne 1 ]; then
  printf 'Usage: %s "test case name"\n' "$0" >&2
  exit 1
fi

exec ./node_modules/.bin/ng test \
  --watch=false \
  --include=src/app/core/auth/auth.service.spec.ts \
  --filter="$1"
