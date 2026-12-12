package lk.acpt.pos.sukiri_pos.service;

import java.util.List;

import lk.acpt.pos.sukiri_pos.dto.item.ItemRequest;
import lk.acpt.pos.sukiri_pos.dto.item.ItemResponse;

public interface ItemService {

    /** includeCost=false hides cost price and margin (cashier view, spec ITM-07). */
    List<ItemResponse> list(String search, Long categoryId, Boolean active, Boolean available, boolean includeCost);

    ItemResponse get(Long id, boolean includeCost);

    ItemResponse create(ItemRequest request);

    ItemResponse update(Long id, ItemRequest request);

    ItemResponse setAvailability(Long id, boolean available);
}
