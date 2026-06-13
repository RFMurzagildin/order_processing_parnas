package ru.murzagildin.parnas.order_processing.dto;

import jakarta.validation.constraints.NotNull;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;

public record UpdateOrderStatusRequest(
        @NotNull
        OrderStatus status
) {
}
