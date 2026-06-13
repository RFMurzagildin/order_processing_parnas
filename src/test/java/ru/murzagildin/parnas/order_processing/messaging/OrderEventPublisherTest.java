package ru.murzagildin.parnas.order_processing.messaging;

import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import ru.murzagildin.parnas.order_processing.config.RabbitConfig;

@ExtendWith(MockitoExtension.class)
class OrderEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private OrderEventPublisher orderEventPublisher;

    @Test
    void publishOrderCreatedSendsToExchange() {
        OrderCreatedEvent event = new OrderCreatedEvent(
                UUID.randomUUID(),
                "Ivan",
                new BigDecimal("37.00")
        );

        orderEventPublisher.publishOrderCreated(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitConfig.ORDER_EXCHANGE,
                RabbitConfig.ORDER_CREATED_ROUTING_KEY,
                event
        );
    }
}
