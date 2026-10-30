#!/usr/bin/env bash
# ==============================================================================
# STOCKFLOW SAFE DEMO DATA RESET SCRIPT
# ==============================================================================
# Removes ONLY records created by the demo seed script using stable identifiers.
# Preserves existing schemas, Flyway history, and real administrative accounts.
# ==============================================================================
set -e

echo "=================================================="
echo "🧹 StockFlow Demo Data Reset Process"
echo "=================================================="

# Check Docker containers
for c in omnistock-postgres-auth omnistock-postgres-product omnistock-postgres-inventory omnistock-postgres-order; do
  if ! docker ps -q -f "name=$c" | grep -q .; then
    echo "❌ Error: Docker container '$c' is not running!"
    exit 1
  fi
done

echo "1/4 Cleaning Order DB demo records..."
docker exec -i omnistock-postgres-order psql -U postgres -d omnistock_order << 'EOF'
DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE idempotency_key LIKE 'IDEMP-DEMO-%');
DELETE FROM orders WHERE idempotency_key LIKE 'IDEMP-DEMO-%';
EOF
echo "✅ Order DB demo data cleaned."

echo "2/4 Cleaning Inventory DB demo records..."
docker exec -i omnistock-postgres-inventory psql -U postgres -d omnistock_inventory << 'EOF'
DELETE FROM inventory_transactions WHERE reference_id IN ('PO-2026-001', 'TR-001', 'TR-002', 'AUDIT-2026-Q1', 'RECON-002', 'AUTO-RELEASE') OR reference_id LIKE 'ORD-100%' OR reason LIKE '%Consignment inbound from TechSource Global%';
DELETE FROM stock_transfers WHERE requested_by = 'demo_manager';
DELETE FROM purchase_order_items WHERE purchase_order_id IN (SELECT id FROM purchase_orders WHERE po_number LIKE 'PO-2026-%');
DELETE FROM purchase_orders WHERE po_number LIKE 'PO-2026-%';
DELETE FROM batches WHERE batch_number LIKE 'BATCH-2026-%';
DELETE FROM inventory WHERE warehouse_id IN (SELECT id FROM warehouses WHERE code LIKE 'DEMO-WH-%');
DELETE FROM suppliers WHERE code LIKE 'SUP-%';
DELETE FROM warehouses WHERE code LIKE 'DEMO-WH-%';
EOF
echo "✅ Inventory DB demo data cleaned."

echo "3/4 Cleaning Product DB demo records..."
docker exec -i omnistock-postgres-product psql -U postgres -d omnistock_product << 'EOF'
DELETE FROM products WHERE sku LIKE 'DEMO-SKU-%';
EOF
echo "✅ Product DB demo data cleaned."

echo "4/4 Cleaning Auth DB demo records..."
docker exec -i omnistock-postgres-auth psql -U postgres -d omnistock_auth << 'EOF'
DELETE FROM user_warehouses WHERE user_id IN (SELECT id FROM users WHERE username IN ('demo_admin', 'demo_manager', 'demo_customer'));
DELETE FROM users WHERE username IN ('demo_admin', 'demo_manager', 'demo_customer');
EOF
echo "✅ Auth DB demo users cleaned."

echo "=================================================="
echo "✨ StockFlow demo data successfully reset!"
echo "=================================================="
