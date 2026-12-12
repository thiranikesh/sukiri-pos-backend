package lk.acpt.pos.sukiri_pos.service.impl;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.table.DiningTableRequest;
import lk.acpt.pos.sukiri_pos.dto.table.DiningTableResponse;
import lk.acpt.pos.sukiri_pos.entity.DiningTable;
import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.exception.BusinessRuleException;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.DiningTableRepository;
import lk.acpt.pos.sukiri_pos.repository.OrderRepository;
import lk.acpt.pos.sukiri_pos.service.DiningTableService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiningTableServiceImpl implements DiningTableService {

    private final DiningTableRepository tableRepository;
    private final OrderRepository orderRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public List<DiningTableResponse> list(boolean includeInactive) {
        List<DiningTable> tables = includeInactive ? tableRepository.findAllByOrderByNameAsc()
                : tableRepository.findByActiveTrueOrderByNameAsc();
        Map<Long, Order> openByTable = orderRepository.findWithTableByStatus(OrderStatus.OPEN).stream()
                .collect(Collectors.toMap(o -> o.getTable().getId(), Function.identity(), (a, b) -> a));
        return tables.stream().map(t -> {
            DiningTableResponse res = toResponse(t);
            Order open = openByTable.get(t.getId());
            if (open != null) {
                res.setOccupied(true);
                res.setOpenOrderId(open.getId());
                res.setOpenOrderBillNo(open.getBillNo());
                res.setOpenOrderTotal(open.getGrandTotal());
            }
            return res;
        }).toList();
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
        boolean active = request.getActive() == null || request.getActive();
        if (!active && table.isActive() && orderRepository.existsByTableIdAndStatus(id, OrderStatus.OPEN)) {
            throw new BusinessRuleException("Table " + table.getName() + " has an open order and cannot be deactivated");
        }
        table.setName(name);
        table.setActive(active);
        return toResponse(table);
    }

    private DiningTableResponse toResponse(DiningTable table) {
        return modelMapper.map(table, DiningTableResponse.class);
    }
}
