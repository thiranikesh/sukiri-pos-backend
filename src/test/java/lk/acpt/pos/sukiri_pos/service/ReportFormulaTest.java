package lk.acpt.pos.sukiri_pos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import lk.acpt.pos.sukiri_pos.dto.report.ReportSummary;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.OrderFigures;
import lk.acpt.pos.sukiri_pos.service.impl.ReportServiceImpl;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.DateRange;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.Period;

/** Report formulas (spec §6.3, acceptance scenario 6) and rolling periods (§4.10.1). */
class ReportFormulaTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

    private static OrderFigures order(String net, String discounts, String service, String tax, String cogs) {
        BigDecimal total = new BigDecimal(net).add(new BigDecimal(service)).add(new BigDecimal(tax));
        return new OrderFigures(1L, OrderType.DINE_IN, LocalDateTime.of(2026, 12, 12, 13, 0), new BigDecimal(net),
                new BigDecimal(discounts), new BigDecimal(service), BigDecimal.ZERO, new BigDecimal(tax), total,
                new BigDecimal(cogs));
    }

    @Test
    void profitAndMarginOnNetSales() {
        ReportSummary s = ReportServiceImpl.summarize(List.of(
                order("60000", "1000", "6000", "11880", "33000"),
                order("40000", "500", "0", "7200", "22000")));

        assertThat(s.orders()).isEqualTo(2);
        assertThat(s.netSales()).isEqualByComparingTo("100000.00");
        assertThat(s.discounts()).isEqualByComparingTo("1500.00");
        assertThat(s.grossSales()).isEqualByComparingTo("101500.00");
        assertThat(s.cogs()).isEqualByComparingTo("55000.00");
        assertThat(s.grossProfit()).isEqualByComparingTo("45000.00");
        assertThat(s.marginPercent()).isEqualByComparingTo("45.00");
        assertThat(s.serviceCharge()).isEqualByComparingTo("6000.00");
        assertThat(s.taxCollected()).isEqualByComparingTo("19080.00");
        assertThat(s.totalCollected()).isEqualByComparingTo("125080.00");
        assertThat(s.averageOrderValue()).isEqualByComparingTo("50000.00");
    }

    @Test
    void emptyPeriodHasNoMargin() {
        ReportSummary s = ReportServiceImpl.summarize(List.of());
        assertThat(s.orders()).isZero();
        assertThat(s.netSales()).isEqualByComparingTo("0");
        assertThat(s.marginPercent()).isNull();
        assertThat(s.averageOrderValue()).isEqualByComparingTo("0");
    }

    @Test
    void rollingPeriodsAndPreviousPeriod() {
        DateRange daily = DateRangeUtil.resolve(Period.DAILY, null, null, null, TODAY);
        assertThat(daily).isEqualTo(new DateRange(TODAY, TODAY));
        assertThat(daily.start()).isEqualTo(TODAY.atStartOfDay());
        assertThat(daily.end()).isEqualTo(TODAY.plusDays(1).atStartOfDay());
        assertThat(daily.previous()).isEqualTo(new DateRange(TODAY.minusDays(1), TODAY.minusDays(1)));

        DateRange weekly = DateRangeUtil.resolve(Period.WEEKLY, null, null, null, TODAY);
        assertThat(weekly).isEqualTo(new DateRange(LocalDate.of(2026, 12, 6), TODAY));
        assertThat(weekly.days()).isEqualTo(7);
        assertThat(weekly.previous()).isEqualTo(new DateRange(LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 5)));

        DateRange monthly = DateRangeUtil.resolve(Period.MONTHLY, LocalDate.of(2026, 3, 1), null, null, TODAY);
        assertThat(monthly).isEqualTo(new DateRange(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 3, 1)));
        assertThat(monthly.days()).isEqualTo(30);
    }

    @Test
    void customPeriodIsValidated() {
        assertThat(DateRangeUtil.resolve(null, null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), TODAY)
                .days()).isEqualTo(31);
        assertThatThrownBy(() -> DateRangeUtil.resolve(Period.CUSTOM, null, null, TODAY, TODAY))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> DateRangeUtil.resolve(Period.CUSTOM, null, TODAY, TODAY.minusDays(1), TODAY))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> DateRangeUtil.resolve(Period.CUSTOM, null, TODAY.minusDays(400), TODAY, TODAY))
                .isInstanceOf(BadRequestException.class);
    }
}
