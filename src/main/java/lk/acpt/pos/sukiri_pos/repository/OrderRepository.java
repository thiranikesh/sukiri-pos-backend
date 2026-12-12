package lk.acpt.pos.sukiri_pos.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
            select o from CustomerOrder o
            left join fetch o.table left join fetch o.customer left join fetch o.createdBy
            where o.id = :id
            """)
    Optional<Order> findDetailedById(@Param("id") Long id);

    @Query(value = """
            select o from CustomerOrder o
            left join o.customer c left join o.table t
            where (:from is null or o.createdAt >= :from)
              and (:to is null or o.createdAt < :to)
              and (:status is null or o.status = :status)
              and (:type is null or o.orderType = :type)
              and (:userId is null or o.createdBy.id = :userId)
              and (:customerId is null or c.id = :customerId)
              and (:q is null or lower(o.billNo) like lower(concat('%', :q, '%')) or c.phone like concat('%', :q, '%'))
            """, countQuery = """
            select count(o) from CustomerOrder o
            left join o.customer c
            where (:from is null or o.createdAt >= :from)
              and (:to is null or o.createdAt < :to)
              and (:status is null or o.status = :status)
              and (:type is null or o.orderType = :type)
              and (:userId is null or o.createdBy.id = :userId)
              and (:customerId is null or c.id = :customerId)
              and (:q is null or lower(o.billNo) like lower(concat('%', :q, '%')) or c.phone like concat('%', :q, '%'))
            """)
    Page<Order> search(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
            @Param("status") OrderStatus status, @Param("type") OrderType type, @Param("userId") Long userId,
            @Param("customerId") Long customerId, @Param("q") String q, Pageable pageable);

    /** Open dine-in orders, used to show which tables are occupied. */
    @Query("select o from CustomerOrder o join fetch o.table where o.status = :status")
    List<Order> findWithTableByStatus(@Param("status") OrderStatus status);

    boolean existsByTableIdAndStatus(Long tableId, OrderStatus status);

    boolean existsByCustomerId(Long customerId);

    long countByCustomerIdAndStatus(Long customerId, OrderStatus status);

    @Query("select coalesce(sum(o.grandTotal), 0) from CustomerOrder o where o.customer.id = :customerId and o.status = :status")
    BigDecimal sumGrandTotalByCustomerAndStatus(@Param("customerId") Long customerId,
            @Param("status") OrderStatus status);

    long countByStatus(OrderStatus status);
}
