package com.warehouse.repository;

import com.warehouse.entity.Delivery;
import com.warehouse.entity.Truck;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    List<Delivery> findByScheduledDate(LocalDate date);

    List<Delivery> findByScheduledDateAndTrucksContaining(LocalDate date, Truck truck);

    List<Delivery> findByOrder_StatusAndScheduledDateLessThan(
            com.warehouse.enums.OrderStatus status, LocalDate date);

    boolean existsByTrucksContaining(Truck truck);
}
