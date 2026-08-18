package com.warehouse.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {

    /**
     * @Valid cascades into each line so the @Positive on OrderItemRequest.quantity is
     * actually enforced. Without it a negative quantity reaches the database and then
     * *increases* stock when the delivery is scheduled.
     */
    @Valid
    private List<OrderItemRequest> items;
}
