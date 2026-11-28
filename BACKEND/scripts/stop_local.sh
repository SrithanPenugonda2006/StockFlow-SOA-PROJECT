#!/usr/bin/env bash
# ==============================================================================
# StockFlow (OmniStock) - Local Backend Stop Script
# ==============================================================================
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BACKEND_DIR="$PROJECT_ROOT/BACKEND"
PID_FILE="$BACKEND_DIR/.local_pids"

echo "=================================================="
echo "🛑 Stopping StockFlow Local Microservices"
echo "=================================================="

PORTS=(8080 8084 8083 8082 8081 8761)

for port in "${PORTS[@]}"; do
    PIDS=$(lsof -ti :"$port" 2>/dev/null || true)
    if [ -n "$PIDS" ]; then
        echo "   Stopping process on port $port (PID: $PIDS)..."
        echo "$PIDS" | xargs kill 2>/dev/null || true
    fi
done

sleep 2

# Force kill if still lingering
for port in "${PORTS[@]}"; do
    PIDS=$(lsof -ti :"$port" 2>/dev/null || true)
    if [ -n "$PIDS" ]; then
        echo "   Force stopping lingering process on port $port (PID: $PIDS)..."
        echo "$PIDS" | xargs kill -9 2>/dev/null || true
    fi
done

rm -f "$PID_FILE"

echo "✅ All StockFlow backend microservices stopped."
echo "Note: PostgreSQL Docker containers remain running to preserve database data."
echo "To stop PostgreSQL containers if desired: cd BACKEND && docker compose stop"
echo "=================================================="
