package com.warehouse.dto;
import com.warehouse.enums.OrderStatus;
import lombok.AllArgsConstructor; import lombok.Data;
import java.time.LocalDateTime;

@Data @AllArgsConstructor
public class OrderSummaryResponse {
    private Long id;
    private String orderNumber;
    private OrderStatus status;
    private java.time.LocalDateTime createdDate;
    private java.time.LocalDateTime submittedDate;
    private String clientUsername;
    private int itemCount;
}
