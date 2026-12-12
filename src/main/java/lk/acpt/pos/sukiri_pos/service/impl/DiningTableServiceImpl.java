package lk.acpt.pos.sukiri_pos.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.table.DiningTableRequest;
import lk.acpt.pos.sukiri_pos.dto.table.DiningTableResponse;
import lk.acpt.pos.sukiri_pos.entity.DiningTable;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.DiningTableRepository;
import lk.acpt.pos.sukiri_pos.service.DiningTableService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiningTableServiceImpl implements DiningTableService {

    private final DiningTableRepository tableRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public List<DiningTableResponse> list(boolean includeInactive) {
        List<DiningTable> tables = includeInactive ? tableRepository.findAllByOrderByNameAsc()
                : tableRepository.findByActiveTrueOrderByNameAsc();
        return tables.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public DiningTableResponse create(DiningTableRequest request) {
        String name = request.getName().trim().toUpperCase();
        if (tableRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Table '" + name + "' already exists");
        }
        DiningTable table = new DiningTable();
        table.setName(name);
        table.setActive(request.getActive() == null || request.getActive());
        return toResponse(tableRepository.save(table));
    }

    @Override
    @Transactional
    public DiningTableResponse update(Long id, DiningTableRequest request) {
        DiningTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
        String name = request.getName().trim().toUpperCase();
        if (tableRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Table '" + name + "' already exists");
        }
        table.setName(name);
        table.setActive(request.getActive() == null || request.getActive());
        return toResponse(table);
    }

    private DiningTableResponse toResponse(DiningTable table) {
        return modelMapper.map(table, DiningTableResponse.class);
    }
}
