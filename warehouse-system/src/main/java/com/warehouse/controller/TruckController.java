package com.warehouse.controller;

import com.warehouse.dto.TruckRequest;
import com.warehouse.entity.Truck;
import com.warehouse.service.TruckService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trucks")
@RequiredArgsConstructor
@PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
@Tag(name = "Trucks", description = "WAREHOUSE_MANAGER: manage trucks")
public class TruckController {

    private final TruckService truckService;

    @GetMapping
    public List<Truck> getAll() {
        return truckService.findAll();
    }

    @GetMapping("/{id}")
    public Truck getOne(@PathVariable Long id) {
        return truckService.findById(id);
    }

    @PostMapping
    public ResponseEntity<Truck> create(@Valid @RequestBody TruckRequest request) {
        return ResponseEntity.ok(truckService.create(request));
    }

    @PutMapping("/{id}")
    public Truck update(@PathVariable Long id, @Valid @RequestBody TruckRequest request) {
        return truckService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        truckService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
