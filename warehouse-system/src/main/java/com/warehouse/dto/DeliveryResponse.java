package com.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
public class DeliveryResponse {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private LocalDate scheduledDate;
    private List<TruckSummary> trucks;

    @Data
    @AllArgsConstructor
    public static class TruckSummary {
        private Long id;
        private String licensePlate;
        private String chassisNumber;
    }
}
