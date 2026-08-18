package com.warehouse.dto;
import com.warehouse.enums.OrderStatus;
import lombok.AllArgsConstructor; import lombok.Data;
import java.time.LocalDateTime; import java.util.List;

@Data @AllArgsConstructor
public class OrderResponse {
    private Long id;
    private String orderNumber;
    private OrderStatus status;
    private LocalDateTime createdDate;
    private LocalDateTime submittedDate;
    private String declineReason;
    private String clientUsername;
    private List<OrderItemResponse> items; // null for summary/list view
}
