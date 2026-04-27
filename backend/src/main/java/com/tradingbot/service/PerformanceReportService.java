package com.tradingbot.service;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class PerformanceReportService {
    private final BacktestService backtestService;

    public PerformanceReportService(BacktestService backtestService) {
        this.backtestService = backtestService;
    }

    /** On-demand summary from last backtest run (replay metrics). Live ledger remains in /portfolio/summary. */
    public Map<String, Object> buildFromLastBacktest() {
        Map<String, Object> src = backtestService.latest();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("source", "last_backtest");
        m.put("totalReturnPercent", src.get("totalReturnPercent"));
        m.put("totalPnL", src.get("totalPnL"));
        m.put("sharpeRatio", src.get("sharpeRatio"));
        m.put("maxDrawdown", src.get("maxDrawdown"));
        m.put("winRate", src.get("winRate"));
        m.put("profitFactor", src.get("profitFactor"));
        m.put("numTrades", src.get("numTrades"));
        m.put("bestTrade", src.get("bestTrade"));
        m.put("worstTrade", src.get("worstTrade"));
        return m;
    }
}
