#!/bin/bash
set -euo pipefail

HOST="localhost"
PORT="8085"
SCHEMA_FILE=""
QUIET=false

print_help() {
  cat <<USAGE
Usage: ./validate-schema.sh --schema FILE [--host HOST] [--port PORT] [--quiet]

Options:
  --schema FILE    Path to the JSON schema file to validate (required)
  --host HOST      JSON Stream Faker host (default: localhost)
  --port PORT      JSON Stream Faker port (default: 8085)
  --quiet          Suppress success output (still prints errors)
  --help, -h       Show this help message
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --schema)
      SCHEMA_FILE="$2"
      shift 2
      ;;
    --host)
      HOST="$2"
      shift 2
      ;;
    --port)
      PORT="$2"
      shift 2
      ;;
    --quiet)
      QUIET=true
      shift
      ;;
    --help|-h)
      print_help
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      print_help
      exit 1
      ;;
  esac
done

if [[ -z "$SCHEMA_FILE" ]]; then
  echo "Error: --schema is required." >&2
  print_help
  exit 1
fi

if [[ ! -f "$SCHEMA_FILE" ]]; then
  echo "Error: Schema file '$SCHEMA_FILE' not found." >&2
  exit 1
fi

if ! command -v jq >/dev/null 2>&1; then
  echo "Error: jq is required for validate-schema.sh" >&2
  exit 1
fi

SCHEMA_CONTENT=$(cat "$SCHEMA_FILE")
TMP_PAYLOAD=$(mktemp)
trap 'rm -f "$TMP_PAYLOAD"' EXIT
cat > "$TMP_PAYLOAD" <<EOF_PAYLOAD
{
  "schemaContent": $(printf '%s' "$SCHEMA_CONTENT" | jq -s -R .)
}
EOF_PAYLOAD

URL="http://${HOST}:${PORT}/api/schemas/validate"
HTTP_RESPONSE=$(curl -s -w "HTTPSTATUS:%{http_code}" -H "Content-Type: application/json" -d @"$TMP_PAYLOAD" "$URL")
HTTP_BODY=${HTTP_RESPONSE%HTTPSTATUS:*}
HTTP_STATUS=${HTTP_RESPONSE##*HTTPSTATUS:}

if [[ "$HTTP_STATUS" != "200" ]]; then
  echo "Schema validation endpoint returned HTTP $HTTP_STATUS" >&2
  if command -v jq >/dev/null 2>&1; then
    echo "$HTTP_BODY" | jq . >&2 || true
  else
    echo "$HTTP_BODY" >&2
  fi
  exit 1
fi

VALID=$(echo "$HTTP_BODY" | jq -r '.valid')
if [[ "$VALID" == "true" ]]; then
  if [[ "$QUIET" != "true" ]]; then
    echo "Schema validation succeeded."
    echo "$HTTP_BODY" | jq '.schemaSummary' 2>/dev/null || true
  fi
  exit 0
fi

echo "Schema validation failed:" >&2
echo "$HTTP_BODY" | jq -r '.errors[]' >&2
exit 1
