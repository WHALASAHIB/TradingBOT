package com.tradingbot.service;

import com.tradingbot.model.Signal;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalysisService {
    private Signal latest = new Signal("HOLD", 0, 0, 0, 50);

    public Signal analyze(List<Map<String, Object>> ohlc) {
        return analyze(ohlc, 50, 200, 14, 30, 70);
    }

    public Signal analyze(List<Map<String, Object>> ohlc, int shortSma, int longSma, int rsiPeriod, double oversold, double overbought) {
        List<Double> closes = closes(ohlc);
        if (closes.size() < longSma + 1) {
            latest = new Signal("HOLD", 5, 0, 0, 50);
            return latest;
        }

        double smaShort = sma(closes, shortSma);
        double smaLong = sma(closes, longSma);
        double prevShort = sma(closes.subList(0, closes.size() - 1), shortSma);
        double prevLong = sma(closes.subList(0, closes.size() - 1), longSma);
        double rsi = rsi(closes, rsiPeriod);

        String action = "HOLD";
        boolean bullishCross = prevShort <= prevLong && smaShort > smaLong;
        boolean bearishCross = prevShort >= prevLong && smaShort < smaLong;

        if (bullishCross && rsi < oversold) {
            action = "BUY";
        } else if (bearishCross && rsi > overbought) {
            action = "SELL";
        }

        double confidence = Math.min(100, Math.abs(smaShort - smaLong) * 10 + Math.abs(50 - rsi));
        latest = new Signal(action, round(confidence), round(smaShort), round(smaLong), round(rsi));
        return latest;
    }

    /**
     * Rich indicator pack for dashboards / WebSocket (uses same closes as live signal path).
     */
    public Map<String, Object> indicatorSnapshot(List<Map<String, Object>> ohlc) {
        List<Double> closes = closes(ohlc);
        Map<String, Object> m = new LinkedHashMap<>();
        if (closes.size() < 210) {
            m.put("sma50", 0);
            m.put("sma200", 0);
            m.put("rsi14", 50);
            m.put("macdLine", 0);
            m.put("macdSignal", 0);
            m.put("macdHist", 0);
            m.put("bbUpper", 0);
            m.put("bbMiddle", 0);
            m.put("bbLower", 0);
            m.put("volume", 0);
            m.put("volumeMa20", 0);
            m.put("volumeRatio", 1);
            m.put("note", "Insufficient lookback");
            return m;
        }
        double rsi14 = rsi(closes, 14);
        double[] macd = macd(closes, 12, 26, 9);
        double[] bb = bollinger(closes, 20, 2.0);
        double[] vol = volumeVsMa(ohlc, 20);

        m.put("sma50", round(sma(closes, 50)));
        m.put("sma200", round(sma(closes, 200)));
        m.put("rsi14", round(rsi14));
        m.put("macdLine", round(macd[0]));
        m.put("macdSignal", round(macd[1]));
        m.put("macdHist", round(macd[2]));
        m.put("bbUpper", round(bb[0]));
        m.put("bbMiddle", round(bb[1]));
        m.put("bbLower", round(bb[2]));
        m.put("volume", vol[0]);
        m.put("volumeMa20", round(vol[1]));
        m.put("volumeRatio", round(vol[2]));
        m.put("note", "ok");
        return m;
    }

    public Signal latestSignal() {
        return latest;
    }

    private List<Double> closes(List<Map<String, Object>> ohlc) {
        List<Double> out = new ArrayList<>();
        for (Map<String, Object> c : ohlc) {
            out.add(((Number) c.get("close")).doubleValue());
        }
        return out;
    }

    private double sma(List<Double> values, int n) {
        double s = 0;
        for (int i = values.size() - n; i < values.size(); i++) {
            s += values.get(i);
        }
        return s / n;
    }

    private double emaLast(List<Double> values, int span) {
        if (values.size() < span) {
            return values.get(values.size() - 1);
        }
        double k = 2.0 / (span + 1);
        double ema = sma(values.subList(0, span), span);
        for (int i = span; i < values.size(); i++) {
            ema = values.get(i) * k + ema * (1 - k);
        }
        return ema;
    }

    private double emaLastFromSeries(List<Double> series, int span) {
        if (series.size() < span) {
            return series.get(series.size() - 1);
        }
        double k = 2.0 / (span + 1);
        double ema = simpleAvg(series.subList(0, span));
        for (int i = span; i < series.size(); i++) {
            ema = series.get(i) * k + ema * (1 - k);
        }
        return ema;
    }

    private double simpleAvg(List<Double> slice) {
        double s = 0;
        for (double v : slice) {
            s += v;
        }
        return s / slice.size();
    }

    /** MACD line, signal, histogram at last bar. */
    private double[] macd(List<Double> closes, int fast, int slow, int signalLen) {
        if (closes.size() < slow + signalLen + 5) {
            return new double[]{0, 0, 0};
        }
        List<Double> macdSeries = new ArrayList<>();
        for (int i = slow; i < closes.size(); i++) {
            List<Double> sub = closes.subList(0, i + 1);
            double line = emaLast(sub, fast) - emaLast(sub, slow);
            macdSeries.add(line);
        }
        double line = macdSeries.get(macdSeries.size() - 1);
        double signal = emaLastFromSeries(macdSeries, signalLen);
        return new double[]{line, signal, line - signal};
    }

    private double[] bollinger(List<Double> closes, int n, double kMult) {
        if (closes.size() < n) {
            double p = closes.get(closes.size() - 1);
            return new double[]{p, p, p};
        }
        double mid = sma(closes, n);
        double var = 0;
        for (int i = closes.size() - n; i < closes.size(); i++) {
            double d = closes.get(i) - mid;
            var += d * d;
        }
        var /= n;
        double sd = Math.sqrt(var);
        return new double[]{mid + kMult * sd, mid, mid - kMult * sd};
    }

    /** last volume, MA(volume), ratio last/MA */
    private double[] volumeVsMa(List<Map<String, Object>> ohlc, int n) {
        List<Double> vols = new ArrayList<>();
        for (Map<String, Object> c : ohlc) {
            Object v = c.get("volume");
            vols.add(v == null ? 0 : ((Number) v).doubleValue());
        }
        if (vols.size() < n + 1) {
            double lv = vols.get(vols.size() - 1);
            return new double[]{lv, lv, 1.0};
        }
        double last = vols.get(vols.size() - 1);
        double ma = simpleAvg(vols.subList(vols.size() - n, vols.size()));
        double ratio = ma <= 0 ? 1 : last / ma;
        return new double[]{round(last), round(ma), ratio};
    }

    private double rsi(List<Double> values, int n) {
        double gain = 0;
        double loss = 0;
        for (int i = values.size() - n; i < values.size(); i++) {
            double d = values.get(i) - values.get(i - 1);
            if (d > 0) {
                gain += d;
            } else {
                loss -= d;
            }
        }
        if (loss == 0) {
            return 100;
        }
        double rs = (gain / n) / (loss / n);
        return 100 - (100 / (1 + rs));
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
