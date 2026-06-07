#!/usr/bin/env sh
set -eu

fail=0

say() {
  printf '%s\n' "$*"
}

section() {
  printf '\n== %s ==\n' "$*"
}

mark_fail() {
  fail=1
}

require_clean_command() {
  if ! command -v "$1" >/dev/null 2>&1; then
    say "missing command: $1"
    mark_fail
  fi
}

require_clean_command git
require_clean_command rg

if [ "$fail" -ne 0 ]; then
  exit "$fail"
fi

SECRET_PATTERN='(AKIA[0-9A-Z]{16}|AIza[0-9A-Za-z_-]{35}|gh[pousr]_[0-9A-Za-z_]{20,}|sk-[A-Za-z0-9_-]{20,}|xox[baprs]-[0-9A-Za-z-]{10,}|-----BEGIN (RSA |DSA |EC |OPENSSH |)PRIVATE KEY-----|password[[:space:]]*[:=]|passwd[[:space:]]*[:=]|secret[[:space:]]*[:=]|token[[:space:]]*[:=]|api[_-]?key[[:space:]]*[:=])'
PRIVATE_PATTERN='(([0-9]{1,3}\.){3}[0-9]{1,3}|/home/|/Users/|C:\\|192\.168\.|5555)'
FORBIDDEN_FILES='(^|/)(key\.properties|local\.properties|.*\.jks|.*\.keystore|.*\.p12|.*\.pem|.*\.key|.*\.apk|.*\.aab|\.env(\..*)?)$'

section "Tracked sensitive file names"
tracked_forbidden="$(git ls-files | rg -n "$FORBIDDEN_FILES" || true)"
if [ -n "$tracked_forbidden" ]; then
  say "$tracked_forbidden"
  mark_fail
else
  say "ok"
fi

section "Tracked secret patterns"
tracked_secrets="$(git grep -n -I -E "$SECRET_PATTERN" -- . ':!scripts/open-source-audit.sh' || true)"
if [ -n "$tracked_secrets" ]; then
  say "$tracked_secrets"
  mark_fail
else
  say "ok"
fi

section "Tracked private path/IP hints"
tracked_private="$(git grep -n -I -E "$PRIVATE_PATTERN" -- . ':!scripts/open-source-audit.sh' || true)"
if [ -n "$tracked_private" ]; then
  say "$tracked_private"
  mark_fail
else
  say "ok"
fi

section "Untracked publishable files"
untracked="$(git ls-files -o --exclude-standard || true)"
if [ -n "$untracked" ]; then
  say "$untracked"
  say "review these before publishing"
  mark_fail
else
  say "ok"
fi

section "Commit author emails"
author_emails="$(git log --all --format='%ae%n%ce' | rg -v '^(noreply@github\.com|[^@]+@users\.noreply\.github\.com|maintainer@example\.com)$' | sort -u || true)"
if [ -n "$author_emails" ]; then
  say "$author_emails"
  say "use a sanitized history before publishing"
  mark_fail
else
  say "ok"
fi

section "Historical secret/private hints"
history_hits=""
for rev in $(git rev-list --all); do
  hits="$(git grep -n -I -E "$SECRET_PATTERN|$PRIVATE_PATTERN" "$rev" -- . ':!scripts/open-source-audit.sh' || true)"
  if [ -n "$hits" ]; then
    history_hits="${history_hits}
${hits}"
  fi
done
if [ -n "$history_hits" ]; then
  say "$history_hits"
  say "use a sanitized history before publishing"
  mark_fail
else
  say "ok"
fi

section "Result"
if [ "$fail" -eq 0 ]; then
  say "open-source audit passed"
else
  say "open-source audit failed; fix or publish from a sanitized history"
fi

exit "$fail"
