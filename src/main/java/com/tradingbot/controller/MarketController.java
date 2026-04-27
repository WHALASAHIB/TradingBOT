package com.tradingbot.controller;

import com.tradingbot.model.Candle;
import com.tradingbot.service.MarketDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/market")
public class MarketController {
    private final MarketDataService marketDataService;

    public MarketController(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @GetMapping("/price")
    public Map<String, Object> currentPrice(@RequestParam(defaultValue = "AAPL") String symbol) {
        Map<String, Double> snapshot = marketDataService.getPriceSnapshot(symbol);
        return Map.of(
                "symbol", symbol,
                "bid", snapshot.get("bid"),
                "ask", snapshot.get("ask"),
                "last", snapshot.get("last"),
                "price", snapshot.get("mid")
        );
    }

    @GetMapping("/ohlc")
    public List<Candle> ohlc(@RequestParam(defaultValue = "AAPL") String symbol,
                             @RequestParam(defaultValue = "5m") String interval) {
        return marketDataService.getOhlc(symbol, interval);
    }
}
