package lk.acpt.pos.sukiri_pos.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.item.ItemRequest;
import lk.acpt.pos.sukiri_pos.dto.item.ItemResponse;
import lk.acpt.pos.sukiri_pos.entity.Category;
import lk.acpt.pos.sukiri_pos.entity.Item;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.CategoryRepository;
import lk.acpt.pos.sukiri_pos.repository.ItemRepository;
import lk.acpt.pos.sukiri_pos.service.ItemService;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lk.acpt.pos.sukiri_pos.util.TextUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> list(String search, Long categoryId, Boolean active, Boolean available,
            boolean includeCost) {
        return itemRepository.search(TextUtil.clean(search), categoryId, active, available).stream()
                .map(i -> toResponse(i, includeCost)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse get(Long id, boolean includeCost) {
        return toResponse(find(id), includeCost);
    }

    @Override
    @Transactional
    public ItemResponse create(ItemRequest request) {
        checkUnique(request, null);
        Item item = new Item();
        apply(item, request);
        return toResponse(itemRepository.save(item), true);
    }

    @Override
    @Transactional
    public ItemResponse update(Long id, ItemRequest request) {
        Item item = find(id);
        checkUnique(request, id);
        apply(item, request);
        return toResponse(item, true);
    }

    @Override
    @Transactional
    public ItemResponse setAvailability(Long id, boolean available) {
        Item item = find(id);
        item.setAvailable(available);
        return toResponse(item, true);
    }

    private Item find(Long id) {
        return itemRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Item not found"));
    }

    private void checkUnique(ItemRequest request, Long id) {
        String code = request.getCode().trim();
        String name = request.getName().trim();
        boolean codeTaken = id == null ? itemRepository.existsByCodeIgnoreCase(code)
                : itemRepository.existsByCodeIgnoreCaseAndIdNot(code, id);
        if (codeTaken) {
            throw new ConflictException("Item code '" + code + "' is already used");
        }
        boolean nameTaken = id == null ? itemRepository.existsByNameIgnoreCase(name)
                : itemRepository.existsByNameIgnoreCaseAndIdNot(name, id);
        if (nameTaken) {
            throw new ConflictException("An item named '" + name + "' already exists");
        }
    }

    private void apply(Item item, ItemRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new BadRequestException("Category not found"));
        item.setCode(request.getCode().trim().toUpperCase());
        item.setName(request.getName().trim());
        item.setCategory(category);
        item.setSellingPrice(MoneyUtil.scale(request.getSellingPrice()));
        item.setCostPrice(MoneyUtil.scale(request.getCostPrice()));
        item.setAvailable(request.getAvailable() == null || request.getAvailable());
        item.setActive(request.getActive() == null || request.getActive());
    }

    private ItemResponse toResponse(Item item, boolean includeCost) {
        ItemResponse res = modelMapper.map(item, ItemResponse.class);
        res.setCategoryId(item.getCategory().getId());
        res.setCategoryName(item.getCategory().getName());
        if (includeCost) {
            res.setMarginPercent(MoneyUtil.marginPercent(item.getSellingPrice(), item.getCostPrice()));
        } else {
            res.setCostPrice(null);
            res.setMarginPercent(null);
        }
        return res;
    }
}
