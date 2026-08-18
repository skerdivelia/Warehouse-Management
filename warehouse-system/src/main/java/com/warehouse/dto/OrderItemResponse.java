package com.warehouse.dto;
import lombok.AllArgsConstructor; import lombok.Data;
import java.time.LocalDate;

@Data @AllArgsConstructor
public class OrderItemResponse {
    private Long id;
    private Long itemId;
    private String itemName;
    private Integer requestedQuantity;
    private LocalDate deadlineDate;
    private java.math.BigDecimal packageVolume;
}
