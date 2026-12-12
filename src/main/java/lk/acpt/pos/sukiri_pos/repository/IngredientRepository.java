package lk.acpt.pos.sukiri_pos.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import lk.acpt.pos.sukiri_pos.entity.Ingredient;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    @Query("""
            select i from Ingredient i
            where (:search is null or lower(i.name) like lower(concat('%', :search, '%'))
                                   or lower(i.supplier) like lower(concat('%', :search, '%')))
              and (:active is null or i.active = :active)
              and (:lowStockOnly = false or i.currentQuantity <= i.reorderLevel)
            order by i.name
            """)
    List<Ingredient> search(@Param("search") String search, @Param("active") Boolean active,
            @Param("lowStockOnly") boolean lowStockOnly);

    /** Serializes concurrent movements on the same ingredient. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Ingredient i where i.id = :id")
    Optional<Ingredient> findByIdForUpdate(@Param("id") Long id);

    @Query("select count(i) from Ingredient i where i.active = true and i.currentQuantity <= i.reorderLevel")
    long countLowStock();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
