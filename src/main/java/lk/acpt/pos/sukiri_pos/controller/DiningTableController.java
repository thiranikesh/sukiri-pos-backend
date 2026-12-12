package lk.acpt.pos.sukiri_pos.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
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
import lk.acpt.pos.sukiri_pos.dto.table.DiningTableRequest;
import lk.acpt.pos.sukiri_pos.dto.table.DiningTableResponse;
import lk.acpt.pos.sukiri_pos.service.DiningTableService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tables")
@RequiredArgsConstructor
public class DiningTableController {

    private final DiningTableService tableService;

    @GetMapping
    public List<DiningTableResponse> list(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return tableService.list(includeInactive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiningTableResponse create(@Valid @RequestBody DiningTableRequest request) {
        return tableService.create(request);
    }

    @PutMapping("/{id}")
    public DiningTableResponse update(@PathVariable Long id, @Valid @RequestBody DiningTableRequest request) {
        return tableService.update(id, request);
    }
}
