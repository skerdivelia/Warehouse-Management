package com.warehouse.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class ScheduleDeliveryRequest {
    @NotNull
    private LocalDate date;
    @NotEmpty
    private List<Long> truckIds;
}
