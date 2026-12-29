package com.bookmyshow.controller;

import com.bookmyshow.dto.SalesReport;
import com.bookmyshow.service.SalesReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final SalesReportService sales;

    public AdminController(SalesReportService sales) {
        this.sales = sales;
    }

    /** Both days are included, for example /admin/sales?from=2026-12-01&to=2026-12-31 */
    @GetMapping("/sales")
    public SalesReport sales(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return sales.report(from, to);
    }
}
