#!/usr/bin/env bash
# Shared, production-hardened ntfy.sh publisher for GitHub Developer Command Centre.
# Reads NTFY_TOPIC (required) and optional NTFY_TOKEN from environment variables.
# Never logs secrets, sanitizes HTTP headers, retries transient failures, and exits 0
# on delivery errors by default so ntfy outages never fail a passing CI build.

set -euo pipefail

sanitize_header() {
  # Strip CR, LF, and non-printable control characters so headers are HTTP-safe.
  printf '%s' "${1:-}" | tr '\r\n' '  ' | tr -cd '\040-\176' | sed -E 's/[[:space:]]+/ /g; s/^ //; s/ $//'
}

if [[ -z "${NTFY_TOPIC:-}" ]]; then
  echo "::warning::NTFY_TOPIC secret is not configured; skipping ntfy notification."
  exit 0
fi

NTFY_SERVER="${NTFY_SERVER:-https://ntfy.sh}"
NTFY_SERVER="${NTFY_SERVER%/}"

# Validate topic contains only safe URL path characters (no spaces, slashes, or control chars).
if [[ ! "$NTFY_TOPIC" =~ ^[A-Za-z0-9._-]+$ ]]; then
  echo "::warning::NTFY_TOPIC contains invalid characters; skipping ntfy notification."
  exit 0
fi

TITLE="$(sanitize_header "${NTFY_TITLE:-GitHub Notification}")"
PRIORITY="$(sanitize_header "${NTFY_PRIORITY:-3}")"
TAGS="$(sanitize_header "${NTFY_TAGS:-bell}")"
CLICK="$(sanitize_header "${NTFY_CLICK:-}")"
ACTIONS="$(sanitize_header "${NTFY_ACTIONS:-}")"
BODY="${NTFY_BODY:-}"

if [[ ! "$PRIORITY" =~ ^[1-5]$ ]]; then
  PRIORITY="3"
fi

CURL_ARGS=(
  --fail
  --silent
  --show-error
  --retry 3
  --retry-delay 2
  --retry-all-errors
  --max-time 15
  -X POST
  -H "Title: ${TITLE}"
  -H "Priority: ${PRIORITY}"
  -H "Tags: ${TAGS}"
)

if [[ -n "$CLICK" ]]; then
  CURL_ARGS+=(-H "Click: ${CLICK}")
fi

if [[ -n "$ACTIONS" ]]; then
  CURL_ARGS+=(-H "Actions: ${ACTIONS}")
fi

# Pass Authorization header via stdin config file descriptor so token never appears in process args or logs.
TMP_HDR=""
cleanup() {
  if [[ -n "$TMP_HDR" && -f "$TMP_HDR" ]]; then
    rm -f "$TMP_HDR"
  fi
}
trap cleanup EXIT

if [[ -n "${NTFY_TOKEN:-}" ]]; then
  TMP_HDR="$(mktemp)"
  chmod 600 "$TMP_HDR"
  printf 'header = "Authorization: Bearer %s"\n' "$(sanitize_header "$NTFY_TOKEN")" > "$TMP_HDR"
  CURL_ARGS+=(--config "$TMP_HDR")
fi

TARGET_URL="${NTFY_SERVER}/${NTFY_TOPIC}"

if [[ "${NTFY_DRY_RUN:-0}" == "1" ]]; then
  echo "DRY_RUN: would POST to ${NTFY_SERVER}/<redacted-topic>"
  echo "Title: ${TITLE}"
  echo "Priority: ${PRIORITY}"
  echo "Tags: ${TAGS}"
  [[ -n "$CLICK" ]] && echo "Click: ${CLICK}"
  [[ -n "$ACTIONS" ]] && echo "Actions: ${ACTIONS}"
  echo "Body:"
  printf '%s\n' "$BODY"
  exit 0
fi

if ! printf '%s' "$BODY" | curl "${CURL_ARGS[@]}" --data-binary @- "$TARGET_URL" >/dev/null; then
  echo "::warning::Failed to deliver ntfy notification to ${NTFY_SERVER}."
  if [[ "${NTFY_STRICT:-0}" == "1" ]]; then
    exit 1
  fi
  exit 0
fi

echo "ntfy notification delivered (priority=${PRIORITY}, tags=${TAGS})."
