#!/bin/sh
# Prints the key that encrypts two-factor secrets, creating it in .env when it is missing.
# An existing key is never replaced: secrets saved with it could no longer be read.
set -eu

env_file="${1:-.env}"
name=APP_2FA_ENCRYPTION_KEY

if [ ! -f "$env_file" ]; then
    (umask 077 && : > "$env_file")
fi

key=$(sed -n "s/^$name=//p" "$env_file" | tail -n 1)
if [ -z "$key" ]; then
    key=$(head -c 32 /dev/urandom | base64)
    # Written in place, so the file keeps its permissions.
    other_lines=$(grep -v "^$name=" "$env_file" || true)
    printf '%s\n%s=%s\n' "$other_lines" "$name" "$key" > "$env_file"
    echo "Created $name in $env_file. Keep it: two-factor sign-in needs it." >&2
fi

printf '%s\n' "$key"
