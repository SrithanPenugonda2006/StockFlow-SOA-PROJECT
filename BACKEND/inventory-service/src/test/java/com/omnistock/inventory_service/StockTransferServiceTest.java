package com.omnistock.inventory_service;

import com.omnistock.inventory_service.dto.StockTransferDTO;
import com.omnistock.inventory_service.dto.StockTransferRequest;
import com.omnistock.inventory_service.entity.Inventory;
import com.omnistock.inventory_service.entity.StockTransfer;
import com.omnistock.inventory_service.entity.StockTransfer.TransferStatus;
import com.omnistock.inventory_service.exception.InsufficientStockException;
import com.omnistock.inventory_service.exception.ResourceNotFoundException;
import com.omnistock.inventory_service.repository.InventoryRepository;
import com.omnistock.inventory_service.repository.InventoryTransactionRepository;
import com.omnistock.inventory_service.repository.StockTransferRepository;
import com.omnistock.inventory_service.repository.WarehouseRepository;
import com.omnistock.inventory_service.repository.SupplierRepository;
import com.omnistock.inventory_service.repository.PurchaseOrderRepository;
import com.omnistock.inventory_service.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockTransferServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryTransactionRepository transactionRepository;

    @Mock
    private StockTransferRepository transferRepository;

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Inventory sourceInventory;
    private Inventory destInventory;
    private StockTransfer transfer;

    @BeforeEach
    void setUp() {
        sourceInventory = new Inventory();
        sourceInventory.setId(1L);
        sourceInventory.setProductId(100L);
        sourceInventory.setWarehouseId(1L);
        sourceInventory.setQuantity(50);
        sourceInventory.setReservedQuantity(0);

        destInventory = new Inventory();
        destInventory.setId(2L);
        destInventory.setProductId(100L);
        destInventory.setWarehouseId(2L);
        destInventory.setQuantity(10);
        destInventory.setReservedQuantity(0);

        transfer = new StockTransfer();
        transfer.setId(10L);
        transfer.setTransferNumber("TRF-TEST01");
        transfer.setProductId(100L);
        transfer.setSourceWarehouseId(1L);
        transfer.setDestinationWarehouseId(2L);
        transfer.setQuantity(20);
        transfer.setStatus(TransferStatus.REQUESTED);
        transfer.setRequestedBy("manager1");
    }

    @Test
    void createTransferRequest_ValidRequest_CreatesRequestedTransfer() {
        StockTransferRequest req = new StockTransferRequest();
        req.setProductId(100L);
        req.setSourceWarehouseId(1L);
        req.setDestinationWarehouseId(2L);
        req.setQuantity(20);
        req.setNotes("Inter-warehouse rebalancing");

        when(inventoryRepository.findByProductIdAndWarehouseId(100L, 1L))
                .thenReturn(Optional.of(sourceInventory));
        when(transferRepository.save(any(StockTransfer.class))).thenAnswer(inv -> {
            StockTransfer t = inv.getArgument(0);
            t.setId(10L);
            return t;
        });

        StockTransferDTO result = inventoryService.createTransferRequest(req, "manager1");

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(TransferStatus.REQUESTED.name());
        assertThat(result.getQuantity()).isEqualTo(20);
        assertThat(result.getSourceWarehouseId()).isEqualTo(1L);
        assertThat(result.getDestinationWarehouseId()).isEqualTo(2L);
    }

    @Test
    void createTransferRequest_SameSourceAndDest_ThrowsIllegalArgumentException() {
        StockTransferRequest req = new StockTransferRequest();
        req.setProductId(100L);
        req.setSourceWarehouseId(1L);
        req.setDestinationWarehouseId(1L);
        req.setQuantity(5);

        assertThatThrownBy(() -> inventoryService.createTransferRequest(req, "manager1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Source and destination warehouses cannot be the same");
    }

    @Test
    void createTransferRequest_InsufficientStock_ThrowsInsufficientStockException() {
        StockTransferRequest req = new StockTransferRequest();
        req.setProductId(100L);
        req.setSourceWarehouseId(1L);
        req.setDestinationWarehouseId(2L);
        req.setQuantity(100); // Only 50 available

        when(inventoryRepository.findByProductIdAndWarehouseId(100L, 1L))
                .thenReturn(Optional.of(sourceInventory));

        assertThatThrownBy(() -> inventoryService.createTransferRequest(req, "manager1"))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("does not have enough available stock");
    }

    @Test
    void approveTransfer_Valid_ReservesStockAndSetsApproved() {
        when(transferRepository.findById(10L)).thenReturn(Optional.of(transfer));
        when(inventoryRepository.findByProductIdAndWarehouseIdForUpdate(100L, 1L))
                .thenReturn(Optional.of(sourceInventory));
        when(inventoryRepository.save(any())).thenReturn(sourceInventory);
        when(transferRepository.save(any())).thenReturn(transfer);

        StockTransferDTO result = inventoryService.approveTransfer(10L, "admin1");

        assertThat(result).isNotNull();
        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.APPROVED);
        assertThat(sourceInventory.getReservedQuantity()).isEqualTo(20);
        verify(inventoryRepository).save(sourceInventory);
    }

    @Test
    void dispatchTransfer_Valid_ReducesSourceStockAndSetsDispatched() {
        transfer.setStatus(TransferStatus.APPROVED);
        sourceInventory.setReservedQuantity(20);

        when(transferRepository.findById(10L)).thenReturn(Optional.of(transfer));
        when(inventoryRepository.findByProductIdAndWarehouseIdForUpdate(100L, 1L))
                .thenReturn(Optional.of(sourceInventory));
        when(inventoryRepository.save(any())).thenReturn(sourceInventory);
        when(transferRepository.save(any())).thenReturn(transfer);

        StockTransferDTO result = inventoryService.dispatchTransfer(10L, "warehouse_staff");

        assertThat(result).isNotNull();
        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.DISPATCHED);
        assertThat(sourceInventory.getQuantity()).isEqualTo(30); // 50 - 20 = 30
        assertThat(sourceInventory.getReservedQuantity()).isEqualTo(0);
    }

    @Test
    void receiveTransfer_Valid_IncreasesDestStockAndSetsReceived() {
        transfer.setStatus(TransferStatus.DISPATCHED);

        when(transferRepository.findById(10L)).thenReturn(Optional.of(transfer));
        when(inventoryRepository.findByProductIdAndWarehouseId(100L, 2L))
                .thenReturn(Optional.of(destInventory));
        when(inventoryRepository.save(any())).thenReturn(destInventory);
        when(transferRepository.save(any())).thenReturn(transfer);

        StockTransferDTO result = inventoryService.receiveTransfer(10L, "receiving_staff");

        assertThat(result).isNotNull();
        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.RECEIVED);
        assertThat(destInventory.getQuantity()).isEqualTo(30); // 10 + 20 = 30
    }
}
