package com.tradingbot.controller;

import com.tradingbot.model.BacktestResult;
import com.tradingbot.service.BacktestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/backtest")
public class BacktestController {
    private final BacktestService backtestService;

    public BacktestController(BacktestService backtestService) {
        this.backtestService = backtestService;
    }

    @GetMapping("/run")
    public Map<String, Object> runBacktest() {
        BacktestResult result = backtestService.runBacktest();
        return backtestService.toMap(result);
    }

    @GetMapping("/results")
    public Map<String, Object> latestResults() {
        return backtestService.toMap(backtestService.getLatestResults());
    }
}
