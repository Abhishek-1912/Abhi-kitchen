package com.abhikitchen.reports.api;

import com.abhikitchen.reports.service.Period;
import com.abhikitchen.reports.service.ReportService;
import com.abhikitchen.reports.service.ReportViews;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class ReportController {

    private final ReportService reports;

    ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/dashboard")
    ReportViews.Dashboard dashboard() {
        return reports.dashboard();
    }

    @GetMapping("/reports/sales")
    ReportViews.Sales sales(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "day") String groupBy) {
        return reports.sales(Period.of(from, to), groupBy);
    }

    @GetMapping("/reports/popular-items")
    List<ReportViews.PopularItem> popularItems(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.popularItems(Period.of(from, to));
    }

    @GetMapping("/reports/orders")
    ReportViews.Orders orders(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.orders(Period.of(from, to));
    }

    @GetMapping("/reports/payments")
    ReportViews.Payments payments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.payments(Period.of(from, to));
    }

    @GetMapping("/reports/delivery")
    List<ReportViews.Partner> delivery(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.delivery(Period.of(from, to));
    }
}
