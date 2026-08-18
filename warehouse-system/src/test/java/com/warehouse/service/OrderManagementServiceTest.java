package com.warehouse.service;

import com.warehouse.entity.Order;
import com.warehouse.entity.User;
import com.warehouse.enums.OrderStatus;
import com.warehouse.enums.Role;
import com.warehouse.exception.InvalidOrderStateException;
import com.warehouse.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderManagementServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderManagementService orderManagementService;

    @Test
    void approveMovesOrderToApproved() {
        Order order = awaitingOrder();
        when(orderService.findEntityById(1L)).thenReturn(order);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderService.toResponse(any(Order.class))).thenReturn(
                new com.warehouse.dto.OrderResponse(1L, "ORD-1", OrderStatus.APPROVED,
                        null, null, null, "client", null));

        orderManagementService.approve(1L);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.APPROVED);
        assertThat(order.getDeclineReason()).isNull();
        verify(orderRepository).save(order);
    }

    @Test
    void approveRejectedFromCreated() {
        Order order = Order.builder().id(1L).status(OrderStatus.CREATED).build();
        when(orderService.findEntityById(1L)).thenReturn(order);

        assertThatThrownBy(() -> orderManagementService.approve(1L))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void declineStoresReason() {
        Order order = awaitingOrder();
        when(orderService.findEntityById(1L)).thenReturn(order);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderService.toResponse(any(Order.class))).thenReturn(
                new com.warehouse.dto.OrderResponse(1L, "ORD-1", OrderStatus.DECLINED,
                        null, null, "Out of stock temporarily", "client", null));

        orderManagementService.decline(1L, "Out of stock temporarily");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DECLINED);
        assertThat(order.getDeclineReason()).isEqualTo("Out of stock temporarily");
    }

    @Test
    void listOrdersUsesSubmittedDateDesc() {
        Order newer = Order.builder().id(2L).orderNumber("ORD-2")
                .status(OrderStatus.APPROVED)
                .submittedDate(LocalDateTime.now())
                .client(User.builder().username("c1").build())
                .items(new ArrayList<>())
                .build();
        when(orderRepository.findAllOrderByNewestFirst()).thenReturn(List.of(newer));

        var summaries = orderManagementService.listOrders(null);

        assertThat(summaries).hasSize(1);
        assertThat(summaries.get(0).getOrderNumber()).isEqualTo("ORD-2");
    }

    private Order awaitingOrder() {
        return Order.builder()
                .id(1L)
                .orderNumber("ORD-1")
                .status(OrderStatus.AWAITING_APPROVAL)
                .client(User.builder().id(1L).username("client").role(Role.CLIENT).build())
                .build();
    }
}
