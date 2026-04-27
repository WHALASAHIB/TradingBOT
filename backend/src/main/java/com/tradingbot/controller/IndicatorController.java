package com.tradingbot.controller;

import com.tradingbot.service.AnalysisService;
import com.tradingbot.service.MarketDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/indicators")
public class IndicatorController {
    private final AnalysisService analysisService;
    private final MarketDataService marketDataService;

    public IndicatorController(AnalysisService analysisService, MarketDataService marketDataService) {
        this.analysisService = analysisService;
        this.marketDataService = marketDataService;
    }

    @GetMapping
    public Map<String, Object> snapshot(@RequestParam(defaultValue = "AAPL") String symbol,
                                        @RequestParam(defaultValue = "1D") String interval) {
        return analysisService.indicatorSnapshot(
                marketDataService.getHistoricalOhlc(symbol.toUpperCase(), interval));
    }
}
