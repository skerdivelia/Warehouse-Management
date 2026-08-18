package com.warehouse.repository;

import com.warehouse.entity.InventoryItem;
import com.warehouse.entity.OrderItem;
import com.warehouse.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    boolean existsByItem(InventoryItem item);
    List<OrderItem> findByItem_IdAndOrder_StatusIn(Long itemId, List<OrderStatus> statuses);
}
