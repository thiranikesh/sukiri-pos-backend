package lk.acpt.pos.sukiri_pos.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.order.BillResponse;
import lk.acpt.pos.sukiri_pos.dto.order.KotResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderCreateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderLineRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderLineUpdateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderSummaryResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderUpdateRequest;
import lk.acpt.pos.sukiri_pos.entity.Customer;
import lk.acpt.pos.sukiri_pos.entity.DiningTable;
import lk.acpt.pos.sukiri_pos.entity.Item;
import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.OrderLine;
import lk.acpt.pos.sukiri_pos.entity.Setting;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.exception.BusinessRuleException;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ForbiddenOperationException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.CustomerRepository;
import lk.acpt.pos.sukiri_pos.repository.DiningTableRepository;
import lk.acpt.pos.sukiri_pos.repository.ItemRepository;
import lk.acpt.pos.sukiri_pos.repository.OrderRepository;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lk.acpt.pos.sukiri_pos.security.UserPrincipal;
import lk.acpt.pos.sukiri_pos.service.OrderCalculationService;
import lk.acpt.pos.sukiri_pos.service.OrderService;
import lk.acpt.pos.sukiri_pos.service.SettingService;
import lk.acpt.pos.sukiri_pos.util.BillNumberGenerator;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lk.acpt.pos.sukiri_pos.util.TextUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final int MAX_QTY = 999;

    private final OrderRepository orderRepository;
    private final ItemRepository itemRepository;
    private final DiningTableRepository tableRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final SettingService settingService;
    private final OrderCalculationService calculationService;
    private final BillNumberGenerator billNumberGenerator;
    private final OrderMapper orderMapper;

    // ---------------------------------------------------------------- create / read

    @Override
    @Transactional
    public OrderResponse create(OrderCreateRequest request, Long userId) {
        Setting settings = settingService.getCurrent();
        Order order = new Order();
        order.setOrderType(request.getOrderType());
        order.setStatus(OrderStatus.OPEN);
        order.setCreatedBy(user(userId));
        order.setTaxName(settings.getTaxName());
        order.setTaxRate(MoneyUtil.scale(settings.getTaxRate()));

        switch (request.getOrderType()) {
            case DINE_IN -> {
                if (request.getTableId() == null) {
                    throw new BadRequestException("A table is required for dine-in orders");
                }
                DiningTable table = tableRepository.findByIdForUpdate(request.getTableId())
                        .orElseThrow(() -> new BadRequestException("Table not found"));
                if (!table.isActive()) {
                    throw new BusinessRuleException("Table " + table.getName() + " is not active");
                }
                if (orderRepository.existsByTableIdAndStatus(table.getId(), OrderStatus.OPEN)) {
                    throw new ConflictException("Table " + table.getName() + " already has an open order");
                }
                order.setTable(table);
                order.setServiceChargeRate(MoneyUtil.scale(settings.getServiceChargeRate()));
                if (request.getCustomerId() != null) {
                    order.setCustomer(customer(request.getCustomerId()));
                }
            }
            case TAKEAWAY -> {
                if (request.getCustomerId() != null) {
                    order.setCustomer(customer(request.getCustomerId()));
                }
            }
            case DELIVERY -> {
                if (request.getCustomerId() == null) {
                    throw new BadRequestException("A customer is required for delivery orders");
                }
                Customer customer = customer(request.getCustomerId());
                order.setCustomer(customer);
                order.setDeliveryAddress(resolveDeliveryAddress(request.getDeliveryAddress(), customer));
                order.setDeliveryFee(MoneyUtil.scale(request.getDeliveryFee() != null ? request.getDeliveryFee()
                        : settings.getDefaultDeliveryFee()));
            }
        }

        order.setBillNo(billNumberGenerator.next());
        User creator = order.getCreatedBy();
        for (OrderLineRequest line : request.getLines()) {
            addOrMergeLine(order, line, creator);
        }
        calculationService.recalculate(order);
        Order saved = orderRepository.saveAndFlush(order);
        log.info("Order {} created ({}) by {}", saved.getBillNo(), saved.getOrderType(), creator.getUsername());
        return orderMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return orderMapper.toResponse(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> search(LocalDate from, LocalDate to, OrderStatus status,
            OrderType type, Long userId, Long customerId, String query, int page, int size) {
        LocalDateTime start = from == null ? null : from.atStartOfDay();
        LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay();
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.of(orderRepository.search(start, end, status, type, userId, customerId,
                TextUtil.clean(query), pageable), orderMapper::toSummary);
    }

    // ---------------------------------------------------------------- edit while OPEN

    @Override
    @Transactional
    public OrderResponse update(Long id, OrderUpdateRequest request) {
        Order order = findOpen(id);
        if (request.getCustomerId() != null) {
            order.setCustomer(customer(request.getCustomerId()));
        } else if (order.getOrderType() == OrderType.DELIVERY) {
            throw new BadRequestException("A customer is required for delivery orders");
        } else {
            order.setCustomer(null);
        }
        if (order.getOrderType() == OrderType.DELIVERY) {
            order.setDeliveryAddress(resolveDeliveryAddress(request.getDeliveryAddress(), order.getCustomer()));
            if (request.getDeliveryFee() != null) {
                order.setDeliveryFee(MoneyUtil.scale(request.getDeliveryFee()));
            }
        }
        calculationService.recalculate(order);
        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse addLine(Long orderId, OrderLineRequest request, Long userId) {
        Order order = findEditable(orderId);
        addOrMergeLine(order, request, user(userId));
        calculationService.recalculate(order);
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public OrderResponse updateLine(Long orderId, Long lineId, OrderLineUpdateRequest request, Long userId) {
        Order order = findEditable(orderId);
        OrderLine line = findLine(order, lineId);
        int newQty = request.getQuantity();

        if (newQty < line.getKotSentQty()) {
            String reason = TextUtil.clean(request.getReason());
            if (reason == null) {
                throw new BadRequestException("A reason is required to reduce an item already sent to the kitchen");
            }
            log.warn("Order {}: {} reduced from {} to {} after KOT. Reason: {}", order.getBillNo(),
                    line.getItemName(), line.getQuantity(), newQty, reason);
            line.setKotSentQty(newQty);
        }
        line.setQuantity(newQty);
        line.setNote(TextUtil.clean(request.getNote()));

        DiscountType type = request.getDiscountType() == null ? DiscountType.NONE : request.getDiscountType();
        BigDecimal value = type == DiscountType.NONE ? MoneyUtil.ZERO : MoneyUtil.scale(request.getDiscountValue());
        if (type != DiscountType.NONE && value.signum() == 0) {
            type = DiscountType.NONE;
        }
        boolean discountChanged = type != line.getDiscountType() || value.compareTo(line.getDiscountValue()) != 0;
        line.setDiscountType(type);
        line.setDiscountValue(value);
        line.setDiscountReason(type == DiscountType.NONE ? null : TextUtil.clean(request.getDiscountReason()));
        if (discountChanged) {
            line.setDiscountBy(type == DiscountType.NONE ? null : user(userId));
        }
        // Validates the discount against the new subtotal (ORD-05) and updates all totals.
        calculationService.recalculate(order);
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public OrderResponse removeLine(Long orderId, Long lineId, String reason, Long userId) {
        Order order = findEditable(orderId);
        OrderLine line = findLine(order, lineId);
        if (line.getKotSentQty() > 0) {
            String cleaned = TextUtil.clean(reason);
            if (cleaned == null) {
                throw new BadRequestException("A reason is required to remove an item already sent to the kitchen");
            }
            log.warn("Order {}: removed {} x{} after KOT by user {}. Reason: {}", order.getBillNo(),
                    line.getItemName(), line.getQuantity(), userId, cleaned);
        }
        order.getLines().remove(line);
        calculationService.recalculate(order);
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public KotResponse sendToKitchen(Long orderId, Long userId) {
        Order order = findOpen(orderId);
        List<KotResponse.KotLine> kotLines = new ArrayList<>();
        for (OrderLine line : order.getLines()) {
            int unsent = line.getUnsentQty();
            if (unsent > 0) {
                kotLines.add(new KotResponse.KotLine(line.getItemName(), unsent, line.getNote()));
                line.setKotSentQty(line.getQuantity());
            }
        }
        if (kotLines.isEmpty()) {
            throw new BusinessRuleException("Nothing new to send to the kitchen");
        }
        order.setKotCount(order.getKotCount() + 1);
        orderRepository.saveAndFlush(order);

        KotResponse kot = new KotResponse();
        kot.setOrderId(order.getId());
        kot.setBillNo(order.getBillNo());
        kot.setOrderType(order.getOrderType());
        kot.setTableName(order.getTable() == null ? null : order.getTable().getName());
        kot.setKotNumber(order.getKotCount());
        kot.setPrintedByName(user(userId).getFullName());
        kot.setPrintedAt(LocalDateTime.now());
        kot.setLines(kotLines);
        kot.setOrder(orderMapper.toResponse(order));
        return kot;
    }

    // ---------------------------------------------------------------- cancel / void / bill

    @Override
    @Transactional
    public OrderResponse cancel(Long orderId, String reason, UserPrincipal principal) {
        Order order = findOpen(orderId);
        if (!principal.isAdmin() && order.getKotCount() > 0) {
            throw new ForbiddenOperationException(
                    "This order was already sent to the kitchen. Only an admin can cancel it.");
        }
        if (!order.getPayments().isEmpty()) {
            throw new BusinessRuleException("This order has payments and cannot be cancelled");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        order.setCancelVoidReason(reason.trim());
        order.setCancelVoidBy(user(principal.getId()));
        log.info("Order {} cancelled by {}: {}", order.getBillNo(), principal.getUsername(), reason);
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public OrderResponse voidOrder(Long orderId, String reason, Long userId) {
        Order order = find(orderId);
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BusinessRuleException("Only paid orders can be voided");
        }
        order.setStatus(OrderStatus.VOIDED);
        order.setVoidedAt(LocalDateTime.now());
        order.setCancelVoidReason(reason.trim());
        order.setCancelVoidBy(user(userId));
        log.warn("Order {} voided by user {}: {}", order.getBillNo(), userId, reason);
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional(readOnly = true)
    public BillResponse getBill(Long orderId) {
        Setting s = settingService.getCurrent();
        BillResponse bill = new BillResponse();
        bill.setHotelName(s.getHotelName());
        bill.setAddress(s.getAddress());
        bill.setPhone(s.getPhone());
        bill.setTaxRegistrationNo(s.getTaxRegistrationNo());
        bill.setBillFooter(s.getBillFooter());
        bill.setOrder(get(orderId));
        return bill;
    }

    // ---------------------------------------------------------------- helpers

    /** Adds a line, or increases the quantity of an existing line for the same item and note (ORD-02). */
    private void addOrMergeLine(Order order, OrderLineRequest request, User user) {
        Item item = itemRepository.findById(request.getItemId())
                .orElseThrow(() -> new BadRequestException("Item not found"));
        if (!item.isActive() || !item.isAvailable()) {
            throw new BusinessRuleException(item.getName() + " is not available");
        }
        int qty = request.getQuantity() == null ? 1 : request.getQuantity();
        String note = TextUtil.clean(request.getNote());

        OrderLine existing = order.getLines().stream()
                .filter(l -> l.getItem().getId().equals(item.getId()) && Objects.equals(l.getNote(), note))
                .findFirst().orElse(null);
        if (existing != null) {
            if (existing.getQuantity() + qty > MAX_QTY) {
                throw new BadRequestException("Quantity cannot be more than " + MAX_QTY);
            }
            existing.setQuantity(existing.getQuantity() + qty);
            return;
        }
        OrderLine line = new OrderLine();
        line.setItem(item);
        line.setItemName(item.getName());
        line.setUnitPrice(item.getSellingPrice());
        line.setUnitCost(item.getCostPrice());
        line.setQuantity(qty);
        line.setNote(note);
        line.setDiscountType(DiscountType.NONE);
        line.setDiscountValue(MoneyUtil.ZERO);
        order.addLine(line);
    }

    private String resolveDeliveryAddress(String requested, Customer customer) {
        String address = TextUtil.clean(requested);
        if (address == null && customer != null) {
            address = TextUtil.clean(customer.getAddress());
        }
        if (address == null) {
            throw new BadRequestException("A delivery address is required for delivery orders");
        }
        return address;
    }

    private Order find(Long id) {
        return orderRepository.findDetailedById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private Order findOpen(Long id) {
        Order order = find(id);
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new BusinessRuleException("Order is not open");
        }
        return order;
    }

    /** Lines can change only while the order is OPEN and before any payment was taken. */
    private Order findEditable(Long id) {
        Order order = findOpen(id);
        if (!order.getPayments().isEmpty()) {
            throw new BusinessRuleException("Items cannot be changed after a payment was taken");
        }
        return order;
    }

    private OrderLine findLine(Order order, Long lineId) {
        return order.getLines().stream().filter(l -> l.getId().equals(lineId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Order line not found"));
    }

    private Customer customer(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new BadRequestException("Customer not found"));
    }

    private User user(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
