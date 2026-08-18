package com.warehouse.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDate;

@Data
public class OrderItemRequest {
    @NotNull
    private Long itemId;
    @NotNull @Positive
    private Integer quantity;
    @NotNull
    private LocalDate deadlineDate;
}
