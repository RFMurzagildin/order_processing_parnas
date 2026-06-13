package ru.murzagildin.parnas.order_processing.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import ru.murzagildin.parnas.order_processing.config.RabbitConfig;
import ru.murzagildin.parnas.order_processing.service.OrderService;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCreatedListener {

    private final OrderService orderService;

    @RabbitListener(queues = RabbitConfig.ORDER_CREATED_QUEUE)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Received order.created event: orderId={}, customerName={}, totalAmount={}",
                event.orderId(), event.customerName(), event.totalAmount());
        orderService.markAsProcessing(event.orderId());
    }
}
