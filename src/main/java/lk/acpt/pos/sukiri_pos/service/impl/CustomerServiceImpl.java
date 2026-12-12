package lk.acpt.pos.sukiri_pos.service.impl;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerDetailResponse;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerRequest;
import lk.acpt.pos.sukiri_pos.dto.customer.CustomerResponse;
import lk.acpt.pos.sukiri_pos.entity.Customer;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.exception.BusinessRuleException;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.CustomerRepository;
import lk.acpt.pos.sukiri_pos.repository.OrderRepository;
import lk.acpt.pos.sukiri_pos.service.CustomerService;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lk.acpt.pos.sukiri_pos.util.TextUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> search(String query, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("name"));
        return PageResponse.of(customerRepository.search(TextUtil.clean(query), pageable), this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDetailResponse get(Long id) {
        CustomerDetailResponse res = modelMapper.map(find(id), CustomerDetailResponse.class);
        res.setOrderCount(orderRepository.countByCustomerIdAndStatus(id, OrderStatus.PAID));
        res.setTotalSpent(MoneyUtil.scale(orderRepository.sumGrandTotalByCustomerAndStatus(id, OrderStatus.PAID)));
        return res;
    }

    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String phone = request.getPhone().trim();
        if (customerRepository.existsByPhone(phone)) {
            throw new ConflictException("A customer with phone " + phone + " already exists");
        }
        Customer customer = new Customer();
        apply(customer, request);
        return toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = find(id);
        String phone = request.getPhone().trim();
        if (customerRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new ConflictException("A customer with phone " + phone + " already exists");
        }
        apply(customer, request);
        return toResponse(customer);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Customer customer = find(id);
        if (orderRepository.existsByCustomerId(id)) {
            throw new BusinessRuleException("This customer has orders and cannot be deleted");
        }
        customerRepository.delete(customer);
    }

    private Customer find(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private void apply(Customer customer, CustomerRequest request) {
        customer.setName(request.getName().trim());
        customer.setPhone(request.getPhone().trim());
        customer.setAddress(TextUtil.clean(request.getAddress()));
        customer.setNotes(TextUtil.clean(request.getNotes()));
    }

    private CustomerResponse toResponse(Customer customer) {
        return modelMapper.map(customer, CustomerResponse.class);
    }
}
