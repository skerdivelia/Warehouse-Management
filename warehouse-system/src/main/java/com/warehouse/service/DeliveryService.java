package com.warehouse.service;

import com.warehouse.dto.DeliveryResponse;
import com.warehouse.dto.DeliverySchedulingInfoResponse;
import com.warehouse.entity.*;
import com.warehouse.enums.OrderStatus;
import com.warehouse.exception.InvalidOrderStateException;
import com.warehouse.exception.ResourceNotFoundException;
import com.warehouse.repository.DeliveryRepository;
import com.warehouse.repository.InventoryItemRepository;
import com.warehouse.repository.TruckRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final TruckRepository truckRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final OrderService orderService;
    private final SystemConfigService configService;

    /**
     * Returns all dates within the admin-configured window (starting tomorrow)
     * on which this order COULD be scheduled, i.e.:
     *  - not a weekend
     *  - enough combined free truck volume (trucks not already booked that day) to cover the order's volume
     */
    @Transactional(readOnly = true)
    public List<LocalDate> getAvailableDeliveryDates(Long orderId) {
        return getSchedulingInfo(orderId).getAvailableDates();
    }

    @Transactional(readOnly = true)
    public DeliverySchedulingInfoResponse getSchedulingInfo(Long orderId) {
        Order order = orderService.findEntityById(orderId);
        if (order.getStatus() != OrderStatus.APPROVED) {
            throw new InvalidOrderStateException("Delivery can only be scheduled for APPROVED orders");
        }

        BigDecimal requiredVolume = calculateOrderVolume(order);
        int windowDays = configService.getSchedulingWindowDays();
        List<Truck> allTrucks = truckRepository.findAll();
        LocalDate latestDeadline = getLatestDeadline(order);
        LocalDate earliest = LocalDate.now().plusDays(1);
        LocalDate windowEnd = LocalDate.now().plusDays(windowDays);
        LocalDate latest = windowEnd;
        if (latestDeadline != null && latestDeadline.isBefore(latest)) {
            latest = latestDeadline;
        }

        List<String> blockingReasons = new ArrayList<>();
        BigDecimal fleetCapacity = allTrucks.stream()
                .map(Truck::getContainerVolume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (allTrucks.isEmpty()) {
            blockingReasons.add("No trucks are registered. Add trucks under Fleet management first.");
        } else if (fleetCapacity.compareTo(requiredVolume) < 0) {
            blockingReasons.add(String.format(
                    "Total fleet capacity (%.2f m³) is less than the order volume (%.2f m³). Add larger trucks or ask the client to split the order.",
                    fleetCapacity, requiredVolume));
        }

        if (latestDeadline != null && latestDeadline.isBefore(earliest)) {
            blockingReasons.add(String.format(
                    "The client deadline (%s) is before the earliest possible delivery date (%s). The client must update the order deadline to at least %s.",
                    latestDeadline, earliest, earliest));
        }

        if (latest.isBefore(earliest)) {
            blockingReasons.add(String.format(
                    "There is no valid scheduling range: earliest delivery is %s but the latest allowed date is %s.",
                    earliest, latest));
        }

        List<LocalDate> availableDates = new ArrayList<>();
        if (!latest.isBefore(earliest)) {
            for (LocalDate candidate = earliest; !candidate.isAfter(latest); candidate = candidate.plusDays(1)) {
                if (isWeekend(candidate)) continue;

                List<Truck> freeTrucks = getFreeTrucksOnDate(candidate, allTrucks);
                if (canCoverVolume(freeTrucks, requiredVolume)) {
                    availableDates.add(candidate);
                }
            }
        }

        if (availableDates.isEmpty() && blockingReasons.isEmpty()) {
            blockingReasons.add(String.format(
                    "No weekday between %s and %s has enough free truck capacity (%.2f m³ required). Trucks may be fully booked on all days in the window.",
                    earliest, latest.isBefore(earliest) ? earliest : latest, requiredVolume));
        }

        return new DeliverySchedulingInfoResponse(
                availableDates,
                requiredVolume,
                latestDeadline,
                earliest,
                latest.isBefore(earliest) ? earliest : latest,
                windowDays,
                fleetCapacity,
                allTrucks.size(),
                blockingReasons
        );
    }

    @Transactional(readOnly = true)
    public List<Truck> getAvailableTrucks(Long orderId, LocalDate date) {
        Order order = orderService.findEntityById(orderId);
        if (order.getStatus() != OrderStatus.APPROVED) {
            throw new InvalidOrderStateException("Delivery can only be scheduled for APPROVED orders");
        }
        assertValidDeliveryDate(order, date);

        BigDecimal requiredVolume = calculateOrderVolume(order);
        List<Truck> freeTrucks = getFreeTrucksOnDate(date, truckRepository.findAll());
        return freeTrucks.stream()
                .sorted(Comparator.comparing(Truck::getContainerVolume).reversed())
                .toList();
    }

    @Transactional
    public DeliveryResponse scheduleDelivery(Long orderId, LocalDate date, List<Long> truckIds) {
        Order order = orderService.findEntityById(orderId);

        if (order.getStatus() != OrderStatus.APPROVED) {
            throw new InvalidOrderStateException("Delivery can only be scheduled for APPROVED orders");
        }
        assertValidDeliveryDate(order, date);

        List<Long> uniqueTruckIds = truckIds.stream().distinct().toList();
        if (uniqueTruckIds.isEmpty()) {
            throw new IllegalArgumentException("At least one truck must be selected");
        }

        List<Truck> trucks = uniqueTruckIds.stream().map(id ->
                truckRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Truck not found: " + id))
        ).toList();

        BigDecimal requiredVolume = calculateOrderVolume(order);
        BigDecimal selectedVolume = trucks.stream()
                .map(Truck::getContainerVolume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (selectedVolume.compareTo(requiredVolume) < 0) {
            throw new IllegalArgumentException(
                    "Selected trucks do not have enough combined volume. Required: " + requiredVolume
                            + ", available: " + selectedVolume);
        }

        for (Truck truck : trucks) {
            boolean busy = !deliveryRepository.findByScheduledDateAndTrucksContaining(date, truck).isEmpty();
            if (busy) {
                throw new IllegalArgumentException(
                        "Truck " + truck.getLicensePlate() + " is already assigned to a delivery on " + date);
            }
        }

        Delivery delivery = Delivery.builder()
                .order(order)
                .scheduledDate(date)
                .trucks(new HashSet<>(trucks))
                .build();

        // Deduct item quantities from inventory now that delivery is committed
        for (OrderItem oi : order.getItems()) {
            InventoryItem item = oi.getItem();
            int remaining = item.getQuantity() - oi.getRequestedQuantity();
            if (remaining < 0) {
                throw new IllegalArgumentException(
                        "Not enough stock for item '" + item.getName() + "'. Available: " + item.getQuantity()
                                + ", requested: " + oi.getRequestedQuantity());
            }
            item.setQuantity(remaining);
            inventoryItemRepository.save(item);
        }

        order.setStatus(OrderStatus.UNDER_DELIVERY);
        order.setDelivery(delivery);

        Delivery saved = deliveryRepository.save(delivery);
        log.info("Delivery scheduled for order {} on {} using {} truck(s)",
                order.getOrderNumber(), date, trucks.size());
        return toResponse(saved);
    }

    private DeliveryResponse toResponse(Delivery delivery) {
        List<DeliveryResponse.TruckSummary> truckSummaries = delivery.getTrucks().stream()
                .map(t -> new DeliveryResponse.TruckSummary(t.getId(), t.getLicensePlate(), t.getChassisNumber()))
                .toList();
        return new DeliveryResponse(
                delivery.getId(),
                delivery.getOrder().getId(),
                delivery.getOrder().getOrderNumber(),
                delivery.getScheduledDate(),
                truckSummaries
        );
    }

    /**
     * Runs once a day and closes the deliveries whose date has already passed.
     * Delegates to {@link #fulfillDeliveriesScheduledBefore(LocalDate)} so the cutoff can be
     * fixed in tests without freezing the system clock.
     */
    @Scheduled(cron = "0 0 1 * * *") // every day at 01:00
    @Transactional
    public void fulfillDueDeliveries() {
        fulfillDeliveriesScheduledBefore(LocalDate.now());
    }

    /**
     * Moves every UNDER_DELIVERY order scheduled strictly before {@code cutoff} to FULFILLED.
     * Strictly before, not on: the job fires at 01:00, so a delivery scheduled for the cutoff
     * day has not happened yet and must wait for the next run.
     *
     * @return how many orders were fulfilled
     */
    @Transactional
    public int fulfillDeliveriesScheduledBefore(LocalDate cutoff) {
        List<Delivery> due = deliveryRepository.findByOrder_StatusAndScheduledDateLessThan(
                OrderStatus.UNDER_DELIVERY, cutoff);

        for (Delivery delivery : due) {
            Order order = delivery.getOrder();
            // Routed through the state machine like every other status change in the app,
            // so a future query change can never push an order into an illegal transition.
            OrderStateMachine.assertTransition(order.getStatus(), OrderStatus.FULFILLED);
            order.setStatus(OrderStatus.FULFILLED);
            log.info("Cron: order {} marked FULFILLED (scheduled date {})", order.getOrderNumber(),
                    delivery.getScheduledDate());
        }
        if (!due.isEmpty()) {
            log.info("Cron: fulfilled {} deliveries", due.size());
        }
        return due.size();
    }

    private BigDecimal calculateOrderVolume(Order order) {
        return order.getItems().stream()
                .map(oi -> oi.getItem().getPackageVolume().multiply(BigDecimal.valueOf(oi.getRequestedQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private LocalDate getLatestDeadline(Order order) {
        return order.getItems().stream()
                .map(OrderItem::getDeadlineDate)
                .filter(Objects::nonNull)
                .max(LocalDate::compareTo)
                .orElse(null);
    }

    private void assertValidDeliveryDate(Order order, LocalDate date) {
        if (isWeekend(date)) {
            throw new IllegalArgumentException("Cannot schedule delivery on a weekend: " + date);
        }
        if (date.isBefore(LocalDate.now().plusDays(1))) {
            throw new IllegalArgumentException("Delivery date must be in the future");
        }

        int windowDays = configService.getSchedulingWindowDays();
        if (date.isAfter(LocalDate.now().plusDays(windowDays))) {
            throw new IllegalArgumentException("Delivery date is outside the allowed scheduling window ("
                    + windowDays + " days)");
        }

        LocalDate latestDeadline = getLatestDeadline(order);
        if (latestDeadline != null && date.isAfter(latestDeadline)) {
            throw new IllegalArgumentException(
                    "Delivery date cannot be after the client's requested deadline (" + latestDeadline + ")");
        }
    }

    private List<Truck> getFreeTrucksOnDate(LocalDate date, List<Truck> allTrucks) {
        List<Delivery> deliveriesOnDate = deliveryRepository.findByScheduledDate(date);
        Set<Long> bookedTruckIds = new HashSet<>();
        for (Delivery d : deliveriesOnDate) {
            d.getTrucks().forEach(t -> bookedTruckIds.add(t.getId()));
        }
        return allTrucks.stream().filter(t -> !bookedTruckIds.contains(t.getId())).toList();
    }

    private boolean canCoverVolume(List<Truck> freeTrucks, BigDecimal requiredVolume) {
        BigDecimal total = freeTrucks.stream()
                .map(Truck::getContainerVolume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.compareTo(requiredVolume) >= 0;
    }
}
