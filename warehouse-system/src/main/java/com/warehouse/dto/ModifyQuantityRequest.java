package com.warehouse.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class ModifyQuantityRequest {
    @NotNull @Positive
    private Integer quantity;
}
