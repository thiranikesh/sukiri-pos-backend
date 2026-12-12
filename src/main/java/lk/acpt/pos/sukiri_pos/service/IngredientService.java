package lk.acpt.pos.sukiri_pos.service;

import java.time.LocalDate;
import java.util.List;

import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.ingredient.IngredientRequest;
import lk.acpt.pos.sukiri_pos.dto.ingredient.IngredientResponse;
import lk.acpt.pos.sukiri_pos.dto.ingredient.StockMovementRequest;
import lk.acpt.pos.sukiri_pos.dto.ingredient.StockMovementResponse;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;

public interface IngredientService {

    List<IngredientResponse> list(String search, Boolean active, boolean lowStockOnly, boolean includeCost);

    IngredientResponse get(Long id);

    IngredientResponse create(IngredientRequest request, Long userId);

    IngredientResponse update(Long id, IngredientRequest request);

    StockMovementResponse recordMovement(Long id, StockMovementRequest request, Long userId);

    PageResponse<StockMovementResponse> movements(Long id, LocalDate from, LocalDate to, MovementType type,
            int page, int size);

    long countLowStock();
}
