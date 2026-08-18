package com.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TruckRequest {
    @NotBlank
    private String chassisNumber;
    @NotBlank
    private String licensePlate;
    @NotNull @Positive
    private BigDecimal containerVolume;
}
