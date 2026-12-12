package lk.acpt.pos.sukiri_pos.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lk.acpt.pos.sukiri_pos.dto.item.AvailabilityRequest;
import lk.acpt.pos.sukiri_pos.dto.item.ItemRequest;
import lk.acpt.pos.sukiri_pos.dto.item.ItemResponse;
import lk.acpt.pos.sukiri_pos.security.UserPrincipal;
import lk.acpt.pos.sukiri_pos.service.ItemService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    /** Cashiers only see active items, without cost price or margin. */
    @GetMapping
    public List<ItemResponse> list(@RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean available,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean admin = principal.isAdmin();
        return itemService.list(search, categoryId, admin ? active : Boolean.TRUE, available, admin);
    }

    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return itemService.get(id, principal.isAdmin());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse create(@Valid @RequestBody ItemRequest request) {
        return itemService.create(request);
    }

    @PutMapping("/{id}")
    public ItemResponse update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        return itemService.update(id, request);
    }

    @PatchMapping("/{id}/availability")
    public ItemResponse setAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return itemService.setAvailability(id, request.getAvailable());
    }
}
