package com.tradingbot.service;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BacktestService {
    private final MarketDataService marketDataService;
    private final AnalysisService analysisService;
    private final TradingStyleService tradingStyleService;
    private final RiskService riskService;
    private Map<String, Object> latest = new LinkedHashMap<>(baseEmpty());

    public BacktestService(MarketDataService marketDataService,
                           AnalysisService analysisService,
                           TradingStyleService tradingStyleService,
                           RiskService riskService) {
        this.marketDataService = marketDataService;
        this.analysisService = analysisService;
        this.tradingStyleService = tradingStyleService;
        this.riskService = riskService;
    }

    /** Same signal engine as live: SMA crossover + RSI gates from current trading style. */
    public Map<String, Object> run() {
        return run("AAPL", "1D");
    }

    public Map<String, Object> run(String symbol, String interval) {
        double riskPct = riskService.getParams().getRiskPerTradePercent();
        double maxPosPct = riskService.getParams().getMaxPositionPercent();
        double capPct = Math.min(riskPct, maxPosPct);
        latest = simulate(
                symbol,
                interval,
                50,
                200,
                14,
                tradingStyleService.getRsiOversold(),
                tradingStyleService.getRsiOverbought(),
                100_000,
                capPct
        );
        latest.put("symbol", symbol);
        latest.put("interval", interval);
        latest.put("rsiOversoldGate", tradingStyleService.getRsiOversold());
        latest.put("rsiOverboughtGate", tradingStyleService.getRsiOverbought());
        return latest;
    }

    /**
     * Parameterized replay (used by grid optimizer). Strategy logic is {@link AnalysisService#analyze}.
     */
    public Map<String, Object> runWithParameters(String symbol, String interval,
                                                 int shortSma, int longSma, int rsiPeriod,
                                                 double rsiOversold, double rsiOverbought) {
        double riskPct = riskService.getParams().getRiskPerTradePercent();
        double maxPosPct = riskService.getParams().getMaxPositionPercent();
        double capPct = Math.min(riskPct, maxPosPct);
        Map<String, Object> out = simulate(symbol, interval, shortSma, longSma, rsiPeriod, rsiOversold, rsiOverbought, 100_000, capPct);
        out.put("symbol", symbol);
        out.put("interval", interval);
        out.put("params", Map.of(
                "shortSma", shortSma,
                "longSma", longSma,
                "rsiPeriod", rsiPeriod,
                "rsiOversold", rsiOversold,
                "rsiOverbought", rsiOverbought
        ));
        return out;
    }

    private Map<String, Object> simulate(String symbol, String interval,
                                          int shortSma, int longSma, int rsiPeriod,
                                          double rsiOversold, double rsiOverbought,
                                          double startingCapital,
                                          double positionCapFraction) {
        List<Map<String, Object>> ohlc = marketDataService.getHistoricalOhlc(symbol.toUpperCase(), interval);
        double cash = startingCapital;
        int pos = 0;
        double entry = 0;
        int wins = 0;
        int closedTrades = 0;
        double slippagePct = 0.001;
        double commissionPerShare = 0.005;
        double grossProfit = 0;
        double grossLoss = 0;
        double bestTrade = Double.NEGATIVE_INFINITY;
        double worstTrade = Double.POSITIVE_INFINITY;

        List<Double> returns = new ArrayList<>();
        List<Double> equity = new ArrayList<>();
        List<Map<String, Object>> trades = new ArrayList<>();
        double prevEq = cash;

        int start = Math.max(longSma + 5, 200);
        for (int i = start; i < ohlc.size(); i++) {
            List<Map<String, Object>> window = ohlc.subList(0, i + 1);
            var signal = analysisService.analyze(window, shortSma, longSma, rsiPeriod, rsiOversold, rsiOverbought);
            double rawPrice = ((Number) ohlc.get(i).get("close")).doubleValue();

            if ("BUY".equals(signal.getAction()) && pos == 0) {
                int qty = Math.max(1, (int) (cash * positionCapFraction / rawPrice));
                double fill = rawPrice * (1 + slippagePct);
                double cost = qty * fill + qty * commissionPerShare;
                if (cost <= cash) {
                    cash -= cost;
                    pos = qty;
                    entry = fill;
                    trades.add(new LinkedHashMap<>(Map.of(
                            "time", ohlc.get(i).get("time"),
                            "side", "BUY",
                            "qty", qty,
                            "price", round(fill),
                            "commission", round(qty * commissionPerShare)
                    )));
                }
            }

            if ("SELL".equals(signal.getAction()) && pos > 0) {
                double fill = rawPrice * (1 - slippagePct);
                double proceeds = pos * fill - pos * commissionPerShare;
                double pnl = proceeds - (entry * pos);
                cash += proceeds;
                if (pnl > 0) {
                    wins++;
                    grossProfit += pnl;
                } else {
                    grossLoss += pnl;
                }
                bestTrade = Math.max(bestTrade, pnl);
                worstTrade = Math.min(worstTrade, pnl);
                closedTrades++;
                trades.add(new LinkedHashMap<>(Map.of(
                        "time", ohlc.get(i).get("time"),
                        "side", "SELL",
                        "qty", pos,
                        "price", round(fill),
                        "tradePnl", round(pnl),
                        "commission", round(pos * commissionPerShare)
                )));
                pos = 0;
            }

            double eq = cash + pos * rawPrice;
            equity.add(round(eq));
            returns.add((eq - prevEq) / Math.max(1, prevEq));
            prevEq = eq;
        }

        double finalEquity = equity.isEmpty() ? startingCapital : equity.get(equity.size() - 1);
        double totalPnl = finalEquity - startingCapital;
        double first = ((Number) ohlc.get(0).get("close")).doubleValue();
        double last = ((Number) ohlc.get(ohlc.size() - 1).get("close")).doubleValue();
        double buyAndHoldPnl = ((startingCapital / first) * last) - startingCapital;
        double totalReturnPct = startingCapital > 0 ? (totalPnl / startingCapital) * 100 : 0;
        double profitFactor = grossLoss == 0 ? (grossProfit > 0 ? 99 : 0) : grossProfit / Math.abs(grossLoss);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sharpeRatio", round(sharpe(returns)));
        out.put("maxDrawdown", round(maxDrawdown(equity)));
        out.put("winRate", closedTrades == 0 ? 0 : round((wins * 100.0) / closedTrades));
        out.put("totalPnL", round(totalPnl));
        out.put("totalReturnPercent", round(totalReturnPct));
        out.put("buyAndHoldPnL", round(buyAndHoldPnl));
        out.put("numTrades", trades.size());
        out.put("closedRoundTrips", closedTrades);
        out.put("profitFactor", round(profitFactor));
        out.put("grossProfit", round(grossProfit));
        out.put("grossLoss", round(grossLoss));
        out.put("bestTrade", bestTrade == Double.NEGATIVE_INFINITY ? 0 : round(bestTrade));
        out.put("worstTrade", worstTrade == Double.POSITIVE_INFINITY ? 0 : round(worstTrade));
        out.put("equityCurve", equity);
        out.put("trades", trades);
        return out;
    }

    public Map<String, Object> latest() {
        return latest;
    }

    public String latestAsCsv() {
        StringBuilder sb = new StringBuilder("metric,value\n");
        for (String k : new String[]{"sharpeRatio", "maxDrawdown", "winRate", "totalPnL", "totalReturnPercent",
                "buyAndHoldPnL", "numTrades", "closedRoundTrips", "profitFactor", "grossProfit", "grossLoss",
                "bestTrade", "worstTrade"}) {
            sb.append(k).append(",").append(latest.getOrDefault(k, "")).append("\n");
        }
        return sb.toString();
    }

    public String tradesAsCsv() {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> trades = (List<Map<String, Object>>) latest.getOrDefault("trades", List.of());
        StringBuilder sb = new StringBuilder("time,side,qty,price,tradePnl,commission\n");
        for (Map<String, Object> t : trades) {
            sb.append(t.getOrDefault("time", "")).append(",")
                    .append(t.getOrDefault("side", "")).append(",")
                    .append(t.getOrDefault("qty", "")).append(",")
                    .append(t.getOrDefault("price", "")).append(",")
                    .append(t.getOrDefault("tradePnl", "")).append(",")
                    .append(t.getOrDefault("commission", "")).append("\n");
        }
        return sb.toString();
    }

    private Map<String, Object> baseEmpty() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sharpeRatio", 0);
        m.put("maxDrawdown", 0);
        m.put("winRate", 0);
        m.put("totalPnL", 0);
        m.put("totalReturnPercent", 0);
        m.put("buyAndHoldPnL", 0);
        m.put("numTrades", 0);
        m.put("equityCurve", List.of());
        m.put("trades", List.of());
        return m;
    }

    private double sharpe(List<Double> returns) {
        double avg = returns.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double var = returns.stream().mapToDouble(r -> (r - avg) * (r - avg)).average().orElse(0);
        return var == 0 ? 0 : (avg / Math.sqrt(var)) * Math.sqrt(252);
    }

    private double maxDrawdown(List<Double> eq) {
        double peak = Double.MIN_VALUE;
        double dd = 0;
        for (double x : eq) {
            peak = Math.max(peak, x);
            if (peak > 0) {
                dd = Math.max(dd, (peak - x) / peak * 100);
            }
        }
        return dd;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
