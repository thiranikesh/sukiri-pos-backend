package lk.acpt.pos.sukiri_pos.service;

import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerDetailResponse;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerRequest;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerResponse;

public interface CustomerService {

    PageResponse<CustomerResponse> search(String query, int page, int size);

    CustomerDetailResponse get(Long id);

    CustomerResponse create(CustomerRequest request);

    CustomerResponse update(Long id, CustomerRequest request);

    void delete(Long id);
}
