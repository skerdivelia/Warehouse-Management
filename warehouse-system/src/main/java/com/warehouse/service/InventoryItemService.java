package com.warehouse.service;

import com.warehouse.dto.ItemRequest;
import com.warehouse.dto.ItemResponse;
import com.warehouse.entity.InventoryItem;
import com.warehouse.entity.OrderItem;
import com.warehouse.enums.OrderStatuses;
import com.warehouse.exception.ResourceNotFoundException;
import com.warehouse.repository.InventoryItemRepository;
import com.warehouse.repository.OrderItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryItemService {

    private final InventoryItemRepository itemRepository;
    private final OrderItemRepository orderItemRepository;

    public List<ItemResponse> findAll() {
        return itemRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public InventoryItem findById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + id));
    }

    public ItemResponse getResponse(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public ItemResponse create(ItemRequest request) {
        InventoryItem item = InventoryItem.builder()
                .name(request.getName())
                .quantity(request.getQuantity())
                .unitPrice(request.getUnitPrice())
                .length(request.getLength())
                .width(request.getWidth())
                .height(request.getHeight())
                .build();
        InventoryItem saved = itemRepository.save(item);
        log.info("Created inventory item '{}'", saved.getName());
        return toResponse(saved);
    }

    @Transactional
    public ItemResponse update(Long id, ItemRequest request) {
        InventoryItem item = findById(id);
        item.setName(request.getName());
        item.setQuantity(request.getQuantity());
        item.setUnitPrice(request.getUnitPrice());
        item.setLength(request.getLength());
        item.setWidth(request.getWidth());
        item.setHeight(request.getHeight());
        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public void delete(Long id) {
        InventoryItem item = findById(id);
        // Checked up front: letting the delete hit the FK constraint surfaces as a generic
        // "duplicate unique field" conflict, which tells the manager nothing useful.
        if (orderItemRepository.existsByItem(item)) {
            throw new IllegalArgumentException(
                    "Item '" + item.getName() + "' is referenced by one or more orders and cannot be deleted");
        }
        itemRepository.delete(item);
        log.info("Deleted inventory item '{}'", item.getName());
    }
    private ItemResponse toResponse(InventoryItem item) {
        int reserved = orderItemRepository.findByItem_IdAndOrder_StatusIn(item.getId(), OrderStatuses.RESERVING)
                .stream()
                .mapToInt(OrderItem::getRequestedQuantity)
                .sum();

        int available = Math.max(item.getQuantity() - reserved, 0);

        return new ItemResponse(item.getId(), item.getName(), item.getQuantity(), available,
                item.getUnitPrice(), item.getLength(), item.getWidth(), item.getHeight(),
                item.getPackageVolume());
    }
//    private ItemResponse toResponse(InventoryItem item) {
//        return new ItemResponse(item.getId(), item.getName(), item.getQuantity(),
//                item.getUnitPrice(), item.getLength(), item.getWidth(), item.getHeight(),
//                item.getPackageVolume());
//    }
}
