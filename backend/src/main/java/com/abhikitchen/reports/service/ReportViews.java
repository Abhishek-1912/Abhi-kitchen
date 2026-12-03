package com.abhikitchen.reports.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Amounts are rupee strings with two decimals, as everywhere in the API. */
public final class ReportViews {

    public record Dashboard(long totalOrders, long todayOrders, long pendingOrders, long acceptedOrders,
            long preparingOrders, long completedOrders, long cancelledOrders, long rejectedOrders,
            String totalSales, String todaySales, String onlinePaid, String cashCollected, Delivery delivery) {
    }

    public record Delivery(long waitingForPartner, long assigned, long pickedUp, long onTheWay, long partnersOnline) {
    }

    public record Sales(LocalDate from, LocalDate to, String groupBy, long orders, String sales, List<SalesRow> rows) {
    }

    /** {@code starting} is the first day of the day, week or month. */
    public record SalesRow(LocalDate starting, long orders, String sales, String subtotal, String discount,
            String tax, String deliveryFee) {
    }

    public record PopularItem(UUID foodItemId, String name, long portions, String revenue) {
    }

    public record Orders(LocalDate from, LocalDate to, long orders, long delivered, long cancelledOrRejected,
            double cancellationRatePercent, Map<String, Long> byStatus, List<DayCount> byDay) {
    }

    public record DayCount(LocalDate day, long orders) {
    }

    public record Payments(LocalDate from, LocalDate to, List<MethodTotal> methods, String refunded) {
    }

    /** {@code awaitingReconciliation} is cash taken at the door that the admin has not yet confirmed. */
    public record MethodTotal(String method, long payments, String collected, String notYetCollected,
            String awaitingReconciliation) {
    }

    public record Partner(UUID partnerId, String name, long offered, long delivered, long declined, long failed,
            long cancelled, Long averageMinutesFromPickup, String earnings) {
    }

    private ReportViews() {
    }
}
