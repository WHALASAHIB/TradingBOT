package com.tradingbot.service;

import com.tradingbot.model.Candle;
import com.tradingbot.model.Signal;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnalysisService {
    private volatile Signal latestSignal = new Signal("HOLD", 0, 0, 0, 50, Instant.now());

    public Signal generateSignal(List<Candle> candles) {
        if (candles.size() < 50) {
            latestSignal = new Signal("HOLD", 10, 0, 0, 50, Instant.now());
            return latestSignal;
        }
        List<Double> closes = candles.stream().map(Candle::getClose).toList();
        double sma20 = sma(closes, 20);
        double sma50 = sma(closes, 50);
        double prevSma20 = sma(closes.subList(0, closes.size() - 1), 20);
        double prevSma50 = sma(closes.subList(0, closes.size() - 1), 50);
        double rsi = rsi(closes, 14);

        String action = "HOLD";
        boolean bullishCross = prevSma20 <= prevSma50 && sma20 > sma50;
        boolean bearishCross = prevSma20 >= prevSma50 && sma20 < sma50;
        if (bullishCross && rsi < 30) {
            action = "BUY";
        } else if (bearishCross && rsi > 70) {
            action = "SELL";
        }

        double confidence = Math.min(100, Math.abs(sma20 - sma50) * 10 + Math.abs(50 - rsi));
        latestSignal = new Signal(action, confidence, sma20, sma50, rsi, Instant.now());
        return latestSignal;
    }

    public Signal getLatestSignal() {
        return latestSignal;
    }

    private double sma(List<Double> values, int period) {
        if (values.size() < period) {
            return 0;
        }
        double sum = 0;
        for (int i = values.size() - period; i < values.size(); i++) {
            sum += values.get(i);
        }
        return sum / period;
    }

    private double rsi(List<Double> values, int period) {
        if (values.size() <= period) {
            return 50;
        }
        List<Double> gains = new ArrayList<>();
        List<Double> losses = new ArrayList<>();
        for (int i = values.size() - period; i < values.size(); i++) {
            double delta = values.get(i) - values.get(i - 1);
            gains.add(Math.max(0, delta));
            losses.add(Math.max(0, -delta));
        }
        double avgGain = gains.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double avgLoss = losses.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        if (avgLoss == 0) {
            return 100;
        }
        double rs = avgGain / avgLoss;
        return 100 - (100 / (1 + rs));
    }
}
