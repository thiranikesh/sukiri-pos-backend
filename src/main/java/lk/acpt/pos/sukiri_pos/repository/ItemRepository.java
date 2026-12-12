package lk.acpt.pos.sukiri_pos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import lk.acpt.pos.sukiri_pos.entity.Item;

public interface ItemRepository extends JpaRepository<Item, Long> {

    @Query("""
            select i from Item i join fetch i.category c
            where (:search is null or lower(i.name) like lower(concat('%', :search, '%'))
                                   or lower(i.code) like lower(concat('%', :search, '%')))
              and (:categoryId is null or c.id = :categoryId)
              and (:active is null or i.active = :active)
              and (:available is null or i.available = :available)
            order by c.displayOrder, c.name, i.name
            """)
    List<Item> search(@Param("search") String search, @Param("categoryId") Long categoryId,
            @Param("active") Boolean active, @Param("available") Boolean available);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
