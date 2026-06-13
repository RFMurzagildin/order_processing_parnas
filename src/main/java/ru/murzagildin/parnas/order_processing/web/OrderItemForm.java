package ru.murzagildin.parnas.order_processing.web;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderItemForm {

    private String productName;
    private Integer quantity;
    private BigDecimal price;
}
