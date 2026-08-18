package com.warehouse.service;

import com.warehouse.dto.CreateOrderRequest;
import com.warehouse.dto.OrderItemRequest;
import com.warehouse.entity.InventoryItem;
import com.warehouse.entity.Order;
import com.warehouse.entity.OrderItem;
import com.warehouse.entity.User;
import com.warehouse.enums.OrderStatus;
import com.warehouse.enums.Role;
import com.warehouse.exception.InvalidOrderStateException;
import com.warehouse.repository.OrderItemRepository;
import com.warehouse.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private InventoryItemService inventoryItemService;

    @InjectMocks
    private OrderService orderService;

    private User client;
    private InventoryItem bolt;
    private LocalDate deadline;

    @BeforeEach
    void setUp() {
        client = User.builder()
                .id(1L)
                .username("client1")
                .role(Role.CLIENT)
                .build();

        deadline = LocalDate.now().plusDays(7);

        bolt = InventoryItem.builder()
                .id(10L)
                .name("Bolt Box")
                .quantity(50)
                .unitPrice(BigDecimal.valueOf(9.99))
                .length(BigDecimal.ONE)
                .width(BigDecimal.ONE)
                .height(BigDecimal.valueOf(2))
                .build();
    }

    @Test
    void createOrderAddsItemsWithSharedDeadline() {
        CreateOrderRequest request = new CreateOrderRequest();

        OrderItemRequest line = new OrderItemRequest();
        line.setItemId(10L);
        line.setQuantity(5);
        line.setDeadlineDate(deadline);

        request.setItems(List.of(line));

        when(orderRepository.existsByOrderNumber(any()))
                .thenReturn(false);

        when(inventoryItemService.findById(10L))
                .thenReturn(bolt);

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(inv -> {
                    Order order = inv.getArgument(0);

                    if (order.getId() == null) {
                        order.setId(100L);
                    }

                    return order;
                });

        var response = orderService.createOrder(client, request);

        assertThat(response.getItems())
                .hasSize(1);

        assertThat(response.getItems().get(0).getRequestedQuantity())
                .isEqualTo(5);

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void createOrderRejectsQuantityAboveStock() {
        CreateOrderRequest request = new CreateOrderRequest();

        OrderItemRequest line = new OrderItemRequest();
        line.setItemId(10L);
        line.setQuantity(51);
        line.setDeadlineDate(deadline);

        request.setItems(List.of(line));

        when(orderRepository.existsByOrderNumber(any()))
                .thenReturn(false);

        when(inventoryItemService.findById(10L))
                .thenReturn(bolt);

        assertThatThrownBy(() ->
                orderService.createOrder(client, request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Not enough stock");

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrderRejectsMixedDeadlines() {
        CreateOrderRequest request = new CreateOrderRequest();

        OrderItemRequest line1 = new OrderItemRequest();
        line1.setItemId(10L);
        line1.setQuantity(1);
        line1.setDeadlineDate(deadline);

        OrderItemRequest line2 = new OrderItemRequest();
        line2.setItemId(10L);
        line2.setQuantity(1);
        line2.setDeadlineDate(deadline.plusDays(1));

        request.setItems(List.of(line1, line2));

        when(orderRepository.existsByOrderNumber(any()))
                .thenReturn(false);

        assertThatThrownBy(() ->
                orderService.createOrder(client, request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("same deadline date");

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void submitOrderMovesToAwaitingApprovalAndSetsSubmittedDate() {
        Order order = draftOrderWithItem(5);

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        var response = orderService.submitOrder(client, 100L);

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.AWAITING_APPROVAL);

        assertThat(order.getSubmittedDate())
                .isNotNull();

        assertThat(order.getDeclineReason())
                .isNull();
    }

    @Test
    void submitOrderRejectsEmptyOrder() {
        Order order = Order.builder()
                .id(100L)
                .client(client)
                .status(OrderStatus.CREATED)
                .items(new ArrayList<>())
                .build();

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.submitOrder(client, 100L)
        )
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessageContaining("no items");
    }

    @Test
    void modifyQuantityRejectsWhenExceedingStock() {
        Order order = draftOrderWithItem(5);

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.modifyQuantity(
                        client,
                        100L,
                        200L,
                        60
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Not enough stock");

        assertThat(order.getItems().get(0).getRequestedQuantity())
                .isEqualTo(5);

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void modifyQuantityUpdatesExistingItem() {
        Order order = draftOrderWithItem(5);

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        var response = orderService.modifyQuantity(
                client,
                100L,
                200L,
                10
        );

        assertThat(order.getItems())
                .hasSize(1);

        assertThat(order.getItems().get(0).getRequestedQuantity())
                .isEqualTo(10);

        assertThat(response.getItems())
                .hasSize(1);

        assertThat(response.getItems().get(0).getRequestedQuantity())
                .isEqualTo(10);

        verify(orderRepository)
                .save(order);
    }

    @Test
    void addItemAddsNewItemLine() {
        Order order = Order.builder()
                .id(100L)
                .orderNumber("ORD-TEST")
                .client(client)
                .status(OrderStatus.CREATED)
                .items(new ArrayList<>())
                .build();

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(inventoryItemService.findById(10L))
                .thenReturn(bolt);

        OrderItemRequest request = new OrderItemRequest();
        request.setItemId(10L);
        request.setQuantity(10);
        request.setDeadlineDate(deadline);

        var response = orderService.addItem(
                client,
                100L,
                request
        );

        assertThat(order.getItems())
                .hasSize(1);

        OrderItem item = order.getItems().get(0);

        assertThat(item.getItem())
                .isEqualTo(bolt);

        assertThat(item.getRequestedQuantity())
                .isEqualTo(10);

        assertThat(item.getDeadlineDate())
                .isEqualTo(deadline);

        assertThat(item.getOrder())
                .isEqualTo(order);

        assertThat(response.getItems())
                .hasSize(1);

        assertThat(response.getItems().get(0).getRequestedQuantity())
                .isEqualTo(10);

        verify(orderRepository)
                .save(order);
    }

    @Test
    void addItemRejectsDuplicateItemLine() {
        Order order = draftOrderWithItem(3);

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        when(inventoryItemService.findById(10L))
                .thenReturn(bolt);

        OrderItemRequest request = new OrderItemRequest();
        request.setItemId(10L);
        request.setQuantity(2);
        request.setDeadlineDate(deadline);

        assertThatThrownBy(() ->
                orderService.addItem(
                        client,
                        100L,
                        request
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already in this order");

        // Still only one line
        assertThat(order.getItems())
                .hasSize(1);

        // Original quantity remains unchanged
        assertThat(order.getItems().get(0).getRequestedQuantity())
                .isEqualTo(3);

        // No database save should happen
        verify(orderRepository, never())
                .save(any(Order.class));
    }

    @Test
    void cancelOrderAllowedFromApproved() {
        Order order = Order.builder()
                .id(100L)
                .client(client)
                .status(OrderStatus.APPROVED)
                .items(new ArrayList<>())
                .build();

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        var response = orderService.cancelOrder(
                client,
                100L
        );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.CANCELED);
    }

    @Test
    void cancelOrderRejectedFromUnderDelivery() {
        Order order = Order.builder()
                .id(100L)
                .client(client)
                .status(OrderStatus.UNDER_DELIVERY)
                .items(new ArrayList<>())
                .build();

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.cancelOrder(client, 100L)
        )
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void getOwnedOrderRejectsOtherClients() {
        User other = User.builder()
                .id(99L)
                .username("other")
                .build();

        Order order = Order.builder()
                .id(100L)
                .client(other)
                .status(OrderStatus.CREATED)
                .items(new ArrayList<>())
                .build();

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.addItem(
                        client,
                        100L,
                        new OrderItemRequest()
                )
        )
                .isInstanceOf(AccessDeniedException.class);
    }

    private Order draftOrderWithItem(int quantity) {
        OrderItem line = OrderItem.builder()
                .id(200L)
                .item(bolt)
                .requestedQuantity(quantity)
                .deadlineDate(deadline)
                .build();

        ArrayList<OrderItem> items = new ArrayList<>();
        items.add(line);

        Order order = Order.builder()
                .id(100L)
                .orderNumber("ORD-TEST")
                .client(client)
                .status(OrderStatus.CREATED)
                .items(items)
                .build();

        line.setOrder(order);

        return order;
    }
}