package lk.acpt.pos.sukiri_pos.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import lk.acpt.pos.sukiri_pos.exception.BadRequestException;

/**
 * Turns a report period into a date range (spec §4.10.1). All periods are rolling and end on
 * {@code date} (default today): DAILY = 1 day, WEEKLY = last 7 days, MONTHLY = last 30 days.
 * CUSTOM uses from/to (at most 366 days).
 */
public final class DateRangeUtil {

    public static final int MAX_CUSTOM_DAYS = 366;

    public enum Period {
        DAILY, WEEKLY, MONTHLY, CUSTOM
    }

    /** Inclusive dates; {@link #start()}/{@link #end()} give the half-open [start, end) time range. */
    public record DateRange(LocalDate from, LocalDate to) {

        public LocalDateTime start() {
            return from.atStartOfDay();
        }

        public LocalDateTime end() {
            return to.plusDays(1).atStartOfDay();
        }

        public long days() {
            return ChronoUnit.DAYS.between(from, to) + 1;
        }

        /** The period of the same length just before this one (spec RPT-03). */
        public DateRange previous() {
            return new DateRange(from.minusDays(days()), from.minusDays(1));
        }
    }

    private DateRangeUtil() {
    }

    public static DateRange resolve(Period period, LocalDate date, LocalDate from, LocalDate to, LocalDate today) {
        Period p = period == null ? (from != null || to != null ? Period.CUSTOM : Period.DAILY) : period;
        LocalDate end = date == null ? today : date;
        return switch (p) {
            case DAILY -> new DateRange(end, end);
            case WEEKLY -> new DateRange(end.minusDays(6), end);
            case MONTHLY -> new DateRange(end.minusDays(29), end);
            case CUSTOM -> custom(from, to);
        };
    }

    private static DateRange custom(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BadRequestException("Both 'from' and 'to' dates are required for a custom period");
        }
        if (from.isAfter(to)) {
            throw new BadRequestException("'From' date must not be after 'to' date");
        }
        DateRange range = new DateRange(from, to);
        if (range.days() > MAX_CUSTOM_DAYS) {
            throw new BadRequestException("A custom period can be at most " + MAX_CUSTOM_DAYS + " days");
        }
        return range;
    }
}
