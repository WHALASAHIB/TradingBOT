package com.tradingbot.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Small grid search over strategy parameters (same {@link AnalysisService#analyze} as live).
 */
@Service
public class BacktestOptimizerService {
    private final BacktestService backtestService;

    public BacktestOptimizerService(BacktestService backtestService) {
        this.backtestService = backtestService;
    }

    public Map<String, Object> optimizeGrid(String symbol, String interval) {
        record Row(int ss, int ls, int rp, double os, double ob, Map<String, Object> result) {}

        List<Row> rows = new ArrayList<>();
        int[] shortSm = {40, 50, 60};
        int[] longSm = {150, 180, 200};
        int[] rsiP = {10, 14};
        for (int ss : shortSm) {
            for (int ls : longSm) {
                if (ss >= ls) {
                    continue;
                }
                for (int rp : rsiP) {
                    for (double os : List.of(25.0, 30.0)) {
                        double ob = os == 25 ? 75 : 70;
                        Map<String, Object> r = backtestService.runWithParameters(symbol, interval, ss, ls, rp, os, ob);
                        rows.add(new Row(ss, ls, rp, os, ob, r));
                    }
                }
            }
        }

        rows.sort(Comparator.comparingDouble((Row r) -> ((Number) r.result.getOrDefault("sharpeRatio", 0)).doubleValue()).reversed());
        Row best = rows.isEmpty() ? null : rows.get(0);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("candidatesEvaluated", rows.size());
        if (best != null) {
            out.put("bestSharpe", best.result.get("sharpeRatio"));
            out.put("bestParams", Map.of(
                    "shortSma", best.ss,
                    "longSma", best.ls,
                    "rsiPeriod", best.rp,
                    "rsiOversold", best.os,
                    "rsiOverbought", best.ob
            ));
            out.put("bestSummary", Map.of(
                    "totalReturnPercent", best.result.get("totalReturnPercent"),
                    "maxDrawdown", best.result.get("maxDrawdown"),
                    "winRate", best.result.get("winRate"),
                    "profitFactor", best.result.get("profitFactor"),
                    "numTrades", best.result.get("numTrades")
            ));
        }
        List<Map<String, Object>> top = new ArrayList<>();
        for (int i = 0; i < Math.min(5, rows.size()); i++) {
            Row r = rows.get(i);
            top.add(Map.of(
                    "rank", i + 1,
                    "sharpeRatio", r.result.get("sharpeRatio"),
                    "params", Map.of("shortSma", r.ss, "longSma", r.ls, "rsiPeriod", r.rp, "rsiOversold", r.os, "rsiOverbought", r.ob)
            ));
        }
        out.put("top5", top);
        return out;
    }
}
