package com.tradingbot.service;

import com.tradingbot.events.TradeExecutedEvent;
import com.tradingbot.model.Order;
import com.tradingbot.model.Position;
import com.tradingbot.repository.OrderRepository;
import com.tradingbot.repository.PositionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final double BUY_COST_MULT = 1.0005;
    private static final double SELL_PROC_MULT = 0.9995;

    private final OrderRepository orderRepository;
    private final PositionRepository positionRepository;
    private final MarketDataService marketDataService;
    private final PortfolioService portfolioService;
    private final ApplicationEventPublisher eventPublisher;
    /** Last filled order per symbol (same-side spam guard only). */
    private final Map<String, LastFill> lastFillBySymbol = new ConcurrentHashMap<>();

    private static final class LastFill {
        final Instant at;
        final String side;

        LastFill(Instant at, String side) {
            this.at = at;
            this.side = side;
        }
    }

    @Value("${trading.execution.mode:paper}")
    private String executionMode;

    public OrderService(OrderRepository orderRepository,
                        PositionRepository positionRepository,
                        MarketDataService marketDataService,
                        PortfolioService portfolioService,
                        ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.positionRepository = positionRepository;
        this.marketDataService = marketDataService;
        this.portfolioService = portfolioService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Submit an order: MARKET fills immediately; LIMIT / STOP stay PENDING until the quote crosses the rule.
     */
    public synchronized Order submit(String side, String symbol, int qty, String kind, Double triggerPrice,
                                   double spread, boolean urgent) {
        if (!"paper".equalsIgnoreCase(executionMode == null ? "paper" : executionMode.trim())) {
            throw new UnsupportedOperationException(
                    "trading.execution.mode is not paper — live broker / DEX execution is not implemented in this project.");
        }
        symbol = symbol.toUpperCase();
        String k = kind == null ? "MARKET" : kind.trim().toUpperCase();
        return switch (k) {
            case "MARKET" -> placeMarket(side, symbol, qty, spread, urgent);
            case "LIMIT" -> submitLimit(side, symbol, qty, triggerPrice, spread, urgent);
            case "STOP" -> submitStop(side, symbol, qty, triggerPrice, spread, urgent);
            default -> throw new IllegalArgumentException("Unsupported order kind: " + kind);
        };
    }

    public synchronized Order place(String side, String symbol, int qty, double price) {
        return submit(side, symbol, qty, "MARKET", null, 0.06, true);
    }

    public synchronized Order place(String side, String symbol, int qty, double price, double spread, boolean urgent) {
        return submit(side, symbol, qty, "MARKET", null, spread, urgent);
    }

    private Order placeMarket(String side, String symbol, int qty, double spread, boolean urgent) {
        if (!urgent) {
            preventConflictingDuplicate(symbol, side);
        }
        Map<String, Object> quote = marketDataService.getCurrentPrice(symbol);
        double price = ((Number) quote.get("price")).doubleValue();
        double sp = ((Number) quote.get("spread")).doubleValue();
        String route = selectRoutingLabel(spread, urgent);

        Order o = new Order();
        o.setSide(side.toUpperCase());
        o.setSymbol(symbol);
        o.setQuantity(qty);
        o.setOrderKind("MARKET");
        o.setTriggerPrice(null);
        return fillOrderRow(o, price, sp, urgent, route);
    }

    private Order submitLimit(String side, String symbol, int qty, Double trigger, double spread, boolean urgent) {
        if (trigger == null || trigger <= 0) {
            throw new IllegalArgumentException("LIMIT requires triggerPrice > 0");
        }
        if (!urgent) {
            preventConflictingDuplicate(symbol, side);
        }
        Map<String, Object> quote = marketDataService.peekQuote(symbol);
        double bid = ((Number) quote.get("bid")).doubleValue();
        double ask = ((Number) quote.get("ask")).doubleValue();
        double last = ((Number) quote.get("price")).doubleValue();
        double sp = ((Number) quote.get("spread")).doubleValue();

        Order o = new Order();
        o.setSide(side.toUpperCase());
        o.setSymbol(symbol);
        o.setQuantity(qty);
        o.setOrderKind("LIMIT");
        o.setTriggerPrice(trigger);
        o.setPrice(trigger);
        o.setStatus(Order.Status.PENDING);
        o = orderRepository.save(o);
        if (tryFillLimitOrder(o, bid, ask, last, sp, urgent)) {
            return orderRepository.findById(o.getId()).orElse(o);
        }
        log.info("LIMIT order {} pending {} {} @ {}", o.getId(), side, qty, trigger);
        return o;
    }

    private Order submitStop(String side, String symbol, int qty, Double trigger, double spread, boolean urgent) {
        if (trigger == null || trigger <= 0) {
            throw new IllegalArgumentException("STOP requires triggerPrice > 0");
        }
        if (!urgent) {
            preventConflictingDuplicate(symbol, side);
        }
        Map<String, Object> quote = marketDataService.peekQuote(symbol);
        double bid = ((Number) quote.get("bid")).doubleValue();
        double ask = ((Number) quote.get("ask")).doubleValue();
        double last = ((Number) quote.get("price")).doubleValue();
        double sp = ((Number) quote.get("spread")).doubleValue();

        Order o = new Order();
        o.setSide(side.toUpperCase());
        o.setSymbol(symbol);
        o.setQuantity(qty);
        o.setOrderKind("STOP");
        o.setTriggerPrice(trigger);
        o.setPrice(trigger);
        o.setStatus(Order.Status.PENDING);
        o = orderRepository.save(o);
        if (tryFillStopOrder(o, bid, ask, last, sp, urgent)) {
            return orderRepository.findById(o.getId()).orElse(o);
        }
        log.info("STOP order {} pending {} {} @ {}", o.getId(), side, qty, trigger);
        return o;
    }

    /** Called on each published quote tick for a symbol (same prices clients see). */
    public synchronized void processPendingOrdersForSymbol(String symbol, Map<String, Object> quote) {
        double bid = ((Number) quote.get("bid")).doubleValue();
        double ask = ((Number) quote.get("ask")).doubleValue();
        double last = ((Number) quote.get("price")).doubleValue();
        double sp = ((Number) quote.get("spread")).doubleValue();
        List<Order> pending = new ArrayList<>(
                orderRepository.findBySymbolAndStatus(symbol.toUpperCase(), Order.Status.PENDING));
        for (Order snap : pending) {
            Order o = orderRepository.findById(snap.getId()).orElse(null);
            if (o == null || o.getStatus() != Order.Status.PENDING) {
                continue;
            }
            if ("LIMIT".equalsIgnoreCase(o.getOrderKind())) {
                tryFillLimitOrder(o, bid, ask, last, sp, true);
            } else if ("STOP".equalsIgnoreCase(o.getOrderKind())) {
                tryFillStopOrder(o, bid, ask, last, sp, true);
            }
        }
    }

    public synchronized Order cancelOrder(long id) {
        Order o = orderRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Unknown order id"));
        if (o.getStatus() != Order.Status.PENDING) {
            throw new IllegalStateException("Only PENDING orders can be cancelled");
        }
        o.setStatus(Order.Status.CANCELLED);
        return orderRepository.save(o);
    }

    /** Market-close entire position for symbol (simulated). */
    public synchronized Order closePosition(String symbol) {
        String sym = symbol.toUpperCase();
        Position p = positionRepository.findBySymbol(sym)
                .orElseThrow(() -> new IllegalStateException("No position for " + sym));
        int q = p.getQuantity();
        if (q == 0) {
            throw new IllegalStateException("Flat position");
        }
        if (q > 0) {
            return placeMarket("SELL", sym, q, 0.06, true);
        }
        return placeMarket("BUY", sym, -q, 0.06, true);
    }

    private boolean tryFillLimitOrder(Order o, double bid, double ask, double last, double spread, boolean urgent) {
        double t = o.getTriggerPrice();
        String side = o.getSide();
        Double fill = null;
        if ("BUY".equalsIgnoreCase(side)) {
            if (ask <= t) {
                fill = Math.min(ask, t);
            }
        } else {
            if (bid >= t) {
                fill = Math.max(bid, t);
            }
        }
        if (fill != null) {
            String route = selectRoutingLabel(spread, urgent);
            fillOrderRow(o, fill, spread, urgent, route);
            return true;
        }
        return false;
    }

    private boolean tryFillStopOrder(Order o, double bid, double ask, double last, double spread, boolean urgent) {
        double t = o.getTriggerPrice();
        String side = o.getSide();
        Double fill = null;
        if ("BUY".equalsIgnoreCase(side)) {
            if (last >= t) {
                fill = last;
            }
        } else {
            if (last <= t) {
                fill = last;
            }
        }
        if (fill != null) {
            String route = selectRoutingLabel(spread, urgent);
            fillOrderRow(o, fill, spread, urgent, route);
            return true;
        }
        return false;
    }

    private Order fillOrderRow(Order o, double fillPrice, double spread, boolean urgent, String routeLabel) {
        String side = o.getSide();
        String symbol = o.getSymbol().toUpperCase();
        int qty = o.getQuantity();

        Position p = positionRepository.findBySymbol(symbol).orElseGet(Position::new);
        p.setSymbol(symbol);
        int prevQty = p.getId() == null ? 0 : p.getQuantity();
        double prevEntry = p.getId() == null ? 0 : p.getEntryPrice();

        o.setPrice(fillPrice);
        o.setStatus(Order.Status.FILLED);
        o.setRealizedPnl(computeRealizedPnlForFill(side, qty, fillPrice, prevQty, prevEntry));
        o.setCashFlowUsd(computeCashFlowForFill(side, qty, fillPrice));
        o = orderRepository.save(o);

        int signed = "BUY".equalsIgnoreCase(side) ? qty : -qty;
        int newQty = prevQty + signed;

        if ("BUY".equalsIgnoreCase(side)) {
            portfolioService.onBuyFill(qty, fillPrice, BUY_COST_MULT);
        } else {
            portfolioService.onSellFill(qty, fillPrice, SELL_PROC_MULT, prevQty, prevEntry);
        }

        if (newQty == 0) {
            if (p.getId() != null) {
                positionRepository.delete(p);
            }
        } else {
            double newEntry = computeEntryAfterTrade(prevQty, prevEntry, signed, fillPrice);
            p.setQuantity(newQty);
            p.setEntryPrice(newEntry);
            p.setCurrentPrice(fillPrice);
            p.setPeakPrice(Math.max(p.getPeakPrice() <= 0 ? fillPrice : p.getPeakPrice(), fillPrice));
            p.setUnrealizedPnl((fillPrice - newEntry) * newQty);
            positionRepository.save(p);
        }

        lastFillBySymbol.put(symbol, new LastFill(Instant.now(), side));
        log.info("Order {} filled: {} {} {} @ {} kind={} route={}",
                o.getId(), side, qty, symbol, fillPrice, o.getOrderKind(), routeLabel);
        eventPublisher.publishEvent(new TradeExecutedEvent(this, o, fillPrice));
        return o;
    }

    /**
     * Per-fill realized P/L aligned with {@link PortfolioService#onSellFill} for long closes;
     * BUYs that cover a short use the same short P/L sign convention (profit if cover below entry).
     */
    private static Double computeRealizedPnlForFill(String side, int qty, double fillPrice, int prevQty, double prevEntry) {
        if ("SELL".equalsIgnoreCase(side)) {
            if (prevQty > 0 && prevEntry > 0) {
                int closedFromLong = Math.min(qty, prevQty);
                return roundMoney((fillPrice - prevEntry) * closedFromLong);
            }
            return null;
        }
        if ("BUY".equalsIgnoreCase(side) && prevQty < 0 && prevEntry > 0) {
            int covered = Math.min(qty, -prevQty);
            return roundMoney((prevEntry - fillPrice) * covered);
        }
        return null;
    }

    private static double roundMoney(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** Cash delta for this fill (same math as {@link PortfolioService#onBuyFill} / {@link PortfolioService#onSellFill}). */
    private static double computeCashFlowForFill(String side, int qty, double fillPrice) {
        if ("BUY".equalsIgnoreCase(side)) {
            return -roundMoney(qty * fillPrice * BUY_COST_MULT);
        }
        return roundMoney(qty * fillPrice * SELL_PROC_MULT);
    }

    private double computeEntryAfterTrade(int prevQty, double prevEntry, int signed, double price) {
        int newQty = prevQty + signed;
        if (newQty == 0) {
            return 0;
        }
        if (signed > 0) {
            if (prevQty <= 0) {
                return price;
            }
            return (prevQty * prevEntry + signed * price) / newQty;
        }
        int sellQty = -signed;
        if (prevQty > 0 && newQty > 0) {
            return prevEntry;
        }
        if (prevQty > 0 && newQty < 0) {
            return price;
        }
        if (prevQty < 0) {
            if (newQty < 0) {
                int prevShort = -prevQty;
                return (prevShort * prevEntry + sellQty * price) / (-newQty);
            }
            if (newQty > 0) {
                return price;
            }
        }
        return price;
    }

    public List<Order> getOrders() {
        return orderRepository.findAll();
    }

    public List<Position> getPositions() {
        return positionRepository.findAll();
    }

    public void markToMarketAll() {
        for (Position p : positionRepository.findAll()) {
            try {
                Map<String, Object> q = marketDataService.peekQuote(p.getSymbol());
                double px = ((Number) q.get("price")).doubleValue();
                p.setCurrentPrice(px);
                p.setPeakPrice(Math.max(p.getPeakPrice() <= 0 ? px : p.getPeakPrice(), px));
                p.setUnrealizedPnl((px - p.getEntryPrice()) * p.getQuantity());
                positionRepository.save(p);
            } catch (Exception ex) {
                log.debug("markToMarket skip {}: {}", p.getSymbol(), ex.getMessage());
            }
        }
    }

    public double positionsMarketValue() {
        return positionRepository.findAll().stream()
                .mapToDouble(pos -> pos.getQuantity() * pos.getCurrentPrice())
                .sum();
    }

    public double unrealizedSum() {
        return positionRepository.findAll().stream().mapToDouble(Position::getUnrealizedPnl).sum();
    }

    private String selectRoutingLabel(double spread, boolean urgent) {
        if (urgent || spread <= 0.08) {
            return "MARKET";
        }
        return "LIMIT";
    }

    /** Same-side only: stops double-clicks and accidental overlap with the auto-trader on the same side. Opposite side is never blocked here. */
    private static final long SAME_SIDE_MIN_INTERVAL_MS = 250;

    private void preventConflictingDuplicate(String symbol, String side) {
        String sym = symbol.toUpperCase();
        LastFill prev = lastFillBySymbol.get(sym);
        if (prev != null && prev.side.equalsIgnoreCase(side)
                && Duration.between(prev.at, Instant.now()).toMillis() < SAME_SIDE_MIN_INTERVAL_MS) {
            throw new IllegalStateException(
                    "Same-side orders are throttled (" + SAME_SIDE_MIN_INTERVAL_MS + "ms): wait briefly or use the opposite side. " + sym);
        }
    }
}
