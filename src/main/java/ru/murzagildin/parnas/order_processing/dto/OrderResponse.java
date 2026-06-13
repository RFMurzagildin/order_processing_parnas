package ru.murzagildin.parnas.order_processing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;

public record OrderResponse(
        UUID id,
        String customerName,
        LocalDateTime orderDate,
        OrderStatus status,
        BigDecimal totalAmount,
        List<OrderItemResponse> items
) {
}
