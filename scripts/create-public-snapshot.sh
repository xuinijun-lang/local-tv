#!/usr/bin/env sh
set -eu

target="${1:-../local-tv-public}"
author_name="${PUBLIC_GIT_NAME:-Local TV Maintainers}"
author_email="${PUBLIC_GIT_EMAIL:-maintainer@example.com}"

say() {
  printf '%s\n' "$*"
}

if ! command -v git >/dev/null 2>&1; then
  say "missing command: git"
  exit 1
fi

if ! command -v tar >/dev/null 2>&1; then
  say "missing command: tar"
  exit 1
fi

if [ -e "$target" ] && [ "$(find "$target" -mindepth 1 -maxdepth 1 | wc -l)" -ne 0 ]; then
  say "target exists and is not empty: $target"
  say "choose an empty directory, or remove/review it yourself first"
  exit 1
fi

mkdir -p "$target"

tmp_files="$(mktemp)"
trap 'rm -f "$tmp_files"' EXIT

git ls-files -co --exclude-standard -z >"$tmp_files"

if [ ! -s "$tmp_files" ]; then
  say "no publishable files found"
  exit 1
fi

tar --null -cf - --files-from "$tmp_files" | tar -xf - -C "$target"

find "$target" -type d -exec chmod 755 {} +
find "$target" -type f -exec chmod 644 {} +
find "$target" -type f -name "*.sh" -exec chmod 755 {} +
if [ -f "$target/gradlew" ]; then
  chmod 755 "$target/gradlew"
fi

git -C "$target" init -b main >/dev/null 2>&1 || {
  git -C "$target" init >/dev/null
  git -C "$target" checkout -B main >/dev/null
}

git -C "$target" config user.name "$author_name"
git -C "$target" config user.email "$author_email"
git -C "$target" add .
git -C "$target" commit -m "Initial public release" >/dev/null

if [ -x "$target/scripts/open-source-audit.sh" ]; then
  (cd "$target" && ./scripts/open-source-audit.sh)
fi

say ""
say "created sanitized public snapshot: $target"
say "author: $author_name <$author_email>"
say "next: review the snapshot, set the real remote, then push main"
