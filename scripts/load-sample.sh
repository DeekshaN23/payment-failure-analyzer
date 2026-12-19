#!/usr/bin/env bash
# Loads sample-failures.json into a running instance and prints the root-cause roll-up.
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
DIR="$(cd "$(dirname "$0")/.." && pwd)"

echo "Ingesting sample failures into $BASE_URL ..."
curl -sS -X POST "$BASE_URL/api/failures/batch" \
  -H 'Content-Type: application/json' \
  -d @"$DIR/sample-failures.json" | python3 -m json.tool

echo
echo "Root causes:"
curl -sS "$BASE_URL/api/root-causes" | python3 -m json.tool
