package lk.acpt.pos.sukiri_pos.dto.category;

import lombok.Data;

@Data
public class CategoryResponse {
    private Long id;
    private String name;
    private int displayOrder;
    private boolean active;
}
