package com.warehouse.service;

import com.warehouse.dto.*;
import com.warehouse.entity.InventoryItem;
import com.warehouse.entity.Order;
import com.warehouse.entity.OrderItem;
import com.warehouse.entity.User;
import com.warehouse.enums.OrderStatus;
import com.warehouse.enums.OrderStatuses;
import com.warehouse.exception.InvalidOrderStateException;
import com.warehouse.exception.ResourceNotFoundException;
import com.warehouse.repository.OrderItemRepository;
import com.warehouse.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryItemService inventoryItemService;
    private static final List<OrderStatus> RESERVING_STATUSES = List.of(
            OrderStatus.CREATED,
            OrderStatus.AWAITING_APPROVAL
    );

    @Transactional
    public OrderResponse createOrder(User client, CreateOrderRequest request) {
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .client(client)
                .status(OrderStatus.CREATED)
                .createdDate(LocalDateTime.now())
                .build();

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            validateSameDeadlineAcrossLines(request.getItems());
            for (OrderItemRequest itemReq : request.getItems()) {
                addItemInternal(order, itemReq);
            }
        }

        Order saved = orderRepository.save(order);

        log.info("Client '{}' created order {}", client.getUsername(), saved.getOrderNumber());
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse addItem(User client, Long orderId, OrderItemRequest request) {
        Order order = getOwnedOrder(client, orderId);
        OrderStateMachine.assertEditable(order.getStatus());
        addItemInternal(order, request);
        return toResponse(orderRepository.save(order));
    }

    private void addItemInternal(Order order, OrderItemRequest request) {
        InventoryItem item = inventoryItemService.findById(request.getItemId());

        validateDeadlineDate(request.getDeadlineDate());
        validateSameDeadlineAsExistingItems(order, request.getDeadlineDate());

        Optional<OrderItem> existingLine = order.getItems().stream()
                .filter(oi -> oi.getItem().getId().equals(item.getId()))
                .findFirst();

        if (existingLine.isPresent()) {
            throw new IllegalArgumentException(
                    "Item '" + item.getName() + "' is already in this order. "
                            + "Change the existing quantity instead."
            );
        }

        assertStockAvailable(
                order,
                item,
                request.getQuantity(),
                null
        );

        OrderItem orderItem = OrderItem.builder()
                .order(order)
                .item(item)
                .requestedQuantity(request.getQuantity())
                .deadlineDate(request.getDeadlineDate())
                .build();

        order.getItems().add(orderItem);
    }

    @Transactional
    public OrderResponse removeItem(User client, Long orderId, Long orderItemId) {
        Order order = getOwnedOrder(client, orderId);
        OrderStateMachine.assertEditable(order.getStatus());

        boolean removed = order.getItems().removeIf(oi -> oi.getId().equals(orderItemId));
        if (!removed) {
            throw new ResourceNotFoundException("Order item not found in this order: " + orderItemId);
        }
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse modifyQuantity(User client, Long orderId, Long orderItemId, int newQuantity) {
        Order order = getOwnedOrder(client, orderId);
        OrderStateMachine.assertEditable(order.getStatus());

        OrderItem orderItem = order.getItems().stream()
                .filter(oi -> oi.getId().equals(orderItemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Order item not found in this order: " + orderItemId));

        assertStockAvailable(order, orderItem.getItem(), newQuantity, orderItemId);
        orderItem.setRequestedQuantity(newQuantity);
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(User client, Long orderId) {
        Order order = getOwnedOrder(client, orderId);
        OrderStateMachine.assertCancelable(order.getStatus());
        order.setStatus(OrderStatus.CANCELED);
        log.info("Order {} canceled by client '{}'", order.getOrderNumber(), client.getUsername());
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse submitOrder(User client, Long orderId) {
        Order order = getOwnedOrder(client, orderId);
        OrderStateMachine.assertSubmittable(order.getStatus());

        if (order.getItems().isEmpty()) {
            throw new InvalidOrderStateException("Cannot submit an order with no items");
        }

        assertAllLinesHaveStock(order);

        OrderStateMachine.assertTransition(order.getStatus(), OrderStatus.AWAITING_APPROVAL);
        order.setStatus(OrderStatus.AWAITING_APPROVAL);
        order.setSubmittedDate(LocalDateTime.now());
        order.setDeclineReason(null);

        log.info("Order {} submitted by client '{}'", order.getOrderNumber(), client.getUsername());
        return toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getClientOrders(User client, OrderStatus statusFilter) {
        List<Order> orders = statusFilter == null
                ? orderRepository.findByClientOrderByNewestFirst(client)
                : orderRepository.findByClientAndStatusOrderByNewestFirst(client, statusFilter);
        return orders.stream().map(this::toResponse).toList();
    }

    public Order findEntityById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }

    private Order getOwnedOrder(User client, Long orderId) {
        Order order = findEntityById(orderId);
        if (!order.getClient().getId().equals(client.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not your order");
        }
        return order;
    }

    private void validateSameDeadlineAcrossLines(List<OrderItemRequest> items) {
        LocalDate firstDeadline = items.get(0).getDeadlineDate();
        validateDeadlineDate(firstDeadline);
        for (OrderItemRequest item : items) {
            if (item.getDeadlineDate() == null || !item.getDeadlineDate().equals(firstDeadline)) {
                throw new IllegalArgumentException("All items in an order must share the same deadline date");
            }
        }
    }

    private void validateDeadlineDate(LocalDate deadlineDate) {
        if (deadlineDate == null) {
            throw new IllegalArgumentException("Deadline date is required for each order item");
        }
        if (deadlineDate.isBefore(LocalDate.now().plusDays(1))) {
            throw new IllegalArgumentException(
                    "Deadline date must be at least tomorrow — deliveries are scheduled from the next day onward");
        }
    }

    private void validateSameDeadlineAsExistingItems(Order order, LocalDate deadlineDate) {
        for (OrderItem existing : order.getItems()) {
            if (existing.getDeadlineDate() != null && !existing.getDeadlineDate().equals(deadlineDate)) {
                throw new IllegalArgumentException("All items in an order must share the same deadline date");
            }
        }
    }

    private int requestedQuantityForItem(Order order, Long itemId, Long excludeOrderItemId) {
        return order.getItems().stream()
                .filter(oi -> oi.getItem().getId().equals(itemId))
                .filter(oi -> excludeOrderItemId == null || !oi.getId().equals(excludeOrderItemId))
                .mapToInt(OrderItem::getRequestedQuantity)
                .sum();
    }

    private void assertStockAvailable(Order order, InventoryItem item, int totalRequestedForLine,
                                      Long excludeOrderItemId) {
        int alreadyRequestedInThisOrder = requestedQuantityForItem(order, item.getId(), excludeOrderItemId);

        int reservedElsewhere = orderItemRepository.findByItem_IdAndOrder_StatusIn(item.getId(), OrderStatuses.RESERVING)
                .stream()
                .filter(oi -> order.getId() == null || !oi.getOrder().getId().equals(order.getId()))
                .mapToInt(OrderItem::getRequestedQuantity)
                .sum();

        int totalForItem = alreadyRequestedInThisOrder + reservedElsewhere + totalRequestedForLine;

        if (item.getQuantity() < totalForItem) {
            int actuallyAvailable = item.getQuantity() - reservedElsewhere - alreadyRequestedInThisOrder;
            throw new IllegalArgumentException(
                    "Not enough stock for item '" + item.getName() + "'. Available: "
                            + Math.max(actuallyAvailable, 0) + ", requested: " + totalRequestedForLine);
        }
    }

    private void assertAllLinesHaveStock(Order order) {
        for (OrderItem line : order.getItems()) {
            assertStockAvailable(order, line.getItem(), line.getRequestedQuantity(), line.getId());
        }
    }

    private String generateOrderNumber() {
        String candidate;
        do {
            String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            candidate = "ORD-" + datePart + "-" + randomPart;
        } while (orderRepository.existsByOrderNumber(candidate));
        return candidate;
    }

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(oi -> new OrderItemResponse(
                        oi.getId(), oi.getItem().getId(), oi.getItem().getName(),
                        oi.getRequestedQuantity(), oi.getDeadlineDate(), oi.getItem().getPackageVolume()))
                .toList();

        return new OrderResponse(
                order.getId(), order.getOrderNumber(), order.getStatus(),
                order.getCreatedDate(), order.getSubmittedDate(), order.getDeclineReason(),
                order.getClient().getUsername(), items);
    }
}