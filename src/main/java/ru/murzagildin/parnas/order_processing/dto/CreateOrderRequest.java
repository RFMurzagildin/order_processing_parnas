package ru.murzagildin.parnas.order_processing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateOrderRequest(

        @NotBlank
        String customerName,

        @NotEmpty
        @Valid
        List<OrderItemRequest> items
) {
}
