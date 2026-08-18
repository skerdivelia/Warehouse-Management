package com.warehouse.controller;

import com.warehouse.dto.DeliveryResponse;
import com.warehouse.dto.DeliverySchedulingInfoResponse;
import com.warehouse.dto.ScheduleDeliveryRequest;
import com.warehouse.entity.Truck;
import com.warehouse.service.DeliveryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/manager/orders/{orderId}/delivery")
@RequiredArgsConstructor
@PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
@Tag(name = "Deliveries", description = "WAREHOUSE_MANAGER: schedule deliveries for approved orders")
public class DeliveryController {

    private final DeliveryService deliveryService;

    @GetMapping("/scheduling-info")
    public DeliverySchedulingInfoResponse schedulingInfo(@PathVariable Long orderId) {
        return deliveryService.getSchedulingInfo(orderId);
    }

    @GetMapping("/available-dates")
    public List<LocalDate> availableDates(@PathVariable Long orderId) {
        return deliveryService.getAvailableDeliveryDates(orderId);
    }

    @GetMapping("/available-trucks")
    public List<Truck> availableTrucks(@PathVariable Long orderId,
                                        @RequestParam LocalDate date) {
        return deliveryService.getAvailableTrucks(orderId, date);
    }

    @PostMapping("/schedule")
    public ResponseEntity<DeliveryResponse> schedule(@PathVariable Long orderId,
                                                       @Valid @RequestBody ScheduleDeliveryRequest request) {
        DeliveryResponse response = deliveryService.scheduleDelivery(orderId, request.getDate(), request.getTruckIds());
        return ResponseEntity.ok(response);
    }
}
