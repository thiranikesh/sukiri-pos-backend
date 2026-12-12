package lk.acpt.pos.sukiri_pos.service;

import java.util.List;

import lk.acpt.pos.sukiri_pos.dto.category.CategoryRequest;
import lk.acpt.pos.sukiri_pos.dto.category.CategoryResponse;

public interface CategoryService {

    List<CategoryResponse> list(boolean includeInactive);

    CategoryResponse create(CategoryRequest request);

    CategoryResponse update(Long id, CategoryRequest request);
}
