package ru.murzagildin.parnas.order_processing.mapper;

import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.murzagildin.parnas.order_processing.dto.CustomerTotalResponse;
import ru.murzagildin.parnas.order_processing.dto.OrderItemResponse;
import ru.murzagildin.parnas.order_processing.dto.OrderResponse;
import ru.murzagildin.parnas.order_processing.entity.Order;
import ru.murzagildin.parnas.order_processing.entity.OrderItem;
import ru.murzagildin.parnas.order_processing.repository.CustomerTotalView;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "totalAmount", expression = "java(calculateTotal(order))")
    OrderResponse toResponse(Order order);

    OrderItemResponse toItemResponse(OrderItem item);

    CustomerTotalResponse toCustomerTotalResponse(CustomerTotalView view);

    default BigDecimal calculateTotal(Order order) {
        return order.getItems().stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
