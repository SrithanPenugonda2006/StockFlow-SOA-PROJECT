package com.omnistock.inventory_service.controller;

import com.omnistock.inventory_service.dto.*;
import com.omnistock.inventory_service.entity.InventoryTransaction;
import com.omnistock.inventory_service.exception.UnauthorizedException;
import com.omnistock.inventory_service.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    private void verifyAdminOrManager(String role) {
        if (role == null || (!"ADMIN".equalsIgnoreCase(role) && !"MANAGER".equalsIgnoreCase(role))) {
            throw new UnauthorizedException("Access Denied: Only ADMIN or MANAGER can perform this inventory operation.");
        }
    }

    private void verifyAdmin(String role) {
        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            throw new UnauthorizedException("Access Denied: Only ADMIN can perform this warehouse operation.");
        }
    }

    // ─── Warehouse Endpoints ─────────────────────────────────────────────────

    @PostMapping("/warehouses")
    public ResponseEntity<WarehouseDTO> createWarehouse(
            @Valid @RequestBody WarehouseDTO dto,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return new ResponseEntity<>(inventoryService.createWarehouse(dto), HttpStatus.CREATED);
    }

    @GetMapping("/warehouses")
    public ResponseEntity<List<WarehouseDTO>> getAllWarehouses() {
        return ResponseEntity.ok(inventoryService.getAllWarehouses());
    }

    @GetMapping("/warehouses/{id}")
    public ResponseEntity<WarehouseDTO> getWarehouse(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getWarehouse(id));
    }

    @PutMapping("/warehouses/{id}")
    public ResponseEntity<WarehouseDTO> updateWarehouse(
            @PathVariable Long id,
            @Valid @RequestBody WarehouseDTO dto,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return ResponseEntity.ok(inventoryService.updateWarehouse(id, dto));
    }

    @DeleteMapping("/warehouses/{id}")
    public ResponseEntity<Void> deleteWarehouse(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdmin(role);
        inventoryService.deleteWarehouse(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Inventory Endpoints ─────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<InventoryDTO>> getAllInventory() {
        return ResponseEntity.ok(inventoryService.getAllInventory());
    }

    @PostMapping
    public ResponseEntity<InventoryDTO> addInventory(
            @Valid @RequestBody InventoryDTO dto,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return new ResponseEntity<>(inventoryService.addInventory(dto, userId), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryDTO> updateInventory(
            @PathVariable Long id,
            @Valid @RequestBody InventoryDTO dto,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return ResponseEntity.ok(inventoryService.updateInventory(id, dto, userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryDTO> getInventory(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getInventory(id));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<InventoryDTO>> getInventoryByProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getInventoryByProduct(productId));
    }

    @GetMapping("/warehouse/{warehouseId}")
    public ResponseEntity<List<InventoryDTO>> getInventoryByWarehouse(@PathVariable Long warehouseId) {
        return ResponseEntity.ok(inventoryService.getInventoryByWarehouse(warehouseId));
    }

    // ─── Stock Reservation Endpoints (Internal / Inter-service) ───────────────

    @PostMapping("/reserve")
    public ResponseEntity<InventoryDTO> reserveStock(@Valid @RequestBody StockReservationRequest request) {
        return ResponseEntity.ok(inventoryService.reserveStock(request));
    }

    @PostMapping("/release")
    public ResponseEntity<InventoryDTO> releaseStock(@Valid @RequestBody StockReservationRequest request) {
        return ResponseEntity.ok(inventoryService.releaseStock(request));
    }

    @PostMapping("/confirm")
    public ResponseEntity<InventoryDTO> confirmReservation(@Valid @RequestBody StockReservationRequest request) {
        return ResponseEntity.ok(inventoryService.confirmReservation(request));
    }

    // ─── Reconciliation Endpoints ─────────────────────────────────────────────

    @PostMapping("/reconcile")
    public ResponseEntity<InventoryDTO> reconcileInventory(
            @Valid @RequestBody ReconciliationRequest request,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        if (request.getPerformedBy() == null) {
            request.setPerformedBy(userId);
        }
        return ResponseEntity.ok(inventoryService.reconcileInventory(request));
    }

    // ─── Low Stock Endpoint ───────────────────────────────────────────────────

    @GetMapping("/low-stock")
    public ResponseEntity<List<LowStockDTO>> getLowStockInventory() {
        return ResponseEntity.ok(inventoryService.getLowStockInventory());
    }

    // ─── Transaction History Endpoint ─────────────────────────────────────────

    @GetMapping("/transactions")
    public ResponseEntity<Page<InventoryTransaction>> getTransactionHistory(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long warehouseId,
            Pageable pageable) {
        return ResponseEntity.ok(inventoryService.getTransactionHistory(productId, warehouseId, pageable));
    }

    // ─── Stock Transfer Endpoints ─────────────────────────────────────────────

    @PostMapping("/transfers")
    public ResponseEntity<StockTransferDTO> createTransfer(
            @Valid @RequestBody StockTransferRequest request,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        String requestedBy = userId != null ? userId : "manager";
        return new ResponseEntity<>(inventoryService.createTransferRequest(request, requestedBy), HttpStatus.CREATED);
    }

    @GetMapping("/transfers")
    public ResponseEntity<List<StockTransferDTO>> getAllTransfers() {
        return ResponseEntity.ok(inventoryService.getAllTransfers());
    }

    @PutMapping("/transfers/{id}/approve")
    public ResponseEntity<StockTransferDTO> approveTransfer(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        String approvedBy = userId != null ? userId : "manager";
        return ResponseEntity.ok(inventoryService.approveTransfer(id, approvedBy));
    }

    @PutMapping("/transfers/{id}/dispatch")
    public ResponseEntity<StockTransferDTO> dispatchTransfer(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        String performedBy = userId != null ? userId : "manager";
        return ResponseEntity.ok(inventoryService.dispatchTransfer(id, performedBy));
    }

    @PutMapping("/transfers/{id}/receive")
    public ResponseEntity<StockTransferDTO> receiveTransfer(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        String performedBy = userId != null ? userId : "manager";
        return ResponseEntity.ok(inventoryService.receiveTransfer(id, performedBy));
    }

    // ─── Stock Out Endpoint ───────────────────────────────────────────────────

    @PostMapping("/stock-out")
    public ResponseEntity<InventoryDTO> stockOut(
            @RequestParam Long productId,
            @RequestParam Long warehouseId,
            @RequestParam int quantity,
            @RequestParam(required = false) String reason,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return ResponseEntity.ok(inventoryService.stockOut(productId, warehouseId, quantity, reason, userId));
    }

    // ─── Suppliers & Procurement Endpoints ────────────────────────────────────

    @GetMapping("/suppliers")
    public ResponseEntity<List<SupplierDTO>> getAllSuppliers() {
        return ResponseEntity.ok(inventoryService.getAllSuppliers());
    }

    @PostMapping("/suppliers")
    public ResponseEntity<SupplierDTO> createSupplier(
            @Valid @RequestBody SupplierDTO dto,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return new ResponseEntity<>(inventoryService.createSupplier(dto), HttpStatus.CREATED);
    }

    @GetMapping("/purchase-orders")
    public ResponseEntity<List<PurchaseOrderDTO>> getAllPurchaseOrders() {
        return ResponseEntity.ok(inventoryService.getAllPurchaseOrders());
    }

    @PostMapping("/purchase-orders")
    public ResponseEntity<PurchaseOrderDTO> createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderDTO dto,
            @RequestHeader(value = "X-Auth-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return new ResponseEntity<>(inventoryService.createPurchaseOrder(dto, userId != null ? userId : "manager"), HttpStatus.CREATED);
    }

    // ─── Smart Inventory Analytics Endpoint ───────────────────────────────────

    @GetMapping("/analytics/smart-inventory")
    public ResponseEntity<List<SmartInventoryDTO>> getSmartInventoryAnalytics() {
        return ResponseEntity.ok(inventoryService.getSmartInventoryAnalytics());
    }
}
