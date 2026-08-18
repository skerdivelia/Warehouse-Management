package com.warehouse.service;

import com.warehouse.entity.Delivery;
import com.warehouse.entity.Order;
import com.warehouse.enums.OrderStatus;
import com.warehouse.repository.DeliveryRepository;
import com.warehouse.repository.InventoryItemRepository;
import com.warehouse.repository.TruckRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers the daily fulfillment job. The cutoff is passed in rather than read from the
 * system clock, so these tests do not depend on the day they run.
 */
@ExtendWith(MockitoExtension.class)
class DeliveryFulfillmentTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 8, 17);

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

    private Delivery deliveryScheduledOn(LocalDate date, String orderNumber) {
        Order order = Order.builder()
                .orderNumber(orderNumber)
                .status(OrderStatus.UNDER_DELIVERY)
                .build();

        return Delivery.builder()
                .order(order)
                .scheduledDate(date)
                .build();
    }

    @Test
    void marksOrdersFulfilledOnceTheirDeliveryDateHasPassed() {

        Delivery yesterday = deliveryScheduledOn(TODAY.minusDays(1), "ORD-PAST");

        when(deliveryRepository.findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, TODAY))
                .thenReturn(List.of(yesterday));

        int fulfilled = deliveryService.fulfillDeliveriesScheduledBefore(TODAY);

        assertThat(fulfilled).isEqualTo(1);
        assertThat(yesterday.getOrder().getStatus())
                .isEqualTo(OrderStatus.FULFILLED);
    }

    @Test
    void asksForDeliveriesStrictlyBeforeTheCutoff() {

        when(deliveryRepository.findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, TODAY))
                .thenReturn(List.of());

        deliveryService.fulfillDeliveriesScheduledBefore(TODAY);

        // The job runs at 01:00, so a delivery dated TODAY must not be part of the batch.
        verify(deliveryRepository).findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, TODAY);
    }

    @Test
    void reportsZeroWhenNothingIsDue() {

        when(deliveryRepository.findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, TODAY))
                .thenReturn(List.of());

        assertThat(deliveryService.fulfillDeliveriesScheduledBefore(TODAY))
                .isZero();
    }
}
