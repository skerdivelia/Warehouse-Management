package com.warehouse.service;

import com.warehouse.dto.OrderResponse;
import com.warehouse.dto.OrderSummaryResponse;
import com.warehouse.entity.Order;
import com.warehouse.enums.OrderStatus;
import com.warehouse.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderManagementService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> listOrders(OrderStatus statusFilter) {
        List<Order> orders = statusFilter == null
                ? orderRepository.findAllOrderByNewestFirst()
                : orderRepository.findByStatusOrderByNewestFirst(statusFilter);

        return orders.stream()
                .map(o -> new OrderSummaryResponse(
                        o.getId(), o.getOrderNumber(), o.getStatus(),
                        o.getCreatedDate(), o.getSubmittedDate(),
                        o.getClient().getUsername(), o.getItems().size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getDetail(Long orderId) {
        Order order = orderService.findEntityById(orderId);
        return orderService.toResponse(order);
    }

    @Transactional
    public OrderResponse approve(Long orderId) {
        Order order = orderService.findEntityById(orderId);
        OrderStateMachine.assertTransition(order.getStatus(), OrderStatus.APPROVED);
        order.setStatus(OrderStatus.APPROVED);
        order.setDeclineReason(null);
        log.info("Order {} approved", order.getOrderNumber());
        return orderService.toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse decline(Long orderId, String reason) {
        Order order = orderService.findEntityById(orderId);
        OrderStateMachine.assertTransition(order.getStatus(), OrderStatus.DECLINED);
        order.setStatus(OrderStatus.DECLINED);
        order.setDeclineReason(reason);
        log.info("Order {} declined. Reason: {}", order.getOrderNumber(), reason);
        return orderService.toResponse(orderRepository.save(order));
    }
}
