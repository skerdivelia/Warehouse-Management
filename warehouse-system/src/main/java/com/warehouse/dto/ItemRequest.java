package com.warehouse.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ItemRequest {

    @NotBlank
    private String name;

    @NotNull
    @Min(value = 1, groups = OnCreate.class)
    @PositiveOrZero(groups = OnUpdate.class)
    private Integer quantity;

    @NotNull @Positive
    private BigDecimal unitPrice;

    @NotNull @Positive
    private BigDecimal length;

    @NotNull @Positive
    private BigDecimal width;

    @NotNull @Positive
    private BigDecimal height;

    public interface OnCreate {}
    public interface OnUpdate {}
}