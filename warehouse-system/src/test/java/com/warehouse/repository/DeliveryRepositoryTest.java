package com.warehouse.repository;

import com.warehouse.entity.Delivery;
import com.warehouse.entity.Order;
import com.warehouse.entity.User;
import com.warehouse.enums.OrderStatus;
import com.warehouse.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The fulfillment cutoff lives in the derived query name, so it can only be proven
 * against a real database - a mocked repository would just echo back the stub.
 */
@DataJpaTest
class DeliveryRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 8, 17);

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private DeliveryRepository deliveryRepository;

    private User client;

    @BeforeEach
    void setUp() {
        client = entityManager.persist(User.builder()
                .username("client")
                .email("client@warehouse.com")
                .password("hashed")
                .role(Role.CLIENT)
                .enabled(true)
                .build());
    }

    private void persistDelivery(LocalDate scheduledDate, OrderStatus status, String orderNumber) {
        Order order = entityManager.persist(Order.builder()
                .orderNumber(orderNumber)
                .client(client)
                .status(status)
                .createdDate(LocalDateTime.now())
                .build());

        entityManager.persist(Delivery.builder()
                .order(order)
                .scheduledDate(scheduledDate)
                .build());
    }

    @Test
    void selectsOnlyDeliveriesScheduledStrictlyBeforeTheCutoff() {

        persistDelivery(TODAY.minusDays(1), OrderStatus.UNDER_DELIVERY, "ORD-PAST");
        persistDelivery(TODAY, OrderStatus.UNDER_DELIVERY, "ORD-TODAY");
        persistDelivery(TODAY.plusDays(1), OrderStatus.UNDER_DELIVERY, "ORD-FUTURE");
        entityManager.flush();

        List<Delivery> due = deliveryRepository.findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, TODAY);

        // ORD-TODAY is the regression guard: with LessThanEqual it would be closed at 01:00,
        // hours before the truck actually leaves.
        assertThat(due)
                .extracting(delivery -> delivery.getOrder().getOrderNumber())
                .containsExactly("ORD-PAST");
    }

    @Test
    void ignoresOrdersThatAreNotUnderDelivery() {

        persistDelivery(TODAY.minusDays(1), OrderStatus.FULFILLED, "ORD-DONE");
        persistDelivery(TODAY.minusDays(1), OrderStatus.CANCELED, "ORD-VOID");
        entityManager.flush();

        List<Delivery> due = deliveryRepository.findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, TODAY);

        assertThat(due).isEmpty();
    }
}
