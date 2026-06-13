package ru.murzagildin.parnas.order_processing.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import ru.murzagildin.parnas.order_processing.AbstractIntegrationTest;
import ru.murzagildin.parnas.order_processing.dto.CreateOrderRequest;
import ru.murzagildin.parnas.order_processing.dto.OrderItemRequest;
import ru.murzagildin.parnas.order_processing.dto.UpdateOrderStatusRequest;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;

@AutoConfigureMockMvc
class OrderControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createOrderReturns201AndPersists() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest("Ivan", List.of(
                new OrderItemRequest("Book", 2, new BigDecimal("15.50")),
                new OrderItemRequest("Pen", 3, new BigDecimal("2.00"))
        ));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.customerName").value("Ivan"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalAmount").value(37.00))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void createOrderWithInvalidBodyReturns400() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest("", List.of());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getOrdersFiltersByStatusAndPaginates() throws Exception {
        createOrder("Maria");

        mockMvc.perform(get("/api/orders")
                        .param("status", "CREATED")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.content[0].status").value("CREATED"));
    }

    @Test
    void getOrderByIdReturnsOrder() throws Exception {
        UUID id = createOrder("Petr");

        mockMvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.customerName").value("Petr"));
    }

    @Test
    void getOrderByMissingIdReturns404() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStatusChangesStatus() throws Exception {
        UUID id = createOrder("Anna");

        mockMvc.perform(put("/api/orders/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.COMPLETED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    private UUID createOrder(String customerName) throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(customerName, List.of(
                new OrderItemRequest("Book", 1, new BigDecimal("10.00"))
        ));
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
        return UUID.fromString(id);
    }
}
