package lk.acpt.pos.sukiri_pos.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import lk.acpt.pos.sukiri_pos.entity.BillSequence;

public interface BillSequenceRepository extends JpaRepository<BillSequence, LocalDate> {

    /** Creates the day's row if missing; INSERT IGNORE avoids a duplicate-key error when two cashiers race. */
    @Modifying
    @Query(value = "insert ignore into bill_sequence (seq_date, last_no) values (:date, 0)", nativeQuery = true)
    void insertIfMissing(@Param("date") LocalDate date);

    /** Locks the day's row until the transaction ends, so bill numbers are never duplicated. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BillSequence b where b.seqDate = :date")
    Optional<BillSequence> findForUpdate(@Param("date") LocalDate date);
}
