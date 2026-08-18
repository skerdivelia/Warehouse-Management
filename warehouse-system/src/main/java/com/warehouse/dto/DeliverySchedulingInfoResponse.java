package com.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
public class DeliverySchedulingInfoResponse {
    private List<LocalDate> availableDates;
    private BigDecimal requiredVolume;
    private LocalDate clientDeadline;
    private LocalDate earliestDeliveryDate;
    private LocalDate latestDeliveryDate;
    private int schedulingWindowDays;
    private BigDecimal totalFleetCapacity;
    private int registeredTrucks;
    private List<String> blockingReasons;
}
