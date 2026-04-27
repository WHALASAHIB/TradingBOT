package com.tradingbot.controller;

import com.tradingbot.service.AnalysisService;
import com.tradingbot.service.MarketDataService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/market")
public class MarketController {
    private final MarketDataService marketDataService;
    private final AnalysisService analysisService;

    public MarketController(MarketDataService marketDataService, AnalysisService analysisService) {
        this.marketDataService = marketDataService;
        this.analysisService = analysisService;
    }

    @GetMapping("/price")
    public Map<String, Object> price(@RequestParam(defaultValue = "AAPL") String symbol) {
        return marketDataService.getCurrentPrice(symbol.toUpperCase());
    }

    @GetMapping("/ohlc")
    public List<Map<String, Object>> ohlc(@RequestParam(defaultValue = "AAPL") String symbol,
                                          @RequestParam(defaultValue = "1D") String interval) {
        return marketDataService.getHistoricalOhlc(symbol.toUpperCase(), interval);
    }

    @PostMapping("/subscribe")
    public Map<String, Object> subscribe(@RequestBody Map<String, Object> req) {
        return marketDataService.subscribe(req);
    }

    @GetMapping("/subscriptions")
    public Map<String, Object> subscriptions() {
        return Map.of("symbols", marketDataService.getSubscribedSymbols());
    }

    @GetMapping("/indicators")
    public Map<String, Object> indicators(@RequestParam(defaultValue = "AAPL") String symbol,
                                          @RequestParam(defaultValue = "1D") String interval) {
        return analysisService.indicatorSnapshot(marketDataService.getHistoricalOhlc(symbol.toUpperCase(), interval));
    }

    /** Simulated movers, breadth, and index tiles driven by subscribed symbols + time-based wobble. */
    @GetMapping("/dashboard-tape")
    public Map<String, Object> dashboardTape() {
        return marketDataService.dashboardTape();
    }
}
