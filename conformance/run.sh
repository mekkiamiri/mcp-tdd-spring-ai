#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
PORT="${PORT:-47691}"
JAR="$(ls ../serveur-club/target/serveur-club-*-exec.jar | head -1)"
SORTIE="${SORTIE:-../serveur-club/target/conformite}"
mkdir -p "$SORTIE"
java -jar "$JAR" --server.port="$PORT" > "$SORTIE/serveur.log" 2>&1 &
PID=$!
trap 'kill "$PID" 2>/dev/null || true' EXIT
for _ in $(seq 1 60); do
  grep -q "Started ServeurMcpApplication" "$SORTIE/serveur.log" && break
  sleep 1
done
npx --yes @modelcontextprotocol/conformance@0.2.0 server --url "http://localhost:$PORT/mcp" --spec-version 2026-07-28 --timeout 10000 -o "$SORTIE/details" \
  --expected-failures attendus.yml | tee "$SORTIE/conformite.txt"
