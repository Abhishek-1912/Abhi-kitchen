package com.abhikitchen.reports.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sales are the totals of delivered orders, counted on the day the order was placed. Money received is counted
 * separately, from payments.
 */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ReportService {

    private static final Set<String> GROUPS = Set.of("day", "week", "month");
    private static final String PLACED_ON = "(o.created_at AT TIME ZONE 'Asia/Kolkata')";
    private static final String IN_PERIOD = "o.created_at >= ? AND o.created_at < ?";
    private static final String ENDED_BADLY = "('CANCELLED', 'REJECTED', 'REFUND_PENDING', 'REFUNDED')";

    private final JdbcTemplate sql;

    ReportService(JdbcTemplate sql) {
        this.sql = sql;
    }

    public ReportViews.Dashboard dashboard() {
        LocalDate day = LocalDate.now(Period.ZONE);
        Period today = new Period(day, day);
        Map<String, Long> status = new LinkedHashMap<>();
        sql.query("SELECT status, count(*) AS n FROM orders GROUP BY status",
                rs -> {
                    status.put(rs.getString("status"), rs.getLong("n"));
                });
        long total = status.values().stream().mapToLong(Long::longValue).sum();
        long todays = sql.queryForObject("SELECT count(*) FROM orders o WHERE " + IN_PERIOD, Long.class,
                today.start(), today.end());
        BigDecimal sales = amount("SELECT sum(total) FROM orders WHERE status = 'DELIVERED'");
        BigDecimal todaySales = amount("SELECT sum(o.total) FROM orders o WHERE o.status = 'DELIVERED' AND "
                + IN_PERIOD, today.start(), today.end());
        BigDecimal online = amount("SELECT sum(amount) FROM payments "
                + "WHERE payment_method <> 'COD' AND status = 'CAPTURED'");
        BigDecimal cash = amount("SELECT sum(amount) FROM payments "
                + "WHERE payment_method = 'COD' AND cod_status IN ('COLLECTED', 'RECONCILED')");
        long partnersOnline = sql.queryForObject("SELECT count(*) FROM delivery_partners p "
                + "JOIN users u ON u.id = p.user_id WHERE p.availability_status = 'ONLINE' AND p.active "
                + "AND p.approval_status = 'APPROVED' AND u.deleted_at IS NULL", Long.class);
        return new ReportViews.Dashboard(total, todays, count(status, "PENDING_PAYMENT", "PLACED"),
                count(status, "ACCEPTED"), count(status, "PREPARING"), count(status, "DELIVERED"),
                count(status, "CANCELLED"), count(status, "REJECTED"), Money.format(sales), Money.format(todaySales),
                Money.format(online), Money.format(cash),
                new ReportViews.Delivery(count(status, "READY_FOR_PICKUP"), count(status, "DELIVERY_ASSIGNED"),
                        count(status, "PICKED_UP"), count(status, "OUT_FOR_DELIVERY"), partnersOnline));
    }

    public ReportViews.Sales sales(Period period, String groupBy) {
        if (!GROUPS.contains(groupBy)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_GROUP", "Group by day, week or month");
        }
        // groupBy is one of the three constants above, so it is safe inside the statement.
        List<ReportViews.SalesRow> rows = sql.query("SELECT date_trunc('" + groupBy + "', " + PLACED_ON
                        + ")::date AS starting, count(*) AS n, sum(o.total) AS total, sum(o.subtotal) AS subtotal, "
                        + "sum(o.discount) AS discount, sum(o.tax) AS tax, sum(o.delivery_fee) AS fee "
                        + "FROM orders o WHERE o.status = 'DELIVERED' AND " + IN_PERIOD + " GROUP BY 1 ORDER BY 1",
                (rs, i) -> new ReportViews.SalesRow(rs.getObject("starting", LocalDate.class), rs.getLong("n"),
                        Money.format(rs.getBigDecimal("total")), Money.format(rs.getBigDecimal("subtotal")),
                        Money.format(rs.getBigDecimal("discount")), Money.format(rs.getBigDecimal("tax")),
                        Money.format(rs.getBigDecimal("fee"))),
                period.start(), period.end());
        BigDecimal total = rows.stream().map(r -> new BigDecimal(r.sales())).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReportViews.Sales(period.from(), period.to(), groupBy,
                rows.stream().mapToLong(ReportViews.SalesRow::orders).sum(), Money.format(total), rows);
    }

    /** Dishes by portions delivered. Revenue is before order-level discounts, tax and delivery. */
    public List<ReportViews.PopularItem> popularItems(Period period) {
        return sql.query("SELECT i.food_item_id AS id, max(i.item_name) AS name, sum(i.quantity) AS portions, "
                        + "sum(i.unit_price * i.quantity) AS revenue FROM order_items i "
                        + "JOIN orders o ON o.id = i.order_id WHERE o.status = 'DELIVERED' AND " + IN_PERIOD
                        + " GROUP BY i.food_item_id ORDER BY portions DESC, revenue DESC, name LIMIT 50",
                (rs, i) -> new ReportViews.PopularItem(rs.getObject("id", UUID.class), rs.getString("name"),
                        rs.getLong("portions"), Money.format(rs.getBigDecimal("revenue"))),
                period.start(), period.end());
    }

    public ReportViews.Orders orders(Period period) {
        Map<String, Long> status = new LinkedHashMap<>();
        sql.query("SELECT o.status, count(*) AS n FROM orders o WHERE " + IN_PERIOD
                        + " GROUP BY o.status ORDER BY o.status",
                rs -> {
                    status.put(rs.getString("status"), rs.getLong("n"));
                }, period.start(), period.end());
        long total = status.values().stream().mapToLong(Long::longValue).sum();
        long ended = sql.queryForObject("SELECT count(*) FROM orders o WHERE o.status IN " + ENDED_BADLY + " AND "
                + IN_PERIOD, Long.class, period.start(), period.end());
        List<ReportViews.DayCount> days = sql.query("SELECT " + PLACED_ON + "::date AS day, count(*) AS n "
                        + "FROM orders o WHERE " + IN_PERIOD + " GROUP BY 1 ORDER BY 1",
                (rs, i) -> new ReportViews.DayCount(rs.getObject("day", LocalDate.class), rs.getLong("n")),
                period.start(), period.end());
        double rate = total == 0 ? 0 : Math.round(ended * 1000.0 / total) / 10.0;
        return new ReportViews.Orders(period.from(), period.to(), total, count(status, "DELIVERED"), ended, rate,
                status, days);
    }

    /** Payments belonging to orders placed in the period. */
    public ReportViews.Payments payments(Period period) {
        List<ReportViews.MethodTotal> methods = sql.query("SELECT p.payment_method AS method, count(*) AS n, "
                        + "sum(p.amount) FILTER (WHERE p.cod_status IN ('COLLECTED', 'RECONCILED') "
                        + "  OR (p.payment_method <> 'COD' AND p.status = 'CAPTURED')) AS collected, "
                        + "sum(p.amount) FILTER (WHERE p.status IN ('INITIATED', 'AUTHORIZED')) AS due, "
                        + "sum(p.amount) FILTER (WHERE p.cod_status = 'COLLECTED') AS unreconciled "
                        + "FROM payments p JOIN orders o ON o.id = p.order_id WHERE " + IN_PERIOD
                        + " GROUP BY p.payment_method ORDER BY p.payment_method",
                (rs, i) -> new ReportViews.MethodTotal(rs.getString("method"), rs.getLong("n"),
                        money(rs.getBigDecimal("collected")), money(rs.getBigDecimal("due")),
                        money(rs.getBigDecimal("unreconciled"))),
                period.start(), period.end());
        BigDecimal refunded = amount("SELECT sum(r.refund_amount) FROM refunds r "
                + "JOIN payments p ON p.id = r.payment_id JOIN orders o ON o.id = p.order_id "
                + "WHERE r.status = 'COMPLETED' AND " + IN_PERIOD, period.start(), period.end());
        return new ReportViews.Payments(period.from(), period.to(), methods, Money.format(refunded));
    }

    /** Own delivery partners, by deliveries offered in the period. */
    public List<ReportViews.Partner> delivery(Period period) {
        return sql.query("SELECT p.id, u.name, count(*) AS offered, "
                        + "count(*) FILTER (WHERE a.status = 'DELIVERED') AS delivered, "
                        + "count(*) FILTER (WHERE a.status = 'REJECTED') AS declined, "
                        + "count(*) FILTER (WHERE a.status = 'FAILED') AS failed, "
                        + "count(*) FILTER (WHERE a.status = 'CANCELLED') AS cancelled, "
                        + "avg(extract(epoch FROM a.delivered_at - a.picked_up_at) / 60) "
                        + "  FILTER (WHERE a.status = 'DELIVERED') AS minutes, "
                        + "sum(a.partner_earning) FILTER (WHERE a.status = 'DELIVERED') AS earnings "
                        + "FROM delivery_assignments a JOIN delivery_partners p ON p.id = a.partner_id "
                        + "JOIN users u ON u.id = p.user_id WHERE a.created_at >= ? AND a.created_at < ? "
                        + "GROUP BY p.id, u.name ORDER BY delivered DESC, u.name, p.id",
                (rs, i) -> {
                    BigDecimal minutes = rs.getBigDecimal("minutes");
                    return new ReportViews.Partner(rs.getObject("id", UUID.class), rs.getString("name"),
                            rs.getLong("offered"), rs.getLong("delivered"), rs.getLong("declined"),
                            rs.getLong("failed"), rs.getLong("cancelled"),
                            minutes == null ? null : Math.round(minutes.doubleValue()),
                            money(rs.getBigDecimal("earnings")));
                },
                period.start(), period.end());
    }

    private BigDecimal amount(String query, Object... arguments) {
        BigDecimal sum = sql.queryForObject(query, BigDecimal.class, arguments);
        return sum == null ? BigDecimal.ZERO : sum;
    }

    private static String money(BigDecimal sum) {
        return Money.format(sum == null ? BigDecimal.ZERO : sum);
    }

    private static long count(Map<String, Long> byStatus, String... statuses) {
        long sum = 0;
        for (String s : statuses) {
            sum += byStatus.getOrDefault(s, 0L);
        }
        return sum;
    }
}
