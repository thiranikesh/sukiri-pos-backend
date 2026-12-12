package lk.acpt.pos.sukiri_pos.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerDetailResponse;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerRequest;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderSummaryResponse;
import lk.acpt.pos.sukiri_pos.service.CustomerService;
import lk.acpt.pos.sukiri_pos.service.OrderService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final OrderService orderService;

    @GetMapping
    public PageResponse<CustomerResponse> search(@RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return customerService.search(search, page, size);
    }

    @GetMapping("/{id}")
    public CustomerDetailResponse get(@PathVariable Long id) {
        return customerService.get(id);
    }

    @GetMapping("/{id}/orders")
    public PageResponse<OrderSummaryResponse> orders(@PathVariable Long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        customerService.get(id); // 404 if the customer does not exist
        return orderService.search(null, null, null, null, null, id, null, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return customerService.create(request);
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return customerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        customerService.delete(id);
    }
}
