package com.warehouse.enums;

import java.util.List;

public final class OrderStatuses {
    private OrderStatuses() {}

    public static final List<OrderStatus> RESERVING = List.of(
            OrderStatus.AWAITING_APPROVAL,
            OrderStatus.APPROVED
    );
}