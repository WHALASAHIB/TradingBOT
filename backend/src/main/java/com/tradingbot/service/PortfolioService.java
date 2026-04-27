package com.tradingbot.service;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simulated cash equity ledger (not a real brokerage).
 */
@Service
public class PortfolioService {
    @Value("${risk.portfolio-value:100000}")
    private double initialEquity;

    private double cash;
    private double realizedPnl;

    @PostConstruct
    public void reset() {
        this.cash = initialEquity;
        this.realizedPnl = 0;
    }

    public synchronized void seedFromConfiguredPortfolio(double portfolioValue) {
        this.initialEquity = portfolioValue;
        this.cash = portfolioValue;
        this.realizedPnl = 0;
    }

    /** Cost includes optional commission factor (e.g. 1.0005). */
    public synchronized void onBuyFill(int qty, double price, double costMultiplier) {
        double cost = qty * price * costMultiplier;
        cash -= cost;
    }

    /** Proceeds after commission; adds realized P&amp;L for closed/reduced long lots. */
    public synchronized void onSellFill(int sellQty, double price, double proceedsMultiplier,
                                         int prevQty, double entryPrice) {
        double proceeds = sellQty * price * proceedsMultiplier;
        cash += proceeds;
        if (prevQty > 0 && entryPrice > 0) {
            int closedFromLong = Math.min(sellQty, prevQty);
            realizedPnl += (price - entryPrice) * closedFromLong;
        }
    }

    public synchronized Map<String, Object> snapshot(double positionsMarketValue, double unrealizedSum) {
        double equity = cash + positionsMarketValue;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cash", round(cash));
        m.put("positionsMarketValue", round(positionsMarketValue));
        m.put("unrealizedPnl", round(unrealizedSum));
        m.put("realizedPnl", round(realizedPnl));
        m.put("equity", round(equity));
        m.put("dayPnl", round(unrealizedSum + realizedPnl));
        m.put("initialEquity", round(initialEquity));
        return m;
    }

    public synchronized double getCash() {
        return cash;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
