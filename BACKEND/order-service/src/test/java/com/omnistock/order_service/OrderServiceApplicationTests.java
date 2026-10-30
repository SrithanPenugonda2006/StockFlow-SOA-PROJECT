package com.omnistock.order_service;

import com.omnistock.order_service.client.InventoryClient;
import com.omnistock.order_service.client.ProductClient;
import com.omnistock.order_service.dto.CreateOrderRequest;
import com.omnistock.order_service.dto.OrderDTO;
import com.omnistock.order_service.entity.Order;
import com.omnistock.order_service.exception.InsufficientStockException;
import com.omnistock.order_service.exception.ResourceNotFoundException;
import com.omnistock.order_service.exception.UnauthorizedException;
import com.omnistock.order_service.repository.OrderRepository;
import com.omnistock.order_service.service.OrderService;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceApplicationTests {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductClient productClient;

    @Mock
    private InventoryClient inventoryClient;

    @InjectMocks
    private OrderService orderService;

    private CreateOrderRequest createOrderRequest;

    @BeforeEach
    void setUp() {
        CreateOrderRequest.OrderItemRequest item = new CreateOrderRequest.OrderItemRequest();
        item.setProductId(1L);
        item.setQuantity(2);

        createOrderRequest = new CreateOrderRequest();
        createOrderRequest.setCustomerId("CUST-100");
        createOrderRequest.setItems(List.of(item));
    }

    @Test
    void createOrder_SuccessfulReservation_CreatesOrderInConfirmedState() {
        Map<String, Object> productMap = new HashMap<>();
        productMap.put("id", 1L);
        productMap.put("name", "Test Product");
        productMap.put("price", "50.00");

        Order savedOrder = new Order();
        savedOrder.setId(1L);
        savedOrder.setCustomerId("CUST-100");
        savedOrder.setStatus(Order.OrderStatus.CONFIRMED);
        savedOrder.setTotalAmount(new BigDecimal("100.00"));
        savedOrder.setItems(Collections.emptyList());

        when(productClient.getProductById(1L)).thenReturn(productMap);
        when(inventoryClient.reserveStock(any())).thenReturn(Map.of("status", "SUCCESS"));
        when(inventoryClient.confirmReservation(any())).thenReturn(Map.of("status", "SUCCESS"));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        OrderDTO order = orderService.createOrder(createOrderRequest, "customer1");

        assertThat(order).isNotNull();
        assertThat(order.getCustomerId()).isEqualTo("CUST-100");
        verify(inventoryClient).confirmReservation(any());
    }

    @Test
    void createOrder_FailedReservation_ThrowsInsufficientStockException() {
        Map<String, Object> productMap = new HashMap<>();
        productMap.put("id", 1L);
        productMap.put("price", "50.00");

        when(productClient.getProductById(1L)).thenReturn(productMap);
        
        Request request = Request.create(Request.HttpMethod.POST, "/api/inventory/reserve", Map.of(), null, null, null);
        FeignException.Conflict feignConflict = new FeignException.Conflict("Stock unavailable", request, null, Map.of());
        
        when(inventoryClient.reserveStock(any())).thenThrow(feignConflict);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> orderService.createOrder(createOrderRequest, "customer1"))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void createOrder_DuplicateIdempotencyKey_ReturnsExistingOrder() {
        createOrderRequest.setIdempotencyKey("IDEMP-KEY-999");

        Order existingOrder = new Order();
        existingOrder.setId(42L);
        existingOrder.setCustomerId("CUST-100");
        existingOrder.setStatus(Order.OrderStatus.CONFIRMED);
        existingOrder.setTotalAmount(new BigDecimal("100.00"));
        existingOrder.setIdempotencyKey("IDEMP-KEY-999");

        when(orderRepository.findByIdempotencyKey("IDEMP-KEY-999")).thenReturn(Optional.of(existingOrder));

        OrderDTO result = orderService.createOrder(createOrderRequest, "customer1");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(42L);
        verify(productClient, never()).getProductById(anyLong());
        verify(inventoryClient, never()).reserveStock(any());
    }

    @Test
    void createOrder_NonexistentProduct_ThrowsResourceNotFoundException() {
        Request request = Request.create(Request.HttpMethod.GET, "/api/products/1", Map.of(), null, null, null);
        when(productClient.getProductById(1L)).thenThrow(new FeignException.NotFound("Product 1 not found", request, null, Map.of()));

        assertThatThrownBy(() -> orderService.createOrder(createOrderRequest, "customer1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    void createOrder_InvalidQuantityZeroOrNegative_ThrowsIllegalArgumentException() {
        createOrderRequest.getItems().get(0).setQuantity(0);

        assertThatThrownBy(() -> orderService.createOrder(createOrderRequest, "customer1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Item quantity must be positive");
    }

    @Test
    void getOrder_NotFound_ThrowsResourceNotFoundException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getOrdersByCustomer_CustomerAccessingOwnOrders_ReturnsOrders() {
        Order order = new Order();
        order.setId(1L);
        order.setCustomerId("CUST-100");
        order.setStatus(Order.OrderStatus.CONFIRMED);
        order.setTotalAmount(new BigDecimal("100.00"));

        when(orderRepository.findByCustomerId(eq("CUST-100"), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(order)));

        Page<OrderDTO> orders = orderService.getOrdersByCustomer("CUST-100", "CUST-100", "CUSTOMER");

        assertThat(orders).isNotEmpty();
        assertThat(orders.getContent().get(0).getCustomerId()).isEqualTo("CUST-100");
    }

    @Test
    void getOrdersByCustomer_CustomerAccessingOtherOrders_ThrowsUnauthorizedException() {
        assertThatThrownBy(() -> orderService.getOrdersByCustomer("OTHER-CUST", "CUST-100", "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("not authorized to view orders");
    }

    @Test
    void getOrdersByCustomer_AdminAccessingAnyOrders_ReturnsOrders() {
        when(orderRepository.findByCustomerId(eq("ANY-CUST"), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.emptyList()));

        Page<OrderDTO> orders = orderService.getOrdersByCustomer("ANY-CUST", "admin", "ADMIN");

        assertThat(orders).isNotNull();
    }

    @Test
    void updateOrderStatus_AdminRole_UpdatesStatusSuccessfully() {
        Order order = new Order();
        order.setId(1L);
        order.setStatus(Order.OrderStatus.PENDING);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderDTO updated = orderService.updateOrderStatus(1L, "CANCELLED", "ADMIN");

        assertThat(updated).isNotNull();
        assertThat(updated.getStatus()).isEqualTo(Order.OrderStatus.CANCELLED);
    }

    @Test
    void updateOrderStatus_ManagerRole_UpdatesStatusSuccessfully() {
        Order order = new Order();
        order.setId(1L);
        order.setStatus(Order.OrderStatus.PENDING);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderDTO updated = orderService.updateOrderStatus(1L, "CONFIRMED", "MANAGER");

        assertThat(updated).isNotNull();
        assertThat(updated.getStatus()).isEqualTo(Order.OrderStatus.CONFIRMED);
    }

    @Test
    void updateOrderStatus_CustomerRole_ThrowsUnauthorizedException() {
        assertThatThrownBy(() -> orderService.updateOrderStatus(1L, "CANCELLED", "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Only ADMIN or MANAGER can update order status");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void updateOrderStatus_NonexistentOrder_ThrowsResourceNotFoundException() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.updateOrderStatus(999L, "CONFIRMED", "ADMIN"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
