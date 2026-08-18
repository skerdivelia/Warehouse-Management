package com.warehouse.service;

import com.warehouse.enums.OrderStatus;
import com.warehouse.exception.InvalidOrderStateException;

import java.util.Map;
import java.util.Set;

/**
 * Centralizes every allowed order status transition so business rules
 * are enforced consistently instead of scattered checks in controllers/services.
 */
public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.CREATED, Set.of(OrderStatus.AWAITING_APPROVAL, OrderStatus.CANCELED),
            OrderStatus.AWAITING_APPROVAL, Set.of(OrderStatus.APPROVED, OrderStatus.DECLINED, OrderStatus.CANCELED),
            OrderStatus.APPROVED, Set.of(OrderStatus.UNDER_DELIVERY, OrderStatus.CANCELED),
            OrderStatus.DECLINED, Set.of(OrderStatus.AWAITING_APPROVAL, OrderStatus.CANCELED),
            OrderStatus.UNDER_DELIVERY, Set.of(OrderStatus.FULFILLED),
            OrderStatus.FULFILLED, Set.of(),
            OrderStatus.CANCELED, Set.of()
    );

    private OrderStateMachine() {}

    public static void assertTransition(OrderStatus from, OrderStatus to) {
        Set<OrderStatus> allowed = TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new InvalidOrderStateException(
                    "Cannot transition order from " + from + " to " + to);
        }
    }

    // Client can edit items (add/remove/modify qty) only in these statuses
    public static void assertEditable(OrderStatus status) {
        if (status != OrderStatus.CREATED && status != OrderStatus.DECLINED) {
            throw new InvalidOrderStateException(
                    "Order can only be modified while CREATED or DECLINED, current status: " + status);
        }
    }

    // Client can cancel unless FULFILLED, UNDER_DELIVERY or already CANCELED
    public static void assertCancelable(OrderStatus status) {
        if (status == OrderStatus.FULFILLED || status == OrderStatus.UNDER_DELIVERY
                || status == OrderStatus.CANCELED) {
            throw new InvalidOrderStateException(
                    "Order cannot be canceled while status is " + status);
        }
    }

    // Client can submit only from CREATED or DECLINED
    public static void assertSubmittable(OrderStatus status) {
        if (status != OrderStatus.CREATED && status != OrderStatus.DECLINED) {
            throw new InvalidOrderStateException(
                    "Order can only be submitted while CREATED or DECLINED, current status: " + status);
        }
    }
}
