package lk.acpt.pos.sukiri_pos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import lk.acpt.pos.sukiri_pos.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByDisplayOrderAscNameAsc();

    List<Category> findByActiveTrueOrderByDisplayOrderAscNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
