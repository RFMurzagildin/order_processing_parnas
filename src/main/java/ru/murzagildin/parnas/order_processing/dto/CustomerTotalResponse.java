package ru.murzagildin.parnas.order_processing.dto;

import java.math.BigDecimal;

public record CustomerTotalResponse(
        String customerName,
        BigDecimal totalAmount
) {
}
