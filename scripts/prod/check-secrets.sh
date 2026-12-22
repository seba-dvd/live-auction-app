#!/usr/bin/env bash
# Fails if a production secret is missing, weak, reused or copied from .env.example.
# Runs as the "secrets-check" service of docker-compose.prod.yml, before MySQL and therefore before every service.
# Prints variable names only, never values.
#   usage: check-secrets.sh <path to .env.example>     (the secrets are read from the environment)
set -euo pipefail

example_file="${1:?usage: check-secrets.sh <path to .env.example>}"
if [ ! -f "$example_file" ]; then
  echo "secrets-check: $example_file not found, cannot compare with the development values" >&2
  exit 1
fi

secrets=(MYSQL_ROOT_PASSWORD USER_DB_PASSWORD AUCTION_DB_PASSWORD JWT_SECRET INTERNAL_API_KEY)
min_length=32   # also the minimum HS256 key size, in bytes
failed=0
declare -A used_by=()

fail() { echo "secrets-check: $1" >&2; failed=1; }

# Every value of .env.example, whatever its key: a development value is not allowed under another name either.
declare -A example_values=()
while IFS= read -r line || [ -n "$line" ]; do
  line="${line%$'\r'}"
  if [[ "$line" =~ ^[A-Z_]+=(.+)$ ]]; then example_values["${BASH_REMATCH[1]}"]=1; fi
done < "$example_file"

for name in "${secrets[@]}"; do
  value="${!name:-}"
  if [ -z "$value" ]; then
    fail "$name is missing"
    continue
  fi
  if [ -n "${example_values[$value]:-}" ]; then
    fail "$name has a development value from .env.example"
  elif [ "${#value}" -lt "$min_length" ]; then
    fail "$name is shorter than $min_length characters"
  fi
  if [ -n "${used_by[$value]:-}" ]; then fail "$name has the same value as ${used_by[$value]}"; fi
  used_by[$value]="$name"
done

if [ "$failed" -ne 0 ]; then
  echo "secrets-check: production will not start. Generate the values with scripts/prod/generate-env.sh" >&2
  exit 1
fi
echo "secrets-check: ok"
