package ru.murzagildin.parnas.order_processing.service;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.murzagildin.parnas.order_processing.dto.CreateOrderRequest;
import ru.murzagildin.parnas.order_processing.dto.CustomerTotalResponse;
import ru.murzagildin.parnas.order_processing.dto.OrderResponse;
import ru.murzagildin.parnas.order_processing.entity.Order;
import ru.murzagildin.parnas.order_processing.entity.OrderItem;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;
import ru.murzagildin.parnas.order_processing.exception.OrderNotFoundException;
import ru.murzagildin.parnas.order_processing.mapper.OrderMapper;
import ru.murzagildin.parnas.order_processing.messaging.OrderCreatedEvent;
import ru.murzagildin.parnas.order_processing.repository.OrderRepository;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final MeterRegistry meterRegistry;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = Order.builder()
                .id(UUID.randomUUID())
                .customerName(request.customerName())
                .orderDate(LocalDateTime.now())
                .status(OrderStatus.CREATED)
                .build();

        request.items().forEach(item -> order.addItem(OrderItem.builder()
                .productName(item.productName())
                .quantity(item.quantity())
                .price(item.price())
                .build()));

        OrderResponse response = orderMapper.toResponse(orderRepository.save(order));

        eventPublisher.publishEvent(new OrderCreatedEvent(
                response.id(),
                response.customerName(),
                response.totalAmount()
        ));
        meterRegistry.counter("orders.created").increment();
        return response;
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrders(OrderStatus status, Pageable pageable) {
        Page<Order> orders = status == null
                ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);
        return orders.map(orderMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID id) {
        return orderRepository.findWithItemsById(id)
                .map(orderMapper::toResponse)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional
    public OrderResponse updateStatus(UUID id, OrderStatus status) {
        Order order = orderRepository.findWithItemsById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        order.setStatus(status);
        meterRegistry.counter("orders.status.changed", "status", status.name()).increment();
        return orderMapper.toResponse(order);
    }

    @Transactional
    public void markAsProcessing(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        order.setStatus(OrderStatus.PROCESSING);
    }

    @Transactional(readOnly = true)
    public List<CustomerTotalResponse> getCustomerTotals() {
        return orderRepository.findCustomerTotals().stream()
                .map(orderMapper::toCustomerTotalResponse)
                .toList();
    }
}
