package com.tradingbot.controller;

import com.tradingbot.service.PerformanceReportService;
import com.tradingbot.service.PortfolioService;
import com.tradingbot.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportsController {
    private final PerformanceReportService performanceReportService;
    private final OrderService orderService;
    private final PortfolioService portfolioService;

    public ReportsController(PerformanceReportService performanceReportService,
                             OrderService orderService,
                             PortfolioService portfolioService) {
        this.performanceReportService = performanceReportService;
        this.orderService = orderService;
        this.portfolioService = portfolioService;
    }

    @GetMapping("/performance")
    public Map<String, Object> performance() {
        orderService.markToMarketAll();
        double mv = orderService.positionsMarketValue();
        double u = orderService.unrealizedSum();
        Map<String, Object> live = portfolioService.snapshot(mv, u);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("liveLedger", live);
        out.put("lastBacktest", performanceReportService.buildFromLastBacktest());
        return out;
    }
}
