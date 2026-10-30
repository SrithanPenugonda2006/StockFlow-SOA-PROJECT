package com.omnistock.inventory_service;

import com.omnistock.inventory_service.controller.InventoryController;
import com.omnistock.inventory_service.dto.*;
import com.omnistock.inventory_service.exception.UnauthorizedException;
import com.omnistock.inventory_service.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryControllerRbacTest {

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private InventoryController inventoryController;

    private WarehouseDTO warehouseDTO;
    private InventoryDTO inventoryDTO;
    private ReconciliationRequest reconciliationRequest;
    private StockTransferRequest transferRequest;

    @BeforeEach
    void setUp() {
        warehouseDTO = new WarehouseDTO();
        warehouseDTO.setId(1L);
        warehouseDTO.setName("Central Hub");
        warehouseDTO.setLocation("Bangalore");

        inventoryDTO = new InventoryDTO();
        inventoryDTO.setId(10L);
        inventoryDTO.setProductId(1L);
        inventoryDTO.setWarehouseId(1L);
        inventoryDTO.setQuantity(100);

        reconciliationRequest = new ReconciliationRequest();
        reconciliationRequest.setProductId(1L);
        reconciliationRequest.setWarehouseId(1L);
        reconciliationRequest.setPhysicalQuantity(95);

        transferRequest = new StockTransferRequest();
        transferRequest.setProductId(1L);
        transferRequest.setSourceWarehouseId(1L);
        transferRequest.setDestinationWarehouseId(2L);
        transferRequest.setQuantity(10);
    }

    @Test
    void createWarehouse_WithAdminRole_Returns201Created() {
        when(inventoryService.createWarehouse(any(WarehouseDTO.class))).thenReturn(warehouseDTO);

        ResponseEntity<WarehouseDTO> response = inventoryController.createWarehouse(warehouseDTO, "ADMIN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getName()).isEqualTo("Central Hub");
    }

    @Test
    void createWarehouse_WithManagerRole_Returns201Created() {
        when(inventoryService.createWarehouse(any(WarehouseDTO.class))).thenReturn(warehouseDTO);

        ResponseEntity<WarehouseDTO> response = inventoryController.createWarehouse(warehouseDTO, "MANAGER");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void createWarehouse_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> inventoryController.createWarehouse(warehouseDTO, "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Only ADMIN or MANAGER");
        verify(inventoryService, never()).createWarehouse(any());
    }

    @Test
    void deleteWarehouse_WithAdminRole_Returns204NoContent() {
        doNothing().when(inventoryService).deleteWarehouse(1L);

        ResponseEntity<Void> response = inventoryController.deleteWarehouse(1L, "ADMIN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(inventoryService, times(1)).deleteWarehouse(1L);
    }

    @Test
    void deleteWarehouse_WithManagerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> inventoryController.deleteWarehouse(1L, "MANAGER"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Only ADMIN can perform this warehouse operation");
        verify(inventoryService, never()).deleteWarehouse(anyLong());
    }

    @Test
    void addInventory_WithAdminRole_Returns201Created() {
        when(inventoryService.addInventory(any(InventoryDTO.class), eq("admin_user"))).thenReturn(inventoryDTO);

        ResponseEntity<InventoryDTO> response = inventoryController.addInventory(inventoryDTO, "admin_user", "ADMIN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getQuantity()).isEqualTo(100);
    }

    @Test
    void addInventory_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> inventoryController.addInventory(inventoryDTO, "cust1", "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class);
        verify(inventoryService, never()).addInventory(any(), any());
    }

    @Test
    void reconcileInventory_WithManagerRole_Returns200Ok() {
        when(inventoryService.reconcileInventory(any(ReconciliationRequest.class))).thenReturn(inventoryDTO);

        ResponseEntity<InventoryDTO> response = inventoryController.reconcileInventory(reconciliationRequest, "mgr_user", "MANAGER");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void reconcileInventory_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> inventoryController.reconcileInventory(reconciliationRequest, "cust1", "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class);
        verify(inventoryService, never()).reconcileInventory(any());
    }

    @Test
    void createTransfer_WithManagerRole_Returns201Created() {
        StockTransferDTO transferDTO = new StockTransferDTO();
        transferDTO.setId(5L);
        transferDTO.setQuantity(10);

        when(inventoryService.createTransferRequest(any(StockTransferRequest.class), eq("mgr_user"))).thenReturn(transferDTO);

        ResponseEntity<StockTransferDTO> response = inventoryController.createTransfer(transferRequest, "mgr_user", "MANAGER");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getId()).isEqualTo(5L);
    }

    @Test
    void createTransfer_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> inventoryController.createTransfer(transferRequest, "cust1", "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class);
        verify(inventoryService, never()).createTransferRequest(any(), any());
    }
}
