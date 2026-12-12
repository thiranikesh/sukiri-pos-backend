package lk.acpt.pos.sukiri_pos.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import lk.acpt.pos.sukiri_pos.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("""
            select c from Customer c
            where :q is null or lower(c.name) like lower(concat('%', :q, '%')) or c.phone like concat('%', :q, '%')
            """)
    Page<Customer> search(@Param("q") String q, Pageable pageable);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);
}
