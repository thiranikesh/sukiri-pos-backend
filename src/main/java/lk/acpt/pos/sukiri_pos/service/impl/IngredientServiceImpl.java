package lk.acpt.pos.sukiri_pos.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.ingredient.IngredientRequest;
import lk.acpt.pos.sukiri_pos.dto.ingredient.IngredientResponse;
import lk.acpt.pos.sukiri_pos.dto.ingredient.StockMovementRequest;
import lk.acpt.pos.sukiri_pos.dto.ingredient.StockMovementResponse;
import lk.acpt.pos.sukiri_pos.entity.Ingredient;
import lk.acpt.pos.sukiri_pos.entity.StockMovement;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.exception.BusinessRuleException;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.IngredientRepository;
import lk.acpt.pos.sukiri_pos.repository.StockMovementRepository;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lk.acpt.pos.sukiri_pos.service.IngredientService;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lk.acpt.pos.sukiri_pos.util.TextUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class IngredientServiceImpl implements IngredientService {

    static final int QTY_SCALE = 3;

    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository movementRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public List<IngredientResponse> list(String search, Boolean active, boolean lowStockOnly, boolean includeCost) {
        return ingredientRepository.search(TextUtil.clean(search), active, lowStockOnly).stream()
                .map(i -> toResponse(i, includeCost)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public IngredientResponse get(Long id) {
        return toResponse(find(id), true);
    }

    @Override
    @Transactional
    public IngredientResponse create(IngredientRequest request, Long userId) {
        String name = request.getName().trim();
        if (ingredientRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("An ingredient named '" + name + "' already exists");
        }
        Ingredient ingredient = new Ingredient();
        apply(ingredient, request);
        ingredientRepository.save(ingredient);

        BigDecimal opening = request.getOpeningQuantity();
        if (opening != null && opening.signum() > 0) {
            StockMovementRequest movement = new StockMovementRequest();
            movement.setType(MovementType.ADJUSTMENT);
            movement.setQuantity(opening);
            movement.setNote("Opening stock");
            apply(ingredient, movement, user(userId));
        }
        return toResponse(ingredient, true);
    }

    @Override
    @Transactional
    public IngredientResponse update(Long id, IngredientRequest request) {
        Ingredient ingredient = find(id);
        String name = request.getName().trim();
        if (ingredientRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("An ingredient named '" + name + "' already exists");
        }
        apply(ingredient, request);
        return toResponse(ingredient, true);
    }

    @Override
    @Transactional
    public StockMovementResponse recordMovement(Long id, StockMovementRequest request, Long userId) {
        Ingredient ingredient = ingredientRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ingredient not found"));
        if (!ingredient.isActive()) {
            throw new BusinessRuleException("Stock cannot be recorded for an inactive ingredient");
        }
        StockMovement movement = apply(ingredient, request, user(userId));
        StockMovementResponse res = toResponse(movement);
        res.setIngredient(toResponse(ingredient, true));
        return res;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> movements(Long id, LocalDate from, LocalDate to, MovementType type,
            int page, int size) {
        find(id);
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("'From' date must not be after 'to' date");
        }
        LocalDateTime start = from == null ? null : from.atStartOfDay();
        LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay();
        return PageResponse.of(movementRepository.search(id, start, end, type, PageRequest.of(page, size)),
                this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long countLowStock() {
        return ingredientRepository.countLowStock();
    }

    // ------------------------------------------------------------------ helpers

    /** Applies a movement to the ingredient and saves it (spec STK-03..05). */
    private StockMovement apply(Ingredient ingredient, StockMovementRequest request, User user) {
        BigDecimal qty = qty(request.getQuantity());
        BigDecimal current = qty(ingredient.getCurrentQuantity());
        MovementType type = request.getType();

        if (type != MovementType.ADJUSTMENT && qty.signum() == 0) {
            throw new BadRequestException("Quantity must be greater than 0");
        }

        BigDecimal change = switch (type) {
            case PURCHASE -> qty;
            case USAGE, WASTAGE -> qty.negate();
            case ADJUSTMENT -> qty.subtract(current);
        };
        BigDecimal after = current.add(change);
        if (after.signum() < 0) {
            throw new BusinessRuleException("Only " + current.stripTrailingZeros().toPlainString() + " "
                    + ingredient.getUnit() + " of " + ingredient.getName() + " in stock; cannot record "
                    + qty.stripTrailingZeros().toPlainString());
        }
        if (type == MovementType.ADJUSTMENT && change.signum() == 0) {
            throw new BusinessRuleException("The counted quantity equals the current quantity; nothing to adjust");
        }

        StockMovement movement = new StockMovement();
        movement.setIngredient(ingredient);
        movement.setType(type);
        movement.setQuantityChange(change);
        movement.setQuantityAfter(after);
        movement.setNote(TextUtil.clean(request.getNote()));
        movement.setCreatedBy(user);
        if (type == MovementType.PURCHASE) {
            if (request.getUnitCost() == null) {
                throw new BadRequestException("Unit cost is required for a purchase");
            }
            BigDecimal unitCost = MoneyUtil.scale(request.getUnitCost());
            movement.setUnitCost(unitCost);
            ingredient.setUnitCost(unitCost);
        }
        ingredient.setCurrentQuantity(after);
        return movementRepository.save(movement);
    }

    private void apply(Ingredient ingredient, IngredientRequest request) {
        ingredient.setName(request.getName().trim());
        ingredient.setUnit(request.getUnit());
        ingredient.setReorderLevel(qty(request.getReorderLevel()));
        ingredient.setUnitCost(MoneyUtil.scale(request.getUnitCost()));
        ingredient.setSupplier(TextUtil.clean(request.getSupplier()));
        ingredient.setActive(request.getActive() == null || request.getActive());
    }

    private Ingredient find(Long id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ingredient not found"));
    }

    private User user(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    static BigDecimal qty(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(QTY_SCALE, RoundingMode.HALF_UP);
    }

    static String stockStatus(Ingredient i) {
        return i.isOutOfStock() ? "OUT" : i.isLowStock() ? "LOW" : "OK";
    }

    private IngredientResponse toResponse(Ingredient ingredient, boolean includeCost) {
        IngredientResponse res = modelMapper.map(ingredient, IngredientResponse.class);
        res.setStockStatus(stockStatus(ingredient));
        if (includeCost) {
            res.setStockValue(MoneyUtil.scale(ingredient.getCurrentQuantity().multiply(ingredient.getUnitCost())));
        } else {
            res.setUnitCost(null);
            res.setStockValue(null);
        }
        return res;
    }

    private StockMovementResponse toResponse(StockMovement m) {
        StockMovementResponse res = new StockMovementResponse();
        res.setId(m.getId());
        res.setIngredientId(m.getIngredient().getId());
        res.setType(m.getType());
        res.setQuantityChange(m.getQuantityChange());
        res.setQuantityAfter(m.getQuantityAfter());
        res.setUnitCost(m.getUnitCost());
        res.setNote(m.getNote());
        res.setCreatedByName(m.getCreatedBy().getFullName());
        res.setCreatedAt(m.getCreatedAt());
        return res;
    }
}
