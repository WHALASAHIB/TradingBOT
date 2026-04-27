package com.tradingbot.scheduler;

import com.tradingbot.model.Position;
import com.tradingbot.service.AnalysisService;
import com.tradingbot.service.MarketDataService;
import com.tradingbot.service.OrderService;
import com.tradingbot.service.PortfolioService;
import com.tradingbot.service.RiskService;
import com.tradingbot.service.SentimentService;
import com.tradingbot.service.TradingStyleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class TradingScheduler {
    private static final Logger log = LoggerFactory.getLogger(TradingScheduler.class);
    private final MarketDataService marketDataService;
    private final AnalysisService analysisService;
    private final RiskService riskService;
    private final OrderService orderService;
    private final TradingStyleService tradingStyleService;
    private final PortfolioService portfolioService;
    private final SentimentService sentimentService;
    private volatile boolean autoTradingEnabled = true;

    /** Equity anchor when dollar targets were last saved (null = targets not active). */
    private volatile Double botAnchorEquity;
    private volatile Double botProfitStopUsd;
    private volatile Double botLossStopUsd;
    private volatile String botStopMessage;

    public TradingScheduler(MarketDataService marketDataService,
                            AnalysisService analysisService,
                            RiskService riskService,
                            OrderService orderService,
                            TradingStyleService tradingStyleService,
                            PortfolioService portfolioService,
                            SentimentService sentimentService) {
        this.marketDataService = marketDataService;
        this.analysisService = analysisService;
        this.riskService = riskService;
        this.orderService = orderService;
        this.tradingStyleService = tradingStyleService;
        this.portfolioService = portfolioService;
        this.sentimentService = sentimentService;
    }

    /**
     * Turn auto-trading off when equity vs anchor reaches +profit or -loss (USD), if configured.
     */
    public synchronized void applyEquityStopRules(double equity) {
        if (botAnchorEquity == null) {
            return;
        }
        if (!autoTradingEnabled) {
            return;
        }
        double pl = equity - botAnchorEquity;
        if (botProfitStopUsd != null && botProfitStopUsd > 0 && pl >= botProfitStopUsd) {
            autoTradingEnabled = false;
            botStopMessage = "Auto-trading stopped: profit vs anchor reached $" + round(botProfitStopUsd) + " (P/L $" + round(pl) + ").";
            log.warn("[BOT] {}", botStopMessage);
        }
        if (botLossStopUsd != null && botLossStopUsd > 0 && pl <= -botLossStopUsd) {
            autoTradingEnabled = false;
            botStopMessage = "Auto-trading stopped: loss vs anchor reached $" + round(botLossStopUsd) + " (P/L $" + round(pl) + ").";
            log.warn("[BOT] {}", botStopMessage);
        }
    }

    public synchronized void configureEquityStops(Double profitStopUsd, Double lossStopUsd, double anchorEquity) {
        this.botProfitStopUsd = profitStopUsd;
        this.botLossStopUsd = lossStopUsd;
        this.botAnchorEquity = anchorEquity;
        this.botStopMessage = null;
    }

    public synchronized void clearEquityStops() {
        this.botProfitStopUsd = null;
        this.botLossStopUsd = null;
        this.botAnchorEquity = null;
        this.botStopMessage = null;
    }

    public synchronized Map<String, Object> equityStopStatus(double currentEquity) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("equityStopAnchor", botAnchorEquity == null ? null : round(botAnchorEquity));
        m.put("profitStopUsd", botProfitStopUsd == null ? null : round(botProfitStopUsd));
        m.put("lossStopUsd", botLossStopUsd == null ? null : round(botLossStopUsd));
        if (botAnchorEquity != null) {
            m.put("plVsAnchorUsd", round(currentEquity - botAnchorEquity));
        } else {
            m.put("plVsAnchorUsd", null);
        }
        m.put("equityStopMessage", botStopMessage);
        return m;
    }

    @Scheduled(fixedRate = 60000)
    public void run() {
        String symbol = marketDataService.getFocusSymbol();
        var priceMap = marketDataService.getCurrentPrice(symbol);
        double price = ((Number) priceMap.get("price")).doubleValue();
        double bid = ((Number) priceMap.get("bid")).doubleValue();
        double ask = ((Number) priceMap.get("ask")).doubleValue();
        double spreadAbs = ((Number) priceMap.get("spread")).doubleValue();
        double mid = (bid + ask) / 2.0;
        double spreadRatio = mid > 0 ? spreadAbs / mid : 0;
        double volatility = marketDataService.getEstimatedVolatilityPercent(symbol);

        var signal = analysisService.analyze(
                marketDataService.getHistoricalOhlc(symbol, "1D"),
                50,
                200,
                14,
                tradingStyleService.getRsiOversold(),
                tradingStyleService.getRsiOverbought());

        orderService.markToMarketAll();
        double mv = orderService.positionsMarketValue();
        double u = orderService.unrealizedSum();
        Map<String, Object> snap = portfolioService.snapshot(mv, u);
        double equity = ((Number) snap.getOrDefault("equity", 0)).doubleValue();
        riskService.observeEquity(equity);
        applyEquityStopRules(equity);

        if (riskService.isAggregateRiskBreached()) {
            for (Position p : orderService.getPositions()) {
                if (p.getQuantity() > 0) {
                    var pm = marketDataService.getCurrentPrice(p.getSymbol());
                    double sp = ((Number) pm.get("spread")).doubleValue();
                    orderService.place("SELL", p.getSymbol(), p.getQuantity(), ((Number) pm.get("price")).doubleValue(), sp, true);
                }
            }
            log.warn("[BOT] Aggregate risk breach detected. Forced exits executed.");
            return;
        }

        for (Position p : orderService.getPositions()) {
            String reason = riskService.evaluateExit(p);
            if (!"NONE".equals(reason) && p.getQuantity() > 0) {
                var pm = marketDataService.getCurrentPrice(p.getSymbol());
                double sp = ((Number) pm.get("spread")).doubleValue();
                orderService.place("SELL", p.getSymbol(), p.getQuantity(), ((Number) pm.get("price")).doubleValue(), sp, true);
                log.warn("[BOT] Position exited due to {} for {}", reason, p.getSymbol());
            }
        }

        log.info("[BOT] sym={} Price={} SMA50={} SMA200={} RSI={} SIGNAL={} style={}", symbol, price, signal.getSma20(), signal.getSma50(), signal.getRsi(), signal.getAction(), tradingStyleService.getCurrent());
        if (!autoTradingEnabled) {
            return;
        }
        if (riskService.isDailyLossHalted()) {
            log.info("[BOT] Auto entries paused: daily loss limit.");
            return;
        }

        double riskPct = riskService.getParams().getRiskPerTradePercent();
        double maxPct = riskService.getParams().getMaxPositionPercent();
        double capPct = Math.min(riskPct, maxPct);
        int fromSizing = (int) Math.floor(equity * capPct / Math.max(price, 1e-6));
        int styleCap = tradingStyleService.getDefaultAutoQty();
        int qty = Math.max(1, Math.min(styleCap, Math.max(1, fromSizing)));

        var sentimentOpt = sentimentService.scoreSymbol(symbol);
        if (!("BUY".equals(signal.getAction()) || "SELL".equals(signal.getAction()))) {
            return;
        }
        if ("BUY".equals(signal.getAction()) && sentimentOpt.isPresent() && sentimentOpt.get() < 0.2) {
            log.info("[BOT] BUY skipped by sentiment gate (score={})", sentimentOpt.get());
            return;
        }

        if (riskService.validate(qty * price, spreadRatio, volatility)) {
            orderService.place(signal.getAction(), symbol, qty, price, spreadAbs, false);
        }
    }

    public boolean isAutoTradingEnabled() {
        return autoTradingEnabled;
    }

    public void setAutoTradingEnabled(boolean autoTradingEnabled) {
        this.autoTradingEnabled = autoTradingEnabled;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
