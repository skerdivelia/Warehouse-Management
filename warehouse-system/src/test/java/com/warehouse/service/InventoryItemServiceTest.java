package com.warehouse.service;

import com.warehouse.dto.ItemRequest;
import com.warehouse.dto.ItemResponse;
import com.warehouse.entity.InventoryItem;
import com.warehouse.repository.InventoryItemRepository;
import com.warehouse.repository.OrderItemRepository;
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
class InventoryItemServiceTest {

    @Mock
    private InventoryItemRepository itemRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private InventoryItemService inventoryItemService;

    @Test
    void createCalculatesCuboidVolumeInResponse() {
        ItemRequest request = new ItemRequest();
        request.setName("Steel Box");
        request.setQuantity(10);
        request.setUnitPrice(BigDecimal.valueOf(5));
        request.setLength(BigDecimal.valueOf(2));
        request.setWidth(BigDecimal.valueOf(3));
        request.setHeight(BigDecimal.valueOf(4));

        when(itemRepository.save(any(InventoryItem.class))).thenAnswer(inv -> {
            InventoryItem item = inv.getArgument(0);
            item.setId(1L);
            return item;
        });

        ItemResponse response = inventoryItemService.create(request);

        assertThat(response.getPackageVolume())
                .isEqualByComparingTo(BigDecimal.valueOf(24));
    }

    @Test
    void deleteBlockedWhenReferencedByOrders() {
        InventoryItem item = InventoryItem.builder()
                .id(1L)
                .name("Widget")
                .build();

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(orderItemRepository.existsByItem(item))
                .thenReturn(true);

        assertThatThrownBy(() -> inventoryItemService.delete(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("referenced by one or more orders");

        verify(itemRepository, never()).delete(any());
    }

    @Test
    void deleteSucceedsWhenNotReferenced() {
        InventoryItem item = InventoryItem.builder()
                .id(1L)
                .name("Widget")
                .build();

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(orderItemRepository.existsByItem(item))
                .thenReturn(false);

        inventoryItemService.delete(1L);

        verify(itemRepository).delete(item);
    }
}