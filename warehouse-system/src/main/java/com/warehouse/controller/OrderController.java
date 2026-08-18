package com.warehouse.controller;

import com.warehouse.dto.*;
import com.warehouse.entity.User;
import com.warehouse.enums.OrderStatus;
import com.warehouse.service.OrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CLIENT')")
@Tag(name = "Client Orders", description = "CLIENT: create, edit, submit, cancel own orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> create(@AuthenticationPrincipal User client,
                                                 @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.ok(orderService.createOrder(client, request));
    }

    @GetMapping
    public List<OrderResponse> myOrders(@AuthenticationPrincipal User client,
                                         @RequestParam(required = false) OrderStatus status) {
        return orderService.getClientOrders(client, status);
    }

    @PostMapping("/{orderId}/items")
    public OrderResponse addItem(@AuthenticationPrincipal User client,
                                  @PathVariable Long orderId,
                                  @Valid @RequestBody OrderItemRequest request) {
        return orderService.addItem(client, orderId, request);
    }

    @DeleteMapping("/{orderId}/items/{orderItemId}")
    public OrderResponse removeItem(@AuthenticationPrincipal User client,
                                     @PathVariable Long orderId,
                                     @PathVariable Long orderItemId) {
        return orderService.removeItem(client, orderId, orderItemId);
    }

    @PatchMapping("/{orderId}/items/{orderItemId}/quantity")
    public OrderResponse modifyQuantity(@AuthenticationPrincipal User client,
                                         @PathVariable Long orderId,
                                         @PathVariable Long orderItemId,
                                         @Valid @RequestBody ModifyQuantityRequest request) {
        return orderService.modifyQuantity(client, orderId, orderItemId, request.getQuantity());
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal User client, @PathVariable Long orderId) {
        return orderService.cancelOrder(client, orderId);
    }

    @PostMapping("/{orderId}/submit")
    public OrderResponse submit(@AuthenticationPrincipal User client, @PathVariable Long orderId) {
        return orderService.submitOrder(client, orderId);
    }
}
