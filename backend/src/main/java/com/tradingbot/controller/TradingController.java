package com.tradingbot.controller;

import com.tradingbot.model.Order;
import com.tradingbot.model.Signal;
import com.tradingbot.scheduler.TradingScheduler;
import com.tradingbot.service.AnalysisService;
import com.tradingbot.service.MarketDataService;
import com.tradingbot.service.OrderService;
import com.tradingbot.service.PortfolioService;
import com.tradingbot.service.RiskService;
import com.tradingbot.service.TradingStyleService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TradingController {
    private final AnalysisService analysisService;
    private final MarketDataService marketDataService;
    private final OrderService orderService;
    private final RiskService riskService;
    private final TradingScheduler tradingScheduler;
    private final PortfolioService portfolioService;
    private final TradingStyleService tradingStyleService;

    public TradingController(AnalysisService analysisService, MarketDataService marketDataService, OrderService orderService, RiskService riskService, TradingScheduler tradingScheduler, PortfolioService portfolioService, TradingStyleService tradingStyleService) {
        this.analysisService = analysisService;
        this.marketDataService = marketDataService;
        this.orderService = orderService;
        this.riskService = riskService;
        this.tradingScheduler = tradingScheduler;
        this.portfolioService = portfolioService;
        this.tradingStyleService = tradingStyleService;
    }

    @GetMapping("/signal/latest")
    public Signal latestSignal(@RequestParam(defaultValue = "AAPL") String symbol,
                               @RequestParam(defaultValue = "1D") String interval) {
        return analysisService.analyze(
                marketDataService.getHistoricalOhlc(symbol.toUpperCase(), interval),
                50,
                200,
                14,
                tradingStyleService.getRsiOversold(),
                tradingStyleService.getRsiOverbought());
    }

    @PostMapping("/trade/buy")
    public Order buy(@RequestBody Map<String, Object> body) {
        return trade("BUY", body);
    }

    @PostMapping("/trade/sell")
    public Order sell(@RequestBody Map<String, Object> body) {
        return trade("SELL", body);
    }

    @PostMapping("/trade/close")
    public Order closePosition(@RequestBody Map<String, Object> body) {
        try {
            String symbol = ((String) body.getOrDefault("symbol", "AAPL")).toUpperCase();
            Order order = orderService.closePosition(symbol);
            orderService.markToMarketAll();
            return order;
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @PostMapping("/orders/{id}/cancel")
    public Order cancelOrder(@PathVariable long id) {
        try {
            return orderService.cancelOrder(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
    }

    @GetMapping("/orders")
    public List<Order> orders() {
        return orderService.getOrders();
    }

    @GetMapping("/positions")
    public List<?> positions() {
        return orderService.getPositions();
    }

    @GetMapping("/autotrade/status")
    public Map<String, Object> autoStatus() {
        return autotradeStatusSnapshot();
    }

    @PostMapping("/autotrade/toggle")
    public Map<String, Object> autoToggle(@RequestBody Map<String, Boolean> body) {
        boolean active = body.getOrDefault("active", false);
        tradingScheduler.setAutoTradingEnabled(active);
        return autotradeStatusSnapshot();
    }

    /**
     * Dollar targets for the <b>auto-trader only</b> (manual ticket still works). Anchor = current equity when you save.
     * Body: {@code profitStopUsd}, {@code lossStopUsd} (omit or null to clear that side), {@code clear:true} to remove both.
     */
    @PostMapping("/autotrade/equity-stops")
    public Map<String, Object> autoEquityStops(@RequestBody Map<String, Object> body) {
        try {
            if (Boolean.TRUE.equals(body.get("clear"))) {
                tradingScheduler.clearEquityStops();
                return autotradeStatusSnapshot();
            }
            Double profit = optPositiveUsd(body.get("profitStopUsd"));
            Double loss = optPositiveUsd(body.get("lossStopUsd"));
            orderService.markToMarketAll();
            double mv = orderService.positionsMarketValue();
            double u = orderService.unrealizedSum();
            Map<String, Object> snap = portfolioService.snapshot(mv, u);
            double equity = ((Number) snap.getOrDefault("equity", 0)).doubleValue();
            if (profit == null && loss == null) {
                tradingScheduler.clearEquityStops();
            } else {
                tradingScheduler.configureEquityStops(profit, loss, equity);
            }
            return autotradeStatusSnapshot();
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid dollar amount: " + ex.getMessage());
        }
    }

    private Map<String, Object> autotradeStatusSnapshot() {
        orderService.markToMarketAll();
        double mv = orderService.positionsMarketValue();
        double u = orderService.unrealizedSum();
        Map<String, Object> snap = portfolioService.snapshot(mv, u);
        double equity = ((Number) snap.getOrDefault("equity", 0)).doubleValue();
        tradingScheduler.applyEquityStopRules(equity);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("active", tradingScheduler.isAutoTradingEnabled());
        m.putAll(tradingScheduler.equityStopStatus(equity));
        return m;
    }

    private static Double optPositiveUsd(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            double d = n.doubleValue();
            return d > 0 ? d : null;
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) {
            return null;
        }
        double x = Double.parseDouble(s);
        return x > 0 ? x : null;
    }

    @GetMapping("/portfolio/summary")
    public Map<String, Object> portfolioSummary() {
        orderService.markToMarketAll();
        double mv = orderService.positionsMarketValue();
        double u = orderService.unrealizedSum();
        return portfolioService.snapshot(mv, u);
    }

    @GetMapping("/trading-style")
    public Map<String, Object> tradingStyleGet() {
        return tradingStyleService.describe();
    }

    @PostMapping("/trading-style")
    public Map<String, Object> tradingStyleSet(@RequestBody Map<String, String> body) {
        String key = body.getOrDefault("style", "PASSIVE").trim().toUpperCase();
        if ("CUSTOM".equals(key)) {
            String sid = body.get("strategyId");
            if (sid == null || sid.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "strategyId required when style=CUSTOM");
            }
            tradingStyleService.applyCustomStrategy(sid.trim());
        } else {
            TradingStyleService.Style s = TradingStyleService.Style.valueOf(key);
            tradingStyleService.setStyle(s);
        }
        double pv = riskService.getParams().getPortfolioValue();
        riskService.update(tradingStyleService.riskPreset(pv));
        return tradingStyleService.describe();
    }

    private Order trade(String side, Map<String, Object> body) {
        try {
            String symbol = ((String) body.getOrDefault("symbol", "AAPL")).toUpperCase();
            int qty = parseQuantity(body.get("quantity"), 1);
            boolean urgent = parseBoolean(body.get("urgent"), true);

            var quote = marketDataService.getCurrentPrice(symbol);
            double price = ((Number) quote.get("price")).doubleValue();
            double bid = ((Number) quote.get("bid")).doubleValue();
            double ask = ((Number) quote.get("ask")).doubleValue();
            double spreadAbs = ((Number) quote.get("spread")).doubleValue();
            double mid = (bid + ask) / 2.0;
            double spreadRatio = mid > 0 ? spreadAbs / mid : 0;
            double volatility = marketDataService.getEstimatedVolatilityPercent(symbol);

            riskService.rejectReasonIfInvalid(qty * price, spreadRatio, volatility, false).ifPresent(reason -> {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
            });
            Order order = orderService.place(side, symbol, qty, price, spreadAbs, urgent);
            orderService.markToMarketAll();
            return order;
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        } catch (NumberFormatException | ClassCastException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid request body (quantity/urgent): " + ex.getMessage());
        }
    }

    private static int parseQuantity(Object raw, int defaultQty) {
        if (raw == null) {
            return Math.max(1, defaultQty);
        }
        if (raw instanceof Number n) {
            return Math.max(1, n.intValue());
        }
        return Math.max(1, Integer.parseInt(String.valueOf(raw).trim()));
    }

    private static boolean parseBoolean(Object raw, boolean defaultVal) {
        if (raw == null) {
            return defaultVal;
        }
        if (raw instanceof Boolean b) {
            return b;
        }
        return Boolean.parseBoolean(String.valueOf(raw).trim());
    }
}
