package lk.acpt.pos.sukiri_pos.dto.customer;

import java.math.BigDecimal;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** Customer plus order summary (spec CUS-05). Only PAID orders count toward totals. */
@Data
@EqualsAndHashCode(callSuper = true)
public class CustomerDetailResponse extends CustomerResponse {
    private long orderCount;
    private BigDecimal totalSpent;
}
