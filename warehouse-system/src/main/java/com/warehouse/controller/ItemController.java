package com.warehouse.controller;

import com.warehouse.dto.ItemRequest;
import com.warehouse.dto.ItemResponse;
import com.warehouse.service.InventoryItemService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
@Tag(name = "Items", description = "Inventory items - viewable by all authenticated users, managed by WAREHOUSE_MANAGER")
public class ItemController {

    private final InventoryItemService itemService;

    @GetMapping
    public List<ItemResponse> getAll() {
        return itemService.findAll();
    }

    @GetMapping("/{id}")
    public ItemResponse getOne(@PathVariable Long id) {
        return itemService.getResponse(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<ItemResponse> create(@Validated(ItemRequest.OnCreate.class) @RequestBody ItemRequest request) {
        return ResponseEntity.ok(itemService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ItemResponse update(@PathVariable Long id, @Validated(ItemRequest.OnUpdate.class) @RequestBody ItemRequest request) {
        return itemService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        itemService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
