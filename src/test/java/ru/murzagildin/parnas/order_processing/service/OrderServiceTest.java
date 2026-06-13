package ru.murzagildin.parnas.order_processing.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mapstruct.factory.Mappers;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import ru.murzagildin.parnas.order_processing.dto.CreateOrderRequest;
import ru.murzagildin.parnas.order_processing.dto.OrderItemRequest;
import ru.murzagildin.parnas.order_processing.dto.OrderResponse;
import ru.murzagildin.parnas.order_processing.entity.Order;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;
import ru.murzagildin.parnas.order_processing.exception.OrderNotFoundException;
import ru.murzagildin.parnas.order_processing.mapper.OrderMapper;
import ru.murzagildin.parnas.order_processing.messaging.OrderCreatedEvent;
import ru.murzagildin.parnas.order_processing.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Spy
    private OrderMapper orderMapper = Mappers.getMapper(OrderMapper.class);

    @Spy
    private MeterRegistry meterRegistry = new SimpleMeterRegistry();

    @InjectMocks
    private OrderService orderService;

    @Test
    void createOrderSavesAndPublishesEvent() {
        CreateOrderRequest request = new CreateOrderRequest("Ivan", List.of(
                new OrderItemRequest("Book", 2, new BigDecimal("15.50")),
                new OrderItemRequest("Pen", 3, new BigDecimal("2.00"))
        ));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.createOrder(request);

        assertThat(response.customerName()).isEqualTo("Ivan");
        assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
        assertThat(response.totalAmount()).isEqualByComparingTo("37.00");
        assertThat(response.items()).hasSize(2);

        verify(orderRepository).save(any(Order.class));

        ArgumentCaptor<OrderCreatedEvent> captor = ArgumentCaptor.forClass(OrderCreatedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        OrderCreatedEvent event = captor.getValue();
        assertThat(event.customerName()).isEqualTo("Ivan");
        assertThat(event.totalAmount()).isEqualByComparingTo("37.00");
        assertThat(event.orderId()).isEqualTo(response.id());

        assertThat(meterRegistry.counter("orders.created").count()).isEqualTo(1.0);
    }

    @Test
    void getOrderThrowsWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(orderRepository.findWithItemsById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder(id))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void markAsProcessingChangesStatus() {
        UUID id = UUID.randomUUID();
        Order order = Order.builder()
                .id(id)
                .customerName("Ivan")
                .orderDate(LocalDateTime.now())
                .status(OrderStatus.CREATED)
                .build();
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));

        orderService.markAsProcessing(id);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PROCESSING);
    }
}
