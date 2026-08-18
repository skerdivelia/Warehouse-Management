package com.warehouse.controller;

import com.warehouse.dto.DeclineRequest;
import com.warehouse.dto.OrderResponse;
import com.warehouse.dto.OrderSummaryResponse;
import com.warehouse.enums.OrderStatus;
import com.warehouse.service.OrderManagementService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manager/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
@Tag(name = "Manager Orders", description = "WAREHOUSE_MANAGER: view all orders, approve/decline")
public class ManagerOrderController {

    private final OrderManagementService managementService;

    @GetMapping
    public List<OrderSummaryResponse> listOrders(@RequestParam(required = false) OrderStatus status) {
        return managementService.listOrders(status);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getDetail(@PathVariable Long orderId) {
        return managementService.getDetail(orderId);
    }

    @PostMapping("/{orderId}/approve")
    public OrderResponse approve(@PathVariable Long orderId) {
        return managementService.approve(orderId);
    }

    @PostMapping("/{orderId}/decline")
    public OrderResponse decline(@PathVariable Long orderId, @RequestBody(required = false) DeclineRequest request) {
        String reason = request != null ? request.getReason() : null;
        return managementService.decline(orderId, reason);
    }
}
