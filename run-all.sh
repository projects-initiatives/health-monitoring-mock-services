#!/usr/bin/env bash
# Starts city -> weather -> flight in dev mode. Needs Docker/podman (Dev Services: Postgres + Kafka).
# Usage: ./run-all.sh [start|stop]     FLIGHT_MOCK=true ./run-all.sh   (synthetic flights, no OpenSky)
ROOT="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$ROOT/logs" "$ROOT/.pids"
case "${1:-start}" in
  stop)
    for f in "$ROOT"/.pids/*.pid; do
      [ -f "$f" ] || continue
      pid=$(cat "$f")
      pkill -P "$pid" 2>/dev/null; kill "$pid" 2>/dev/null
      echo "stopped $(basename "$f" .pid)"; rm -f "$f"
    done ;;
  start)
    echo "building chaos-module..."
    (cd "$ROOT" && mvn -q -o install -pl chaos-module -DskipTests || mvn -q install -pl chaos-module -DskipTests) || exit 1
    for s in city weather flight; do
      extra=""; [ "$s" = flight ] && [ "${FLIGHT_MOCK:-false}" = true ] && extra="-Dflight.mock-data=true"
      cd "$ROOT/$s-service" || exit 1
      nohup mvn -q quarkus:dev -Dquarkus.console.enabled=false -Ddebug=false $extra \
        > "$ROOT/logs/$s.log" 2>&1 < /dev/null &
      echo $! > "$ROOT/.pids/$s.pid"
      echo "started $s-service (log: logs/$s.log)"
      sleep 15
    done
    echo "ports: flight 8081, weather 8082, city 8083" ;;
esac
