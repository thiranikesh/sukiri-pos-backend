package lk.acpt.pos.sukiri_pos.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import lk.acpt.pos.sukiri_pos.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
