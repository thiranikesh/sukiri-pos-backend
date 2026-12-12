package lk.acpt.pos.sukiri_pos.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.ingredient.IngredientRequest;
import lk.acpt.pos.sukiri_pos.dto.ingredient.IngredientResponse;
import lk.acpt.pos.sukiri_pos.dto.ingredient.StockMovementRequest;
import lk.acpt.pos.sukiri_pos.dto.ingredient.StockMovementResponse;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;
import lk.acpt.pos.sukiri_pos.security.UserPrincipal;
import lk.acpt.pos.sukiri_pos.service.IngredientService;
import lombok.RequiredArgsConstructor;

/** GET /api/ingredients is open to cashiers (read only, no costs); everything else is ADMIN (SecurityConfig). */
@RestController
@RequestMapping("/api/ingredients")
@RequiredArgsConstructor
public class IngredientController {

    private final IngredientService ingredientService;

    @GetMapping
    public List<IngredientResponse> list(@RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "false") boolean lowStock,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean admin = principal.isAdmin();
        return ingredientService.list(search, admin ? active : Boolean.TRUE, lowStock, admin);
    }

    /** Count for the admin top-bar badge (spec STK-08). */
    @GetMapping("/low-stock-count")
    public Map<String, Long> lowStockCount() {
        return Map.of("count", ingredientService.countLowStock());
    }

    @GetMapping("/{id}")
    public IngredientResponse get(@PathVariable Long id) {
        return ingredientService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IngredientResponse create(@Valid @RequestBody IngredientRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ingredientService.create(request, principal.getId());
    }

    @PutMapping("/{id}")
    public IngredientResponse update(@PathVariable Long id, @Valid @RequestBody IngredientRequest request) {
        return ingredientService.update(id, request);
    }

    @PostMapping("/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse recordMovement(@PathVariable Long id,
            @Valid @RequestBody StockMovementRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        return ingredientService.recordMovement(id, request, principal.getId());
    }

    @GetMapping("/{id}/movements")
    public PageResponse<StockMovementResponse> movements(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) MovementType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ingredientService.movements(id, from, to, type, page, size);
    }
}
