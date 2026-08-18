package com.warehouse.service;

import com.warehouse.entity.*;
import com.warehouse.enums.OrderStatus;
import com.warehouse.exception.InvalidOrderStateException;
import com.warehouse.repository.DeliveryRepository;
import com.warehouse.repository.InventoryItemRepository;
import com.warehouse.repository.TruckRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private TruckRepository truckRepository;

    @Mock
    private InventoryItemRepository inventoryItemRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private SystemConfigService configService;

    @InjectMocks
    private DeliveryService deliveryService;

    private Order approvedOrder;
    private InventoryItem item;
    private Truck smallTruck;
    private Truck largeTruck;

    @BeforeEach
    void setUp() {
        item = InventoryItem.builder()
                .id(1L)
                .name("Widget")
                .quantity(100)
                .unitPrice(BigDecimal.TEN)
                .length(BigDecimal.valueOf(2))
                .width(BigDecimal.valueOf(2))
                .height(BigDecimal.valueOf(2))
                .build();

        OrderItem orderItem = OrderItem.builder()
                .id(1L)
                .item(item)
                .requestedQuantity(2)
                .deadlineDate(LocalDate.now().plusDays(14))
                .build();

        approvedOrder = Order.builder()
                .id(1L)
                .orderNumber("ORD-001")
                .status(OrderStatus.APPROVED)
                .items(new ArrayList<>(List.of(orderItem)))
                .build();
        orderItem.setOrder(approvedOrder);

        smallTruck = Truck.builder().id(1L).licensePlate("SM-001").containerVolume(BigDecimal.valueOf(10)).build();
        largeTruck = Truck.builder().id(2L).licensePlate("LG-001").containerVolume(BigDecimal.valueOf(20)).build();
    }

    @Test
    void scheduleDeliveryAcceptsMultipleTrucksWhenCombinedVolumeIsEnough() {
        LocalDate deliveryDate = nextWeekday(LocalDate.now().plusDays(1));
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);
        when(configService.getSchedulingWindowDays()).thenReturn(30);
        when(truckRepository.findById(1L)).thenReturn(java.util.Optional.of(smallTruck));
        when(truckRepository.findById(2L)).thenReturn(java.util.Optional.of(largeTruck));
        when(deliveryRepository.findByScheduledDateAndTrucksContaining(eq(deliveryDate), any()))
                .thenReturn(List.of());
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(inv -> inv.getArgument(0));
        when(inventoryItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Order volume = 2 items × 8 m³ = 16 m³; two trucks 10+20 = 30 m³
        var response = deliveryService.scheduleDelivery(1L, deliveryDate, List.of(1L, 2L));

        assertThat(response.getTrucks()).hasSize(2);
        assertThat(approvedOrder.getStatus()).isEqualTo(OrderStatus.UNDER_DELIVERY);
        assertThat(item.getQuantity()).isEqualTo(98);
    }

    @Test
    void scheduleDeliveryRejectsInsufficientCombinedVolume() {
        LocalDate deliveryDate = nextWeekday(LocalDate.now().plusDays(1));
        Truck tinyTruck = Truck.builder().id(3L).licensePlate("TN-001").containerVolume(BigDecimal.ONE).build();
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);
        when(configService.getSchedulingWindowDays()).thenReturn(30);
        when(truckRepository.findById(3L)).thenReturn(java.util.Optional.of(tinyTruck));

        assertThatThrownBy(() -> deliveryService.scheduleDelivery(1L, deliveryDate, List.of(3L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("combined volume");
    }

    @Test
    void scheduleDeliveryRejectsWeekend() {
        LocalDate saturday = nextSaturday();
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);

        assertThatThrownBy(() -> deliveryService.scheduleDelivery(1L, saturday, List.of(2L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("weekend");
    }

    @Test
    void scheduleDeliveryRejectsBusyTruck() {
        LocalDate deliveryDate = nextWeekday(LocalDate.now().plusDays(1));
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);
        when(configService.getSchedulingWindowDays()).thenReturn(30);
        when(truckRepository.findById(2L)).thenReturn(java.util.Optional.of(largeTruck));
        when(deliveryRepository.findByScheduledDateAndTrucksContaining(deliveryDate, largeTruck))
                .thenReturn(List.of(Delivery.builder().id(99L).build()));

        assertThatThrownBy(() -> deliveryService.scheduleDelivery(1L, deliveryDate, List.of(2L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already assigned");
    }

    @Test
    void scheduleDeliveryOnlyAllowedForApprovedOrders() {
        approvedOrder.setStatus(OrderStatus.AWAITING_APPROVAL);
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);

        assertThatThrownBy(() ->
                deliveryService.scheduleDelivery(1L, LocalDate.now().plusDays(2), List.of(2L)))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void getAvailableDeliveryDatesSkipsWeekendsAndChecksCombinedCapacity() {
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);
        when(configService.getSchedulingWindowDays()).thenReturn(7);
        when(truckRepository.findAll()).thenReturn(List.of(smallTruck, largeTruck));
        when(deliveryRepository.findByScheduledDate(any())).thenReturn(List.of());

        List<LocalDate> dates = deliveryService.getAvailableDeliveryDates(1L);

        assertThat(dates).noneMatch(d -> d.getDayOfWeek() == DayOfWeek.SATURDAY
                || d.getDayOfWeek() == DayOfWeek.SUNDAY);
        assertThat(dates).isNotEmpty();
    }

    @Test
    void getAvailableTrucksReturnsOnlyFreeTrucksOnDate() {
        LocalDate deliveryDate = nextWeekday(LocalDate.now().plusDays(1));
        when(orderService.findEntityById(1L)).thenReturn(approvedOrder);
        when(configService.getSchedulingWindowDays()).thenReturn(30);
        when(truckRepository.findAll()).thenReturn(List.of(smallTruck, largeTruck));
        when(deliveryRepository.findByScheduledDate(deliveryDate)).thenReturn(List.of(
                Delivery.builder().trucks(new HashSet<>(Set.of(smallTruck))).build()
        ));

        List<Truck> available = deliveryService.getAvailableTrucks(1L, deliveryDate);

        assertThat(available).containsExactly(largeTruck);
    }

    private LocalDate nextSaturday() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() != DayOfWeek.SATURDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private LocalDate nextWeekday(LocalDate start) {
        LocalDate date = start;
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }
}
