package lk.acpt.pos.sukiri_pos.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.entity.BillSequence;
import lk.acpt.pos.sukiri_pos.repository.BillSequenceRepository;
import lombok.RequiredArgsConstructor;

/** Bill numbers SK-YYYYMMDD-NNNN; NNNN restarts at 0001 each day (spec ORD-09). */
@Component
@RequiredArgsConstructor
public class BillNumberGenerator {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private final BillSequenceRepository repository;

    /** Must run inside the order-creation transaction: the row lock is held until it commits. */
    @Transactional(propagation = Propagation.MANDATORY)
    public String next() {
        LocalDate today = LocalDate.now();
        repository.insertIfMissing(today);
        BillSequence seq = repository.findForUpdate(today)
                .orElseThrow(() -> new IllegalStateException("Bill sequence row missing for " + today));
        seq.setLastNo(seq.getLastNo() + 1);
        return String.format("SK-%s-%04d", today.format(DAY), seq.getLastNo());
    }
}
