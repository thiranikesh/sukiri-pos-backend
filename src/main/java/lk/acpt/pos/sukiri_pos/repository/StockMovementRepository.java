package lk.acpt.pos.sukiri_pos.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import lk.acpt.pos.sukiri_pos.entity.StockMovement;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query(value = """
            select m from StockMovement m join fetch m.createdBy
            where m.ingredient.id = :ingredientId
              and (:from is null or m.createdAt >= :from)
              and (:to is null or m.createdAt < :to)
              and (:type is null or m.type = :type)
            order by m.createdAt desc, m.id desc
            """, countQuery = """
            select count(m) from StockMovement m
            where m.ingredient.id = :ingredientId
              and (:from is null or m.createdAt >= :from)
              and (:to is null or m.createdAt < :to)
              and (:type is null or m.type = :type)
            """)
    Page<StockMovement> search(@Param("ingredientId") Long ingredientId, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to, @Param("type") MovementType type, Pageable pageable);

    /** Latest PURCHASE time per ingredient: rows of [ingredientId, max(createdAt)]. */
    @Query("""
            select m.ingredient.id, max(m.createdAt) from StockMovement m
            where m.type = lk.acpt.pos.sukiri_pos.entity.enums.MovementType.PURCHASE
              and m.ingredient.id in :ids
            group by m.ingredient.id
            """)
    List<Object[]> findLastPurchaseTimes(@Param("ids") Collection<Long> ids);
}
