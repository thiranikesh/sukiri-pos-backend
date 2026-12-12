package lk.acpt.pos.sukiri_pos.dto.item;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;

/** costPrice and marginPercent are left null (and omitted from JSON) for cashiers (spec ITM-07). */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ItemResponse {
    private Long id;
    private String code;
    private String name;
    private Long categoryId;
    private String categoryName;
    private BigDecimal sellingPrice;
    private BigDecimal costPrice;
    private BigDecimal marginPercent;
    private boolean available;
    private boolean active;
}
