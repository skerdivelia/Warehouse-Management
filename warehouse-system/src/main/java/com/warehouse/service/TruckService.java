package com.warehouse.service;

import com.warehouse.dto.TruckRequest;
import com.warehouse.entity.Truck;
import com.warehouse.exception.ResourceNotFoundException;
import com.warehouse.repository.DeliveryRepository;
import com.warehouse.repository.TruckRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TruckService {

    private final TruckRepository truckRepository;
    private final DeliveryRepository deliveryRepository;

    public List<Truck> findAll() {
        return truckRepository.findAll();
    }

    public Truck findById(Long id) {
        return truckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Truck not found: " + id));
    }

    @Transactional
    public Truck create(TruckRequest request) {
        if (truckRepository.existsByChassisNumber(request.getChassisNumber())) {
            throw new IllegalArgumentException("Chassis number already exists");
        }
        if (truckRepository.existsByLicensePlate(request.getLicensePlate())) {
            throw new IllegalArgumentException("License plate already exists");
        }
        Truck truck = Truck.builder()
                .chassisNumber(request.getChassisNumber())
                .licensePlate(request.getLicensePlate())
                .containerVolume(request.getContainerVolume())
                .build();
        Truck saved = truckRepository.save(truck);
        log.info("Created truck '{}'", saved.getLicensePlate());
        return saved;
    }

    @Transactional
    public Truck update(Long id, TruckRequest request) {
        Truck truck = findById(id);
        truck.setChassisNumber(request.getChassisNumber());
        truck.setLicensePlate(request.getLicensePlate());
        truck.setContainerVolume(request.getContainerVolume());
        return truckRepository.save(truck);
    }

    @Transactional
    public void delete(Long id) {
        Truck truck = findById(id);
        // Same reason as InventoryItemService.delete: report the real cause instead of
        // letting the join-table FK constraint surface as a generic conflict.
        if (deliveryRepository.existsByTrucksContaining(truck)) {
            throw new IllegalArgumentException(
                    "Truck '" + truck.getLicensePlate()
                            + "' is assigned to one or more deliveries and cannot be deleted");
        }
        truckRepository.delete(truck);
        log.info("Deleted truck '{}'", truck.getLicensePlate());
    }
}
