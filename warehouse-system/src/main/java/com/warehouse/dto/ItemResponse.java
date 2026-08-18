package com.warehouse.dto;
import lombok.AllArgsConstructor; import lombok.Data;
import java.math.BigDecimal;
@Data @AllArgsConstructor
public class ItemResponse {
    private Long id; private String name; private Integer quantity; private Integer availableQuantity;
    private BigDecimal unitPrice; private BigDecimal length; private BigDecimal width;
    private BigDecimal height; private BigDecimal packageVolume;
}