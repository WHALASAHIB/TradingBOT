package com.tradingbot.catalog;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class StrategyCatalogService {

    private final List<CatalogStrategy> all = List.of(
            new CatalogStrategy(
                    "mean-reversion-rsi",
                    "Mean Reversion RSI Edge",
                    "QuantLab",
                    "RSI extremes + band filter; sized for range regimes.",
                    "Designed for choppy tape: enters against short-term RSI spikes, exits on mean reversion to VWAP proxy. Works best when realized vol is moderate.",
                    List.of("Mean reversion", "RSI", "Equities"),
                    0,
                    6.2,
                    1.35,
                    0.56,
                    85,
                    "SAFE",
                    26,
                    74,
                    6
            ),
            new CatalogStrategy(
                    "orb-momentum",
                    "Opening Range Breakout",
                    "ORB Systems",
                    "First-hour range break with volume confirmation.",
                    "Classic ORB: defines the opening range, trades the breakout with a time stop. Higher activity in earnings season (simulated).",
                    List.of("Momentum", "ORB", "Intraday"),
                    0,
                    11.4,
                    1.12,
                    0.51,
                    140,
                    "AGGRESSIVE",
                    38,
                    62,
                    18
            ),
            new CatalogStrategy(
                    "pairs-stat-arb",
                    "Pairs Stat-Arb Lite",
                    "Northbridge",
                    "Sector-neutral spreads with z-score gates.",
                    "Beta-neutral pairs on highly correlated names; entries on z-score stretch, exits on half-life decay (simulated backtest only).",
                    List.of("Stat-arb", "Pairs", "Market-neutral"),
                    0,
                    4.8,
                    1.62,
                    0.59,
                    220,
                    "PASSIVE",
                    32,
                    68,
                    10
            ),
            new CatalogStrategy(
                    "trend-sma-rider",
                    "Trend SMA Rider",
                    "Atlas Quant",
                    "Dual SMA trend filter with pullback entries.",
                    "Trades in direction of 50/200 structure; pullbacks to faster MA for entry, trailing stop for exit.",
                    List.of("Trend", "SMA", "Swing"),
                    0,
                    9.1,
                    1.08,
                    0.48,
                    55,
                    "PASSIVE",
                    30,
                    70,
                    12
            ),
            new CatalogStrategy(
                    "volatility-crush",
                    "Volatility Crush Harvest",
                    "ThetaDesk",
                    "Short-vol style simulation with tight risk caps.",
                    "Targets post-event vol decay; uses strict daily loss and small size (simulated — not options execution).",
                    List.of("Volatility", "Theta", "Defensive"),
                    0,
                    5.5,
                    1.45,
                    0.61,
                    40,
                    "SAFE",
                    28,
                    72,
                    5
            ),
            new CatalogStrategy(
                    "quantile-band-swing",
                    "Quantile Band Swing",
                    "Kite Research",
                    "Rolling quantile bands for swing entries.",
                    "Higher-frequency swing model using rolling quantiles; charges a small monthly fee in this demo catalog.",
                    List.of("Quant", "Swing", "Paid"),
                    29,
                    13.2,
                    0.98,
                    0.52,
                    95,
                    "AGGRESSIVE",
                    35,
                    65,
                    15
            ),
            new CatalogStrategy(
                    "ml-factor-blend",
                    "ML Factor Blend Pro",
                    "SignalForge",
                    "Multi-factor ranking with ML overlay (simulated).",
                    "Blends momentum, value, and quality factors with a lightweight ML ranker; wider risk budget and paid tier.",
                    List.of("ML", "Multi-factor", "Paid"),
                    79,
                    16.8,
                    1.22,
                    0.54,
                    72,
                    "AGGRESSIVE",
                    36,
                    64,
                    22
            ),
            new CatalogStrategy(
                    "crypto-trend-lite",
                    "Crypto Trend Lite",
                    "Nova Digital",
                    "Trend follow tuned for higher-beta paths (sim).",
                    "Looser RSI gates and larger demo size for high-beta simulation paths.",
                    List.of("Crypto", "Trend", "Paid"),
                    19,
                    22.1,
                    0.88,
                    0.47,
                    200,
                    "AGGRESSIVE",
                    42,
                    58,
                    25
            )
    );

    public List<CatalogStrategy> listAll() {
        return all;
    }

    public Optional<CatalogStrategy> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String key = id.trim().toLowerCase(Locale.ROOT);
        return all.stream().filter(s -> s.id().equalsIgnoreCase(key)).findFirst();
    }

    public CatalogStrategy require(String id) {
        return find(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown strategy: " + id));
    }

    public List<CatalogStrategy> search(String q, Double pmax) {
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        double maxPrice = pmax == null ? Double.POSITIVE_INFINITY : Math.max(0, pmax);
        return all.stream()
                .filter(s -> s.monthlyPrice() <= maxPrice + 1e-9)
                .filter(s -> needle.isEmpty()
                        || s.name().toLowerCase(Locale.ROOT).contains(needle)
                        || s.author().toLowerCase(Locale.ROOT).contains(needle)
                        || s.tags().stream().anyMatch(t -> t.toLowerCase(Locale.ROOT).contains(needle)))
                .collect(Collectors.toList());
    }

    public Map<String, Object> summarize(CatalogStrategy s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.id());
        m.put("name", s.name());
        m.put("author", s.author());
        m.put("summary", s.summary());
        m.put("tags", s.tags());
        m.put("monthlyPrice", s.monthlyPrice());
        m.put("maxDrawdownPct", s.maxDrawdownPct());
        m.put("sharpe", s.sharpe());
        m.put("winRate", s.winRate());
        m.put("tradesPerYear", s.tradesPerYear());
        return m;
    }

    public Map<String, Object> fullDetail(String id) {
        CatalogStrategy s = require(id);
        Map<String, Object> m = new LinkedHashMap<>(summarize(s));
        m.put("description", s.description());
        m.put("baseRiskPreset", s.baseRiskPreset());
        m.put("rsiOversold", s.rsiOversold());
        m.put("rsiOverbought", s.rsiOverbought());
        m.put("defaultAutoQty", s.defaultAutoQty());
        m.put("performance", Map.of(
                "week", equityCurve(s, Timeframe.WEEK),
                "month", equityCurve(s, Timeframe.MONTH),
                "year", equityCurve(s, Timeframe.YEAR)
        ));
        return m;
    }

    private Map<String, Object> equityCurve(CatalogStrategy s, Timeframe tf) {
        int steps = switch (tf) {
            case WEEK -> 7;
            case MONTH -> 30;
            case YEAR -> 52;
        };
        Random rnd = new Random(s.id().hashCode() * 31 + tf.ordinal());
        List<Map<String, Object>> points = new ArrayList<>();
        double v = 100.0;
        points.add(point(0, v));
        double drift = 0.00015 * s.sharpe();
        double noise = 0.0045 / Math.sqrt(Math.max(s.sharpe(), 0.4));
        for (int i = 1; i <= steps; i++) {
            v *= 1.0 + drift + rnd.nextGaussian() * noise;
            v = Math.max(70, Math.min(160, v));
            points.add(point(i, round2(v)));
        }
        double retPct = round2((v - 100.0) / 100.0 * 100.0);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("returnPct", retPct);
        out.put("points", points);
        return out;
    }

    private static Map<String, Object> point(int t, double equity) {
        return Map.of("t", t, "equity", equity);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public enum Timeframe {
        WEEK,
        MONTH,
        YEAR
    }
}
