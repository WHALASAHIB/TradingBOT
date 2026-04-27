package com.tradingbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class MarketDataService {
    private static final Logger log = LoggerFactory.getLogger(MarketDataService.class);
    private final Random random = new Random();
    private final Map<String, Double> prices = new ConcurrentHashMap<>();
    private final Map<String, Double> dayOpen = new ConcurrentHashMap<>();
    private final Map<String, List<Map<String, Object>>> ohlcCache = new ConcurrentHashMap<>();
    private final Set<String> subscribedSymbols = Collections.newSetFromMap(new ConcurrentHashMap<>());
    /** Symbol the auto-trader and primary WS context follow (updated on subscribe). */
    private final AtomicReference<String> focusSymbol = new AtomicReference<>("AAPL");

    public MarketDataService() {
        subscribedSymbols.add("AAPL");
        initializeSymbol("AAPL", 185.0);
    }

    public synchronized Map<String, Object> getCurrentPrice() {
        return getCurrentPrice("AAPL");
    }

    public synchronized Map<String, Object> getCurrentPrice(String symbol) {
        return withRetry(() -> {
            ensureSymbol(symbol);
            simulateRateLimitPause();
            double current = prices.get(symbol);
            double move = (random.nextDouble() - 0.5) * 1.2;
            current = Math.max(10, current + move);
            prices.put(symbol, current);
            double bid = current - 0.03;
            double ask = current + 0.03;
            double changePct = ((current - dayOpen.get(symbol)) / dayOpen.get(symbol)) * 100.0;
            return Map.of(
                    "symbol", symbol,
                    "price", round(current),
                    "bid", round(bid),
                    "ask", round(ask),
                    "last", round(current),
                    "spread", round(ask - bid),
                    "changePercent", round(changePct)
            );
        });
    }

    /** Latest quote without advancing the random walk (for MTM / accounting). */
    public synchronized Map<String, Object> peekQuote(String symbol) {
        ensureSymbol(symbol);
        double current = prices.get(symbol);
        double bid = current - 0.03;
        double ask = current + 0.03;
        double changePct = ((current - dayOpen.get(symbol)) / dayOpen.get(symbol)) * 100.0;
        return Map.of(
                "symbol", symbol,
                "price", round(current),
                "bid", round(bid),
                "ask", round(ask),
                "last", round(current),
                "spread", round(ask - bid),
                "changePercent", round(changePct)
        );
    }

    public String getFocusSymbol() {
        return focusSymbol.get();
    }

    public synchronized List<Map<String, Object>> getHistoricalOhlc() {
        return getHistoricalOhlc("AAPL", "1D");
    }

    public synchronized List<Map<String, Object>> getHistoricalOhlc(String symbol, String interval) {
        return withRetry(() -> {
            ensureSymbol(symbol);
            simulateRateLimitPause();
            String normalized = normalizeInterval(interval);
            String cacheKey = symbol + ":" + normalized;
            if (!ohlcCache.containsKey(cacheKey)) {
                ohlcCache.put(cacheKey, generateHistoricalOhlc(symbol, normalized));
            }
            return ohlcCache.get(cacheKey);
        });
    }

    public synchronized Map<String, Object> subscribe(Map<String, Object> req) {
        String symbol = ((String) req.getOrDefault("symbol", "AAPL")).toUpperCase(Locale.ROOT);
        subscribedSymbols.add(symbol);
        ensureSymbol(symbol);
        focusSymbol.set(symbol);
        String interval = normalizeInterval((String) req.getOrDefault("interval", "1D"));
        return Map.of("symbol", symbol, "interval", interval, "subscribed", true, "subscriptions", subscribedSymbols);
    }

    public Set<String> getSubscribedSymbols() {
        return subscribedSymbols;
    }

    public double getEstimatedVolatilityPercent(String symbol) {
        List<Map<String, Object>> candles = getHistoricalOhlc(symbol, "1D");
        if (candles.size() < 10) {
            return 0;
        }
        List<Double> returns = new ArrayList<>();
        for (int i = 1; i < candles.size(); i++) {
            double prev = ((Number) candles.get(i - 1).get("close")).doubleValue();
            double cur = ((Number) candles.get(i).get("close")).doubleValue();
            returns.add((cur - prev) / Math.max(prev, 1));
        }
        double mean = returns.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = returns.stream().mapToDouble(r -> (r - mean) * (r - mean)).average().orElse(0);
        return Math.sqrt(variance);
    }

    private String normalizeInterval(String interval) {
        if (interval == null) {
            return "1D";
        }
        String key = interval.trim();
        if (key.length() >= 2 && Character.isDigit(key.charAt(0)) && Character.isLowerCase(key.charAt(key.length() - 1))) {
            // already normalized like "1m", "5m", "15m", "1h", "4h", "1mo"
            return key;
        }

        return switch (key.toUpperCase(Locale.ROOT)) {
            case "1M", "1MO", "1MONTH" -> "1mo";
            case "1MIN", "1MI", "1MINUTE" -> "1m";
            case "5M", "5MIN", "5MINUTE" -> "5m";
            case "15M", "15MIN", "15MINUTE" -> "15m";
            case "1H", "60M", "60MIN" -> "1h";
            case "4H", "240M", "240MIN" -> "4h";
            case "1D", "D" -> "1D";
            case "1W", "W" -> "1w";
            default -> "1D";
        };
    }

    private void initializeSymbol(String symbol, double initialPrice) {
        prices.put(symbol, initialPrice);
        dayOpen.put(symbol, initialPrice);
        ohlcCache.put(symbol + ":1D", generateHistoricalOhlc(symbol, "1D"));
    }

    private void ensureSymbol(String symbol) {
        if (!prices.containsKey(symbol)) {
            initializeSymbol(symbol, 100 + random.nextDouble() * 100);
        }
    }

    private List<Map<String, Object>> generateHistoricalOhlc(String symbol, String interval) {
        int points = switch (interval) {
            case "1m" -> 390;
            case "5m" -> 300;
            case "15m" -> 260;
            case "1h" -> 300;
            case "4h" -> 240;
            case "1w" -> 156;
            case "1mo" -> 120;
            default -> 100;
        };
        ChronoUnit unit = switch (interval) {
            case "1m" -> ChronoUnit.MINUTES;
            case "5m" -> ChronoUnit.MINUTES;
            case "15m" -> ChronoUnit.MINUTES;
            case "1h" -> ChronoUnit.HOURS;
            case "4h" -> ChronoUnit.HOURS;
            case "1w" -> ChronoUnit.WEEKS;
            case "1mo" -> ChronoUnit.DAYS;
            default -> ChronoUnit.DAYS;
        };
        int step = switch (interval) {
            case "5m" -> 5;
            case "15m" -> 15;
            case "4h" -> 4;
            case "1mo" -> 30;
            default -> 1;
        };

        List<Map<String, Object>> data = new ArrayList<>();
        double px = prices.get(symbol);
        for (int i = points; i >= 1; i--) {
            double open = px;
            px = Math.max(10, px + (random.nextDouble() - 0.45) * ("1D".equals(interval) ? 2.8 : 0.7));
            double close = px;
            double high = Math.max(open, close) + random.nextDouble() * ("1D".equals(interval) ? 1.5 : 0.3);
            double low = Math.min(open, close) - random.nextDouble() * ("1D".equals(interval) ? 1.5 : 0.3);
            data.add(Map.of(
                    "symbol", symbol,
                    "interval", interval,
                    "time", Instant.now().minus((long) i * step, unit).toString(),
                    "open", round(open),
                    "high", round(high),
                    "low", round(low),
                    "close", round(close),
                    "volume", 1_000_000 + random.nextInt(1_000_000)
            ));
        }
        return data;
    }

    private void simulateRateLimitPause() {
        if (random.nextInt(100) < 2) {
            try {
                Thread.sleep(120);
                log.warn("Simulated API rate-limit backoff applied.");
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private <T> T withRetry(SupplierWithException<T> action) {
        int attempts = 0;
        while (attempts < 3) {
            try {
                return action.get();
            } catch (Exception ex) {
                attempts++;
                if (attempts >= 3) {
                    throw new RuntimeException("Market data retrieval failed after retries", ex);
                }
                log.warn("Market data call failed (attempt {}), retrying: {}", attempts, ex.getMessage());
            }
        }
        throw new IllegalStateException("Unexpected retry loop exit");
    }

    /** Simulated movers + breadth from subscribed symbols (no external market feed). */
    public synchronized Map<String, Object> dashboardTape() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String sym : new TreeSet<>(subscribedSymbols)) {
            Map<String, Object> q = peekQuote(sym);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("symbol", sym);
            row.put("last", q.get("price"));
            row.put("changePercent", q.get("changePercent"));
            row.put("volume", 1_000_000 + random.nextInt(800_000));
            rows.add(row);
        }
        rows.sort((a, b) -> Double.compare(
                ((Number) b.get("changePercent")).doubleValue(),
                ((Number) a.get("changePercent")).doubleValue()));
        int n = rows.size();
        double advPct = n == 0 ? 50 : rows.stream().filter(r -> ((Number) r.get("changePercent")).doubleValue() >= 0).count() * 100.0 / n;
        List<Map<String, Object>> gainers = new ArrayList<>(rows.subList(0, Math.min(6, rows.size())));
        List<Map<String, Object>> asc = new ArrayList<>(rows);
        asc.sort(Comparator.comparingDouble(a -> ((Number) a.get("changePercent")).doubleValue()));
        List<Map<String, Object>> losers = new ArrayList<>(asc.subList(0, Math.min(6, asc.size())));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("gainers", gainers);
        out.put("losers", losers);
        out.put("advancingPct", round(advPct));
        out.put("decliningPct", round(100 - advPct));
        out.put("indices", syntheticIndices());
        out.put("generatedAt", Instant.now().toString());
        return out;
    }

    private List<Map<String, Object>> syntheticIndices() {
        double t = Instant.now().getEpochSecond() / 240.0;
        double w = Math.sin(t) * 0.45;
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(Map.of("label", "S&P 500", "ticker", "SPX", "changePct", round(w)));
        list.add(Map.of("label", "Nasdaq 100", "ticker", "NDX", "changePct", round(w - 0.12)));
        list.add(Map.of("label", "Gold", "ticker", "GC", "changePct", round(-w * 0.35)));
        return list;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @FunctionalInterface
    private interface SupplierWithException<T> {
        T get() throws Exception;
    }
}
