#!/bin/sh
# Prints a secret from .env, creating a random one when it is missing.
# An existing value is never replaced: data saved with it could no longer be read.
# Usage: ensure-secret.sh NAME [ENV_FILE]
set -eu

name="$1"
env_file="${2:-.env}"

if [ ! -f "$env_file" ]; then
    (umask 077 && : > "$env_file")
fi

value=$(sed -n "s/^$name=//p" "$env_file" | tail -n 1)
if [ -z "$value" ]; then
    value=$(head -c 32 /dev/urandom | base64)
    # Written in place, so the file keeps its permissions.
    other_lines=$(grep -v "^$name=" "$env_file" || true)
    printf '%s\n%s=%s\n' "$other_lines" "$name" "$value" > "$env_file"
    echo "Created $name in $env_file. Keep it." >&2
fi

printf '%s\n' "$value"
