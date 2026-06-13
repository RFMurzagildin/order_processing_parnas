package ru.murzagildin.parnas.order_processing.web;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderForm {

    private String customerName;
    private List<OrderItemForm> items = new ArrayList<>();
}
