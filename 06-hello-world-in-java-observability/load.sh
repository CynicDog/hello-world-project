#!/usr/bin/env sh
# Generates traffic so the charts and the trace list have something to show.
# Usage: ./load.sh [base-url]   (default http://localhost:8080)   Stop with Ctrl-C.
BASE="${1:-http://localhost:8080}"
while true; do
  curl -s "$BASE/" > /dev/null
  curl -s "$BASE/" > /dev/null
  curl -s "$BASE/slow" > /dev/null
  printf '.'
  sleep 0.5
done
