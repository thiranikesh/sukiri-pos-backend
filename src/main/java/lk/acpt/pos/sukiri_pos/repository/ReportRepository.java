package lk.acpt.pos.sukiri_pos.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.DiscountLine;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.ItemTotal;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.OrderFigures;
import lk.acpt.pos.sukiri_pos.repository.projection.ReportRows.PaymentTotal;

/**
 * Read-only aggregate queries for reports (spec §6.3). Only PAID orders count, by their paidAt
 * time in [start, end).
 */
public interface ReportRepository extends Repository<Order, Long> {

    @Query("""
            select new lk.acpt.pos.sukiri_pos.repository.projection.ReportRows$OrderFigures(
                o.id, o.orderType, o.paidAt, o.subtotal, o.discountTotal, o.serviceCharge, o.deliveryFee,
                o.taxAmount, o.grandTotal,
                coalesce((select sum(l.unitCost * l.quantity) from OrderLine l where l.order = o), 0))
            from CustomerOrder o
            where o.status = lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus.PAID
              and o.paidAt >= :start and o.paidAt < :end
            order by o.paidAt
            """)
    List<OrderFigures> orderFigures(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select new lk.acpt.pos.sukiri_pos.repository.projection.ReportRows$PaymentTotal(
                p.method, count(p), sum(p.amount))
            from Payment p join p.order o
            where o.status = lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus.PAID
              and o.paidAt >= :start and o.paidAt < :end
            group by p.method
            """)
    List<PaymentTotal> paymentTotals(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select new lk.acpt.pos.sukiri_pos.repository.projection.ReportRows$ItemTotal(
                i.id, i.code, i.name, c.name, sum(l.quantity), sum(l.lineSubtotal), sum(l.discountAmount),
                sum(l.lineTotal), sum(l.unitCost * l.quantity))
            from OrderLine l join l.order o join l.item i join i.category c
            where o.status = lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus.PAID
              and o.paidAt >= :start and o.paidAt < :end
            group by i.id, i.code, i.name, c.name
            order by sum(l.quantity) desc, i.name
            """)
    List<ItemTotal> itemTotals(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select new lk.acpt.pos.sukiri_pos.repository.projection.ReportRows$DiscountLine(
                o.billNo, o.paidAt, l.itemName, l.quantity, l.discountType, l.discountValue, l.discountAmount,
                l.discountReason, u.fullName)
            from OrderLine l join l.order o left join l.discountBy u
            where o.status = lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus.PAID
              and o.paidAt >= :start and o.paidAt < :end
              and l.discountAmount > 0
            order by o.paidAt desc, l.id
            """)
    List<DiscountLine> discountLines(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
