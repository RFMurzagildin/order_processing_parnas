package ru.murzagildin.parnas.order_processing.controller;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.murzagildin.parnas.order_processing.dto.CreateOrderRequest;
import ru.murzagildin.parnas.order_processing.dto.OrderItemRequest;
import ru.murzagildin.parnas.order_processing.dto.OrderResponse;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;
import ru.murzagildin.parnas.order_processing.service.OrderService;
import ru.murzagildin.parnas.order_processing.web.OrderForm;
import ru.murzagildin.parnas.order_processing.web.OrderItemForm;

@Controller
@RequestMapping("/web/orders")
@RequiredArgsConstructor
public class OrderWebController {

    private final OrderService orderService;

    @GetMapping
    public String list(
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 10, sort = "orderDate") Pageable pageable,
            Model model) {
        model.addAttribute("orders", orderService.getOrders(status, pageable));
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("selectedStatus", status);
        return "orders/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        OrderForm orderForm = new OrderForm();
        for (int i = 0; i < 5; i++) {
            orderForm.getItems().add(new OrderItemForm());
        }
        model.addAttribute("orderForm", orderForm);
        return "orders/form";
    }

    @PostMapping
    public String create(@ModelAttribute OrderForm orderForm) {
        List<OrderItemRequest> items = orderForm.getItems().stream()
                .filter(item -> item.getProductName() != null && !item.getProductName().isBlank()
                        && item.getQuantity() != null && item.getPrice() != null)
                .map(item -> new OrderItemRequest(item.getProductName(), item.getQuantity(), item.getPrice()))
                .toList();
        OrderResponse response = orderService.createOrder(
                new CreateOrderRequest(orderForm.getCustomerName(), items));
        return "redirect:/web/orders/" + response.id();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Model model) {
        model.addAttribute("order", orderService.getOrder(id));
        model.addAttribute("statuses", OrderStatus.values());
        return "orders/detail";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable UUID id, @RequestParam OrderStatus status) {
        orderService.updateStatus(id, status);
        return "redirect:/web/orders/" + id;
    }
}
