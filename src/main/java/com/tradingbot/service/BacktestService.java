package com.tradingbot.service;

import com.tradingbot.model.BacktestResult;
import com.tradingbot.model.Candle;
import com.tradingbot.model.Signal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class BacktestService {
    private static final Logger log = LoggerFactory.getLogger(BacktestService.class);
    private final AnalysisService analysisService;
    private volatile BacktestResult latest = new BacktestResult();

    public BacktestService(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    public BacktestResult runBacktest() {
        List<Candle> candles = loadHistoricalData();
        if (candles.isEmpty()) {
            candles = generateSampleData(100);
        }

        double cash = 100000;
        int shares = 0;
        double commissionPerShare = 0.005;
        double slippage = 0.001;
        List<Double> returns = new ArrayList<>();
        List<Double> equityCurve = new ArrayList<>();
        int wins = 0;
        int trades = 0;
        double previousEquity = cash;

        for (int i = 50; i < candles.size(); i++) {
            List<Candle> window = candles.subList(0, i + 1);
            Signal signal = analysisService.generateSignal(window);
            double price = candles.get(i).getClose();

            if ("BUY".equals(signal.getAction()) && shares == 0) {
                int qty = (int) (cash / (price * (1 + slippage)));
                if (qty > 0) {
                    double cost = qty * price * (1 + slippage) + qty * commissionPerShare;
                    cash -= cost;
                    shares += qty;
                    trades++;
                }
            } else if ("SELL".equals(signal.getAction()) && shares > 0) {
                double proceeds = shares * price * (1 - slippage) - shares * commissionPerShare;
                double pnl = proceeds - (shares * price);
                if (pnl > 0) {
                    wins++;
                }
                cash += proceeds;
                shares = 0;
                trades++;
            }

            double equity = cash + shares * price;
            equityCurve.add(equity);
            if (previousEquity != 0) {
                returns.add((equity - previousEquity) / previousEquity);
            }
            previousEquity = equity;
        }

        BacktestResult result = new BacktestResult();
        result.setTotalTrades(trades);
        result.setWinRatePct(trades == 0 ? 0 : (wins * 100.0 / trades));
        result.setTotalPnL(cash + shares * candles.get(candles.size() - 1).getClose() - 100000);
        result.setSharpeRatio(calcSharpe(returns));
        result.setMaxDrawdownPct(calcMaxDrawdown(equityCurve));
        latest = result;
        return result;
    }

    public BacktestResult getLatestResults() {
        return latest;
    }

    private List<Candle> loadHistoricalData() {
        try {
            ClassPathResource resource = new ClassPathResource("historical-data.csv");
            if (!resource.exists()) {
                return new ArrayList<>();
            }
            List<Candle> candles = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
                String line = reader.readLine();
                while ((line = reader.readLine()) != null) {
                    String[] p = line.split(",");
                    candles.add(new Candle(
                            Instant.parse(p[0]),
                            Double.parseDouble(p[1]),
                            Double.parseDouble(p[2]),
                            Double.parseDouble(p[3]),
                            Double.parseDouble(p[4]),
                            Long.parseLong(p[5])
                    ));
                }
            }
            return candles;
        } catch (Exception ex) {
            log.warn("Could not load CSV historical data: {}", ex.getMessage());
            return new ArrayList<>();
        }
    }

    private List<Candle> generateSampleData(int days) {
        List<Candle> candles = new ArrayList<>();
        Random random = new Random();
        double price = 180;
        for (int i = days; i >= 0; i--) {
            double drift = (random.nextDouble() - 0.5) * 4;
            double open = price;
            price = Math.max(1, price + drift);
            double close = price;
            double high = Math.max(open, close) + random.nextDouble();
            double low = Math.min(open, close) - random.nextDouble();
            candles.add(new Candle(Instant.now().minus(i, ChronoUnit.DAYS), open, high, low, close, 1_000_000L + i));
        }
        return candles;
    }

    private double calcSharpe(List<Double> returns) {
        if (returns.isEmpty()) {
            return 0;
        }
        double avg = returns.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = returns.stream().mapToDouble(r -> Math.pow(r - avg, 2)).average().orElse(0.0);
        double std = Math.sqrt(variance);
        if (std == 0) {
            return 0;
        }
        return (avg / std) * Math.sqrt(252);
    }

    private double calcMaxDrawdown(List<Double> equityCurve) {
        double peak = Double.MIN_VALUE;
        double maxDd = 0;
        for (double e : equityCurve) {
            peak = Math.max(peak, e);
            if (peak > 0) {
                maxDd = Math.max(maxDd, (peak - e) / peak);
            }
        }
        return maxDd * 100;
    }

    public Map<String, Object> toMap(BacktestResult result) {
        Map<String, Object> out = new HashMap<>();
        out.put("sharpeRatio", result.getSharpeRatio());
        out.put("maxDrawdownPct", result.getMaxDrawdownPct());
        out.put("winRatePct", result.getWinRatePct());
        out.put("totalPnL", result.getTotalPnL());
        out.put("totalTrades", result.getTotalTrades());
        return out;
    }
}
