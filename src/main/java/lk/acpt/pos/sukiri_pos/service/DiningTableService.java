package lk.acpt.pos.sukiri_pos.service;

import java.util.List;

import lk.acpt.pos.sukiri_pos.dto.table.DiningTableRequest;
import lk.acpt.pos.sukiri_pos.dto.table.DiningTableResponse;

public interface DiningTableService {

    List<DiningTableResponse> list(boolean includeInactive);

    DiningTableResponse create(DiningTableRequest request);

    DiningTableResponse update(Long id, DiningTableRequest request);
}
