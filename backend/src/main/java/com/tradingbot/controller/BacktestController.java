package com.tradingbot.controller;

import com.tradingbot.service.BacktestOptimizerService;
import com.tradingbot.service.BacktestService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/backtest")
public class BacktestController {
    private final BacktestService backtestService;
    private final BacktestOptimizerService backtestOptimizerService;

    public BacktestController(BacktestService backtestService, BacktestOptimizerService backtestOptimizerService) {
        this.backtestService = backtestService;
        this.backtestOptimizerService = backtestOptimizerService;
    }

    @GetMapping("/run")
    public Map<String, Object> run(@RequestParam(defaultValue = "AAPL") String symbol,
                                    @RequestParam(defaultValue = "1D") String interval) {
        return backtestService.run(symbol, interval);
    }

    @GetMapping("/results")
    public Map<String, Object> results() {
        return backtestService.latest();
    }

    @GetMapping("/results.csv")
    public ResponseEntity<String> resultsCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=backtest-results.csv")
                .contentType(MediaType.TEXT_PLAIN)
                .body(backtestService.latestAsCsv());
    }

    @GetMapping("/trades.csv")
    public ResponseEntity<String> tradesCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=backtest-trades.csv")
                .contentType(MediaType.TEXT_PLAIN)
                .body(backtestService.tradesAsCsv());
    }

    @GetMapping("/export.json")
    public Map<String, Object> exportJson() {
        return backtestService.latest();
    }

    @PostMapping("/optimize")
    public Map<String, Object> optimize(@RequestBody(required = false) Map<String, String> body) {
        String symbol = body == null ? "AAPL" : body.getOrDefault("symbol", "AAPL");
        String interval = body == null ? "1D" : body.getOrDefault("interval", "1D");
        return backtestOptimizerService.optimizeGrid(symbol.toUpperCase(), interval);
    }
}
