package com.warehouse.service;

import com.warehouse.dto.TruckRequest;
import com.warehouse.entity.Truck;
import com.warehouse.repository.DeliveryRepository;
import com.warehouse.repository.TruckRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TruckServiceTest {

    @Mock
    private TruckRepository truckRepository;

    @Mock
    private DeliveryRepository deliveryRepository;

    @InjectMocks
    private TruckService truckService;

    @Test
    void createRejectsDuplicateLicensePlate() {
        TruckRequest request = new TruckRequest();
        request.setChassisNumber("CH-001");
        request.setLicensePlate("AB-123");
        request.setContainerVolume(BigDecimal.TEN);

        when(truckRepository.existsByChassisNumber("CH-001")).thenReturn(false);
        when(truckRepository.existsByLicensePlate("AB-123")).thenReturn(true);

        assertThatThrownBy(() -> truckService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("License plate already exists");

        verify(truckRepository, never()).save(any());
    }

    @Test
    void createSucceedsWithUniqueIdentifiers() {
        TruckRequest request = new TruckRequest();
        request.setChassisNumber("CH-001");
        request.setLicensePlate("AB-123");
        request.setContainerVolume(BigDecimal.valueOf(15));

        when(truckRepository.existsByChassisNumber("CH-001")).thenReturn(false);
        when(truckRepository.existsByLicensePlate("AB-123")).thenReturn(false);
        when(truckRepository.save(any(Truck.class))).thenAnswer(inv -> {
            Truck truck = inv.getArgument(0);
            truck.setId(1L);
            return truck;
        });

        Truck created = truckService.create(request);

        assertThat(created.getLicensePlate()).isEqualTo("AB-123");
        assertThat(created.getContainerVolume()).isEqualByComparingTo(BigDecimal.valueOf(15));
    }

    @Test
    void deleteBlockedWhenAssignedToDelivery() {
        Truck truck = Truck.builder().id(1L).licensePlate("AB-123").build();
        when(truckRepository.findById(1L)).thenReturn(Optional.of(truck));
        when(deliveryRepository.existsByTrucksContaining(truck)).thenReturn(true);

        assertThatThrownBy(() -> truckService.delete(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("assigned to one or more deliveries");

        verify(truckRepository, never()).delete(any());
    }
}
