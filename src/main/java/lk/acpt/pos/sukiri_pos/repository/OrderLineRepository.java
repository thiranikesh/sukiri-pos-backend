package lk.acpt.pos.sukiri_pos.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import lk.acpt.pos.sukiri_pos.entity.OrderLine;

public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {
}
