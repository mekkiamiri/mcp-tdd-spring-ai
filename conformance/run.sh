#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
PORT="${PORT:-47691}"
JAR="$(ls ../club-server/target/club-server-*-exec.jar | head -1)"
OUTPUT="${OUTPUT:-../club-server/target/conformance}"
mkdir -p "$OUTPUT"
java -jar "$JAR" --server.port="$PORT" > "$OUTPUT/server.log" 2>&1 &
PID=$!
trap 'kill "$PID" 2>/dev/null || true' EXIT
for _ in $(seq 1 60); do
  grep -q "Started McpServerApplication" "$OUTPUT/server.log" && break
  sleep 1
done
npx --yes @modelcontextprotocol/conformance@0.2.0 server --url "http://localhost:$PORT/mcp" --spec-version 2026-07-28 --timeout 10000 -o "$OUTPUT/details" \
  --expected-failures expected-failures.yml | tee "$OUTPUT/conformance.txt"
