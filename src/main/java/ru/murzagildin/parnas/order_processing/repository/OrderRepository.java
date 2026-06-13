package ru.murzagildin.parnas.order_processing.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.murzagildin.parnas.order_processing.entity.Order;
import ru.murzagildin.parnas.order_processing.entity.OrderStatus;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(UUID id);

    @Query("""
            SELECT o.customerName AS customerName, SUM(i.price * i.quantity) AS totalAmount
            FROM Order o JOIN o.items i
            GROUP BY o.customerName
            ORDER BY SUM(i.price * i.quantity) DESC
            """)
    List<CustomerTotalView> findCustomerTotals();
}
