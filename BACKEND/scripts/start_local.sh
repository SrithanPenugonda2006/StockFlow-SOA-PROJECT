#!/usr/bin/env bash
# ==============================================================================
# StockFlow (OmniStock) - Local Backend Startup Script
# ==============================================================================
set -e

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BACKEND_DIR="$PROJECT_ROOT/BACKEND"
LOGS_DIR="$BACKEND_DIR/logs"
PID_FILE="$BACKEND_DIR/.local_pids"

# Load local environment variables from BACKEND/.env without echoing values
if [ -f "$BACKEND_DIR/.env" ]; then
    while IFS= read -r line || [ -n "$line" ]; do
        case "$line" in
            ""|\#*) continue ;;
        esac
        if [[ "$line" == *=* ]]; then
            key="${line%%=*}"
            val="${line#*=}"
            key="${key#"${key%%[![:space:]]*}"}"
            key="${key%"${key##*[![:space:]]}"}"
            if [[ "$key" =~ ^[A-Za-z_][A-Za-z0-9_]*$ ]]; then
                export "$key=$val"
            fi
        fi
    done < "$BACKEND_DIR/.env"
fi

mkdir -p "$LOGS_DIR"

echo "=================================================="
echo "🚀 StockFlow Local Microservices Startup"
echo "=================================================="

# 1. Detect and set JAVA_HOME if not already set
if [ -z "$JAVA_HOME" ]; then
    if [ -x "/usr/libexec/java_home" ]; then
        JAVA_HOME=$(/usr/libexec/java_home 2>/dev/null || echo "/opt/homebrew/opt/openjdk")
    elif [ -d "/opt/homebrew/opt/openjdk" ]; then
        JAVA_HOME="/opt/homebrew/opt/openjdk"
    fi
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

echo "📦 Environment Prerequisites:"
echo "   Java:    $("$JAVA_HOME/bin/java" -version 2>&1 | head -n 1)"
echo "   Maven:   $(mvn -version 2>&1 | head -n 1)"
echo "   Docker:  $(docker --version 2>&1 || echo 'Docker not found')"
echo "   Node:    $(node -v 2>&1 || echo 'Node not found')"

# 2. Check and start PostgreSQL Docker containers
echo ""
echo "🐘 Verifying PostgreSQL Databases (Docker)..."
REQUIRED_CONTAINERS=("omnistock-postgres-auth" "omnistock-postgres-product" "omnistock-postgres-inventory" "omnistock-postgres-order")
for container in "${REQUIRED_CONTAINERS[@]}"; do
    if ! docker ps --format '{{.Names}}' | grep -q "^${container}$"; then
        echo "   Starting container $container..."
        (cd "$BACKEND_DIR" && docker compose up -d postgres-auth postgres-product postgres-inventory postgres-order)
        break
    fi
done

# Wait for database health
echo "   Waiting for database containers to be ready..."
for container in "${REQUIRED_CONTAINERS[@]}"; do
    until [ "$(docker inspect -f '{{.State.Health.Status}}' "$container" 2>/dev/null)" = "healthy" ]; do
        sleep 1
    done
    echo "   ✅ $container is healthy."
done

# 3. Helper function to start a service and wait for health
start_service() {
    local SERVICE_NAME="$1"
    local SERVICE_DIR="$BACKEND_DIR/$2"
    local PORT="$3"
    local HEALTH_URL="http://localhost:$PORT/actuator/health"
    local LOG_FILE="$LOGS_DIR/$2.log"

    echo ""
    echo "▶️  Starting $SERVICE_NAME on port $PORT..."

    # Check if already running
    if lsof -ti :"$PORT" >/dev/null 2>&1; then
        echo "   ⚠️  Port $PORT is already in use. Skipping start."
        return 0
    fi

    # Start Maven spring-boot:run in background
    (cd "$SERVICE_DIR" && mvn spring-boot:run > "$LOG_FILE" 2>&1) &
    local PID=$!
    echo "$SERVICE_NAME:$PID:$PORT" >> "$PID_FILE"
    echo "   PID: $PID | Logging to: $LOG_FILE"

    echo "   Waiting for $SERVICE_NAME to report health UP..."
    local RETRIES=40
    local COUNT=0
    until curl -s "$HEALTH_URL" | grep -q '"status":"UP"'; do
        sleep 1
        COUNT=$((COUNT + 1))
        if [ $COUNT -ge $RETRIES ]; then
            echo "   ❌ Failed to verify health of $SERVICE_NAME after $RETRIES seconds."
            echo "   Check logs at $LOG_FILE for details."
            exit 1
        fi
    done
    echo "   ✅ $SERVICE_NAME is UP and healthy on port $PORT."
}

# 4. Start services in strict dependency order
start_service "Eureka Server"    "eureka-server"    8761
start_service "Auth Service"     "auth-service"     8081
start_service "Product Service"  "product-service"  8082
start_service "Inventory Service" "inventory-service" 8083
start_service "Order Service"    "order-service"    8084
start_service "API Gateway"      "api-gateway"      8080

echo ""
echo "=================================================="
echo "🎉 All StockFlow Backend Microservices are UP!"
echo "=================================================="
echo "   Eureka Dashboard: http://localhost:8761"
echo "   API Gateway:      http://localhost:8080"
echo "   Auth Service:     http://localhost:8081"
echo "   Product Service:  http://localhost:8082"
echo "   Inventory Service:http://localhost:8083"
echo "   Order Service:    http://localhost:8084"
echo ""
echo "To start the Frontend:"
echo "   cd FRONTEND && npm run dev"
echo "   Dashboard:        http://localhost:5173"
echo ""
echo "To stop all services:"
echo "   ./BACKEND/scripts/stop_local.sh"
echo "=================================================="
