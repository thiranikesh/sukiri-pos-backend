package lk.acpt.pos.sukiri_pos.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.report.CsvFile;
import lk.acpt.pos.sukiri_pos.dto.report.DashboardResponse;
import lk.acpt.pos.sukiri_pos.dto.report.DiscountReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.ItemSalesReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.LowStockReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.ReportSummary;
import lk.acpt.pos.sukiri_pos.dto.report.RevenueReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.RevenueReportResponse.BreakdownRow;
import lk.acpt.pos.sukiri_pos.dto.report.RevenueReportResponse.PaymentRow;
import lk.acpt.pos.sukiri_pos.dto.report.RevenueReportResponse.TypeRow;
import lk.acpt.pos.sukiri_pos.entity.Ingredient;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.IngredientRepository;
import lk.acpt.pos.sukiri_pos.repository.OrderRepository;
import lk.acpt.pos.sukiri_pos.repository.ReportRepository;
import lk.acpt.pos.sukiri_pos.repository.StockMovementRepository;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.DiscountLine;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.ItemTotal;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.OrderFigures;
import lk.acpt.pos.sukiri_pos.service.ReportService;
import lk.acpt.pos.sukiri_pos.util.CsvWriter;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.DateRange;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.Period;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;

/**
 * Reports (spec §4.10, formulas §6.3). Only PAID orders count, grouped by paidAt. Sums come from
 * the database; derived figures (profit, margin, averages, changes) are calculated here with
 * BigDecimal. Missing hours/days are filled with zero rows so charts have no gaps.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final int TOP_N = 10;

    private final ReportRepository reportRepository;
    private final OrderRepository orderRepository;
    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository movementRepository;

    // ------------------------------------------------------------------ dashboard

    @Override
    public DashboardResponse dashboard() {
        LocalDate today = LocalDate.now();
        DateRange week = new DateRange(today.minusDays(6), today);
        List<OrderFigures> weekOrders = reportRepository.orderFigures(week.start(), week.end());

        List<OrderFigures> todayOrders = weekOrders.stream()
                .filter(o -> o.paidAt().toLocalDate().equals(today)).toList();
        List<OrderFigures> yesterdayOrders = weekOrders.stream()
                .filter(o -> o.paidAt().toLocalDate().equals(today.minusDays(1))).toList();

        Map<LocalDate, List<OrderFigures>> byDay = weekOrders.stream()
                .collect(Collectors.groupingBy(o -> o.paidAt().toLocalDate()));
        List<DashboardResponse.DayRow> days = new ArrayList<>();
        for (LocalDate d = week.from(); !d.isAfter(today); d = d.plusDays(1)) {
            ReportSummary s = summarize(byDay.getOrDefault(d, List.of()));
            days.add(new DashboardResponse.DayRow(d, s.orders(), s.netSales(), s.grossProfit()));
        }

        DateRange todayRange = new DateRange(today, today);
        List<DashboardResponse.TopItem> topItems = reportRepository.itemTotals(todayRange.start(), todayRange.end())
                .stream().limit(5)
                .map(i -> new DashboardResponse.TopItem(i.name(), nz(i.quantity()), MoneyUtil.scale(i.netSales())))
                .toList();

        return new DashboardResponse(today, summarize(todayOrders), summarize(yesterdayOrders), days, topItems,
                orderRepository.countByStatus(OrderStatus.OPEN), ingredientRepository.countLowStock());
    }

    // ------------------------------------------------------------------ revenue

    @Override
    public RevenueReportResponse revenue(Period period, DateRange range) {
        List<OrderFigures> orders = reportRepository.orderFigures(range.start(), range.end());
        DateRange prevRange = range.previous();
        ReportSummary summary = summarize(orders);
        ReportSummary previous = summarize(reportRepository.orderFigures(prevRange.start(), prevRange.end()));

        boolean hourly = range.days() == 1;
        List<BreakdownRow> breakdown = hourly ? hourly(orders, range.from()) : daily(orders, range);

        Map<OrderType, List<OrderFigures>> byTypeMap = orders.stream()
                .collect(Collectors.groupingBy(OrderFigures::orderType, () -> new EnumMap<>(OrderType.class),
                        Collectors.toList()));
        List<TypeRow> byType = new ArrayList<>();
        for (OrderType type : OrderType.values()) {
            ReportSummary s = summarize(byTypeMap.getOrDefault(type, List.of()));
            byType.add(new TypeRow(type, s.orders(), s.netSales(), s.grossProfit(), s.marginPercent()));
        }

        Map<PaymentMethod, PaymentRow> payments = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod m : PaymentMethod.values()) {
            payments.put(m, new PaymentRow(m, 0, MoneyUtil.ZERO));
        }
        reportRepository.paymentTotals(range.start(), range.end()).forEach(p -> payments.put(p.method(),
                new PaymentRow(p.method(), nz(p.count()), MoneyUtil.scale(p.amount()))));

        return new RevenueReportResponse(period.name(), range.from(), range.to(), prevRange.from(), prevRange.to(),
                summary, previous, changes(summary, previous), hourly ? "HOUR" : "DAY", breakdown, byType,
                List.copyOf(payments.values()));
    }

    private List<BreakdownRow> hourly(List<OrderFigures> orders, LocalDate date) {
        Map<Integer, List<OrderFigures>> byHour = orders.stream()
                .collect(Collectors.groupingBy(o -> o.paidAt().getHour()));
        List<BreakdownRow> rows = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            rows.add(breakdownRow(String.format("%02d:00", h), date, h, byHour.getOrDefault(h, List.of())));
        }
        return rows;
    }

    private List<BreakdownRow> daily(List<OrderFigures> orders, DateRange range) {
        Map<LocalDate, List<OrderFigures>> byDay = orders.stream()
                .collect(Collectors.groupingBy(o -> o.paidAt().toLocalDate()));
        List<BreakdownRow> rows = new ArrayList<>();
        for (LocalDate d = range.from(); !d.isAfter(range.to()); d = d.plusDays(1)) {
            rows.add(breakdownRow(d.toString(), d, null, byDay.getOrDefault(d, List.of())));
        }
        return rows;
    }

    private BreakdownRow breakdownRow(String label, LocalDate date, Integer hour, List<OrderFigures> orders) {
        ReportSummary s = summarize(orders);
        return new BreakdownRow(label, date, hour, s.orders(), s.netSales(), s.cogs(), s.grossProfit(),
                s.marginPercent());
    }

    /** Spec §6.3. Public and static so the formulas can be unit tested without a database. */
    public static ReportSummary summarize(List<OrderFigures> orders) {
        BigDecimal net = BigDecimal.ZERO;
        BigDecimal discounts = BigDecimal.ZERO;
        BigDecimal service = BigDecimal.ZERO;
        BigDecimal delivery = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal cogs = BigDecimal.ZERO;
        for (OrderFigures o : orders) {
            net = net.add(MoneyUtil.nz(o.netSales()));
            discounts = discounts.add(MoneyUtil.nz(o.discounts()));
            service = service.add(MoneyUtil.nz(o.serviceCharge()));
            delivery = delivery.add(MoneyUtil.nz(o.deliveryFee()));
            tax = tax.add(MoneyUtil.nz(o.taxAmount()));
            total = total.add(MoneyUtil.nz(o.grandTotal()));
            cogs = cogs.add(MoneyUtil.nz(o.cogs()));
        }
        long count = orders.size();
        BigDecimal profit = net.subtract(cogs);
        BigDecimal average = count == 0 ? MoneyUtil.ZERO
                : net.divide(BigDecimal.valueOf(count), MoneyUtil.SCALE, MoneyUtil.ROUNDING);
        return new ReportSummary(count, MoneyUtil.scale(net.add(discounts)), MoneyUtil.scale(discounts),
                MoneyUtil.scale(net), MoneyUtil.scale(service), MoneyUtil.scale(delivery), MoneyUtil.scale(tax),
                MoneyUtil.scale(total), MoneyUtil.scale(cogs), MoneyUtil.scale(profit),
                MoneyUtil.marginPercent(net, cogs), average);
    }

    /** Change % per figure; for marginPercent the difference in percentage points. */
    static Map<String, BigDecimal> changes(ReportSummary cur, ReportSummary prev) {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        m.put("orders", changePercent(BigDecimal.valueOf(cur.orders()), BigDecimal.valueOf(prev.orders())));
        m.put("grossSales", changePercent(cur.grossSales(), prev.grossSales()));
        m.put("discounts", changePercent(cur.discounts(), prev.discounts()));
        m.put("netSales", changePercent(cur.netSales(), prev.netSales()));
        m.put("serviceCharge", changePercent(cur.serviceCharge(), prev.serviceCharge()));
        m.put("deliveryFees", changePercent(cur.deliveryFees(), prev.deliveryFees()));
        m.put("taxCollected", changePercent(cur.taxCollected(), prev.taxCollected()));
        m.put("totalCollected", changePercent(cur.totalCollected(), prev.totalCollected()));
        m.put("cogs", changePercent(cur.cogs(), prev.cogs()));
        m.put("grossProfit", changePercent(cur.grossProfit(), prev.grossProfit()));
        m.put("averageOrderValue", changePercent(cur.averageOrderValue(), prev.averageOrderValue()));
        m.put("marginPercent", cur.marginPercent() == null || prev.marginPercent() == null ? null
                : cur.marginPercent().subtract(prev.marginPercent()));
        return m;
    }

    static BigDecimal changePercent(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.signum() == 0) {
            return null;
        }
        return MoneyUtil.nz(current).subtract(previous).multiply(MoneyUtil.HUNDRED)
                .divide(previous.abs(), MoneyUtil.SCALE, MoneyUtil.ROUNDING);
    }

    // ------------------------------------------------------------------ item sales

    @Override
    public ItemSalesReportResponse itemSales(DateRange range) {
        List<ItemTotal> totals = reportRepository.itemTotals(range.start(), range.end());

        Set<Long> topQty = topIds(totals, Comparator.comparingLong((ItemTotal t) -> nz(t.quantity())));
        Set<Long> topProfit = topIds(totals, Comparator.comparing(ReportServiceImpl::profitOf));

        List<ItemSalesReportResponse.Row> rows = totals.stream()
                .map(t -> itemRow(t, topQty.contains(t.itemId()), topProfit.contains(t.itemId())))
                .toList();

        long qty = 0;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal disc = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        BigDecimal cogs = BigDecimal.ZERO;
        for (ItemSalesReportResponse.Row r : rows) {
            qty += r.quantity();
            gross = gross.add(r.grossSales());
            disc = disc.add(r.discounts());
            net = net.add(r.netSales());
            cogs = cogs.add(r.cogs());
        }
        ItemSalesReportResponse.Row total = new ItemSalesReportResponse.Row(null, null, "Total", null, qty,
                MoneyUtil.scale(gross), MoneyUtil.scale(disc), MoneyUtil.scale(net), MoneyUtil.scale(cogs),
                MoneyUtil.scale(net.subtract(cogs)), MoneyUtil.marginPercent(net, cogs), false, false);
        return new ItemSalesReportResponse(range.from(), range.to(), rows, total);
    }

    private static Set<Long> topIds(List<ItemTotal> totals, Comparator<ItemTotal> by) {
        return totals.stream().sorted(by.reversed()).limit(TOP_N).map(ItemTotal::itemId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private static BigDecimal profitOf(ItemTotal t) {
        return MoneyUtil.nz(t.netSales()).subtract(MoneyUtil.nz(t.cogs()));
    }

    private static ItemSalesReportResponse.Row itemRow(ItemTotal t, boolean topQty, boolean topProfit) {
        BigDecimal net = MoneyUtil.nz(t.netSales());
        BigDecimal cogs = MoneyUtil.nz(t.cogs());
        return new ItemSalesReportResponse.Row(t.itemId(), t.code(), t.name(), t.categoryName(), nz(t.quantity()),
                MoneyUtil.scale(t.grossSales()), MoneyUtil.scale(t.discounts()), MoneyUtil.scale(net),
                MoneyUtil.scale(cogs), MoneyUtil.scale(net.subtract(cogs)), MoneyUtil.marginPercent(net, cogs),
                topQty, topProfit);
    }

    // ------------------------------------------------------------------ discounts

    @Override
    public DiscountReportResponse discounts(DateRange range) {
        List<DiscountLine> lines = reportRepository.discountLines(range.start(), range.end());
        BigDecimal total = lines.stream().map(DiscountLine::discountAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DiscountReportResponse(range.from(), range.to(), lines.size(), MoneyUtil.scale(total),
                group(lines, DiscountLine::itemName), group(lines, l -> l.userName() == null ? "—" : l.userName()),
                lines.stream().map(l -> new DiscountReportResponse.Line(l.billNo(), l.paidAt(), l.itemName(),
                        l.quantity(), l.discountType(), l.discountValue(), l.discountAmount(), l.reason(),
                        l.userName())).toList());
    }

    private static List<DiscountReportResponse.Group> group(List<DiscountLine> lines,
            Function<DiscountLine, String> key) {
        Map<String, List<DiscountLine>> groups = lines.stream().collect(Collectors.groupingBy(key));
        return groups.entrySet().stream()
                .map(e -> new DiscountReportResponse.Group(e.getKey(), e.getValue().size(),
                        MoneyUtil.scale(e.getValue().stream().map(DiscountLine::discountAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add))))
                .sorted(Comparator.comparing(DiscountReportResponse.Group::amount).reversed()
                        .thenComparing(DiscountReportResponse.Group::name))
                .toList();
    }

    // ------------------------------------------------------------------ low stock

    @Override
    public LowStockReportResponse lowStock() {
        List<Ingredient> low = ingredientRepository.search(null, true, true);
        Map<Long, LocalDateTime> lastPurchase = new HashMap<>();
        if (!low.isEmpty()) {
            for (Object[] row : movementRepository.findLastPurchaseTimes(low.stream().map(Ingredient::getId).toList())) {
                lastPurchase.put((Long) row[0], (LocalDateTime) row[1]);
            }
        }

        // OUT first, then by currentQuantity / reorderLevel, lowest first (spec RPT-10).
        List<Ingredient> sorted = low.stream()
                .sorted(Comparator.comparing((Ingredient i) -> !i.isOutOfStock())
                        .thenComparing(ReportServiceImpl::stockRatio)
                        .thenComparing(Ingredient::getName))
                .toList();

        List<LowStockReportResponse.Row> rows = new ArrayList<>();
        BigDecimal totalCost = BigDecimal.ZERO;
        long out = 0;
        for (Ingredient i : sorted) {
            BigDecimal qty = i.getCurrentQuantity();
            BigDecimal reorder = i.getReorderLevel();
            BigDecimal suggested = reorder.multiply(BigDecimal.valueOf(2)).subtract(qty).max(BigDecimal.ZERO)
                    .setScale(3, RoundingMode.HALF_UP);
            BigDecimal cost = MoneyUtil.scale(suggested.multiply(i.getUnitCost()));
            totalCost = totalCost.add(cost);
            if (i.isOutOfStock()) {
                out++;
            }
            rows.add(new LowStockReportResponse.Row(i.getId(), i.getName(), i.getUnit(),
                    IngredientServiceImpl.stockStatus(i), qty, reorder,
                    reorder.subtract(qty).max(BigDecimal.ZERO).setScale(3, RoundingMode.HALF_UP), suggested,
                    i.getUnitCost(), cost, i.getSupplier(), lastPurchase.get(i.getId())));
        }
        return new LowStockReportResponse(LocalDateTime.now(), out, rows.size() - out, MoneyUtil.scale(totalCost),
                rows);
    }

    private static BigDecimal stockRatio(Ingredient i) {
        return i.getReorderLevel().signum() == 0 ? BigDecimal.ZERO
                : i.getCurrentQuantity().divide(i.getReorderLevel(), 6, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------ CSV

    @Override
    public CsvFile exportCsv(String name, Period period, DateRange range) {
        String suffix = range.from() + "_" + range.to();
        return switch (name) {
            case "revenue" -> new CsvFile("revenue_" + suffix + ".csv", revenueCsv(revenue(period, range)));
            case "item-sales" -> new CsvFile("item-sales_" + suffix + ".csv", itemSalesCsv(itemSales(range)));
            case "discounts" -> new CsvFile("discounts_" + suffix + ".csv", discountsCsv(discounts(range)));
            case "low-stock" -> new CsvFile("low-stock_" + LocalDate.now() + ".csv", lowStockCsv(lowStock()));
            default -> throw new ResourceNotFoundException("Unknown report '" + name + "'");
        };
    }

    private static byte[] revenueCsv(RevenueReportResponse r) {
        CsvWriter csv = new CsvWriter();
        csv.row("Revenue and profit report", r.from(), r.to());
        csv.blank().row("Figure", "This period", "Previous period", "Change %");
        ReportSummary s = r.summary();
        ReportSummary p = r.previous();
        csv.row("Orders", s.orders(), p.orders(), r.changes().get("orders"));
        csv.row("Gross sales", s.grossSales(), p.grossSales(), r.changes().get("grossSales"));
        csv.row("Discounts", s.discounts(), p.discounts(), r.changes().get("discounts"));
        csv.row("Net sales", s.netSales(), p.netSales(), r.changes().get("netSales"));
        csv.row("Service charge", s.serviceCharge(), p.serviceCharge(), r.changes().get("serviceCharge"));
        csv.row("Delivery fees", s.deliveryFees(), p.deliveryFees(), r.changes().get("deliveryFees"));
        csv.row("Tax collected", s.taxCollected(), p.taxCollected(), r.changes().get("taxCollected"));
        csv.row("Total collected", s.totalCollected(), p.totalCollected(), r.changes().get("totalCollected"));
        csv.row("COGS", s.cogs(), p.cogs(), r.changes().get("cogs"));
        csv.row("Gross profit", s.grossProfit(), p.grossProfit(), r.changes().get("grossProfit"));
        csv.row("Profit margin %", s.marginPercent(), p.marginPercent(), r.changes().get("marginPercent"));
        csv.row("Average order value", s.averageOrderValue(), p.averageOrderValue(),
                r.changes().get("averageOrderValue"));
        csv.blank().row(r.granularity().equals("HOUR") ? "Hour" : "Date", "Orders", "Net sales", "COGS",
                "Gross profit", "Margin %");
        r.breakdown().forEach(b -> csv.row(b.label(), b.orders(), b.netSales(), b.cogs(), b.grossProfit(),
                b.marginPercent()));
        csv.blank().row("Order type", "Orders", "Net sales", "Gross profit", "Margin %");
        r.byType().forEach(t -> csv.row(t.orderType(), t.orders(), t.netSales(), t.grossProfit(), t.marginPercent()));
        csv.blank().row("Payment method", "Payments", "Amount");
        r.byPayment().forEach(m -> csv.row(m.method(), m.count(), m.amount()));
        return csv.toBytes();
    }

    private static byte[] itemSalesCsv(ItemSalesReportResponse r) {
        CsvWriter csv = new CsvWriter();
        csv.row("Code", "Item", "Category", "Qty sold", "Gross sales", "Discounts", "Net sales", "COGS",
                "Gross profit", "Margin %");
        r.rows().forEach(i -> csv.row(i.code(), i.name(), i.categoryName(), i.quantity(), i.grossSales(),
                i.discounts(), i.netSales(), i.cogs(), i.grossProfit(), i.marginPercent()));
        ItemSalesReportResponse.Row t = r.totals();
        csv.row("", "Total", "", t.quantity(), t.grossSales(), t.discounts(), t.netSales(), t.cogs(),
                t.grossProfit(), t.marginPercent());
        return csv.toBytes();
    }

    private static byte[] discountsCsv(DiscountReportResponse r) {
        CsvWriter csv = new CsvWriter();
        csv.row("Bill no", "Paid at", "Item", "Qty", "Type", "Value", "Discount", "Reason", "Given by");
        r.lines().forEach(l -> csv.row(l.billNo(), l.paidAt(), l.itemName(), l.quantity(), l.discountType(),
                l.discountValue(), l.discountAmount(), l.reason(), l.userName()));
        csv.row("", "", "Total", "", "", "", r.totalDiscount(), "", "");
        return csv.toBytes();
    }

    private static byte[] lowStockCsv(LowStockReportResponse r) {
        CsvWriter csv = new CsvWriter();
        csv.row("Ingredient", "Unit", "Status", "Current qty", "Reorder level", "Shortfall", "Suggested order",
                "Unit cost", "Estimated cost", "Supplier", "Last purchase");
        r.rows().forEach(i -> csv.row(i.name(), i.unit(), i.status(), i.currentQuantity(), i.reorderLevel(),
                i.shortfall(), i.suggestedOrderQuantity(), i.unitCost(), i.estimatedCost(), i.supplier(),
                i.lastPurchaseAt()));
        csv.row("Total", "", "", "", "", "", "", "", r.totalEstimatedCost(), "", "");
        return csv.toBytes();
    }

    private static long nz(Long value) {
        return value == null ? 0 : value;
    }
}
