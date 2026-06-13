package ru.murzagildin.parnas.order_processing.repository;

import java.math.BigDecimal;

public interface CustomerTotalView {

    String getCustomerName();

    BigDecimal getTotalAmount();
}
