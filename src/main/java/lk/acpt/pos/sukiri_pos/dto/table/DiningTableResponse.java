package lk.acpt.pos.sukiri_pos.dto.table;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class DiningTableResponse {
    private Long id;
    private String name;
    private boolean active;
    /** True when the table has an OPEN order (spec TBL-03). */
    private boolean occupied;
    private Long openOrderId;
    private String openOrderBillNo;
    private BigDecimal openOrderTotal;
}
