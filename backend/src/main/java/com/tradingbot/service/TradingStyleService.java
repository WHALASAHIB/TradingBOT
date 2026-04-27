package com.tradingbot.service;

import com.tradingbot.catalog.CatalogStrategy;
import com.tradingbot.catalog.StrategyCatalogService;
import com.tradingbot.model.RiskParameters;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Simulated bot aggression presets, plus CUSTOM strategies from the in-app marketplace catalog.
 */
@Service
public class TradingStyleService {

    public enum Style {
        SAFE,
        PASSIVE,
        AGGRESSIVE,
        CUSTOM
    }

    private final StrategyCatalogService strategyCatalogService;
    private volatile Style current = Style.PASSIVE;
    /** When {@link Style#CUSTOM}, catalog strategy id. */
    private volatile String customStrategyId;

    public TradingStyleService(StrategyCatalogService strategyCatalogService) {
        this.strategyCatalogService = strategyCatalogService;
    }

    public Style getCurrent() {
        return current;
    }

    public String getCustomStrategyId() {
        return customStrategyId;
    }

    /**
     * Built-in SAFE / PASSIVE / AGGRESSIVE only — clears any custom marketplace selection.
     */
    public synchronized void setStyle(Style style) {
        if (style == Style.CUSTOM) {
            throw new IllegalArgumentException("Use applyCustomStrategy(catalogId) for CUSTOM");
        }
        this.current = style;
        this.customStrategyId = null;
    }

    public synchronized void applyCustomStrategy(String catalogStrategyId) {
        CatalogStrategy c = strategyCatalogService.require(catalogStrategyId);
        this.current = Style.CUSTOM;
        this.customStrategyId = c.id();
    }

    private Style effectiveRiskStyle() {
        if (current == Style.CUSTOM && customStrategyId != null) {
            return parseBasePreset(strategyCatalogService.require(customStrategyId).baseRiskPreset());
        }
        if (current == Style.CUSTOM) {
            return Style.PASSIVE;
        }
        return current;
    }

    private static Style parseBasePreset(String raw) {
        if (raw == null || raw.isBlank()) {
            return Style.PASSIVE;
        }
        try {
            Style s = Style.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            return s == Style.CUSTOM ? Style.PASSIVE : s;
        } catch (IllegalArgumentException ex) {
            return Style.PASSIVE;
        }
    }

    public double getRsiOversold() {
        if (current == Style.CUSTOM && customStrategyId != null) {
            return strategyCatalogService.find(customStrategyId).map(CatalogStrategy::rsiOversold).orElse(30.0);
        }
        return switch (current) {
            case SAFE -> 25;
            case PASSIVE -> 30;
            case AGGRESSIVE -> 40;
            case CUSTOM -> 30;
        };
    }

    public double getRsiOverbought() {
        if (current == Style.CUSTOM && customStrategyId != null) {
            return strategyCatalogService.find(customStrategyId).map(CatalogStrategy::rsiOverbought).orElse(70.0);
        }
        return switch (current) {
            case SAFE -> 75;
            case PASSIVE -> 70;
            case AGGRESSIVE -> 60;
            case CUSTOM -> 70;
        };
    }

    public int getDefaultAutoQty() {
        if (current == Style.CUSTOM && customStrategyId != null) {
            return strategyCatalogService.find(customStrategyId).map(CatalogStrategy::defaultAutoQty).orElse(10);
        }
        return switch (current) {
            case SAFE -> 5;
            case PASSIVE -> 10;
            case AGGRESSIVE -> 25;
            case CUSTOM -> 10;
        };
    }

    /** Risk preset from built-in style (used for CUSTOM via catalog {@code baseRiskPreset}). */
    public RiskParameters riskPreset(double portfolioValue) {
        return riskPresetForStyle(effectiveRiskStyle(), portfolioValue);
    }

    public RiskParameters riskPresetForStyle(Style style, double portfolioValue) {
        RiskParameters r = new RiskParameters();
        switch (style) {
            case SAFE -> {
                r.setMaxPositionPercent(0.05);
                r.setRiskPerTradePercent(0.01);
                r.setStopLossPercent(0.03);
                r.setTakeProfitPercent(0.06);
                r.setTrailingStopPercent(0.02);
                r.setDailyLossLimitPercent(0.02);
                r.setMaxSpreadPercent(0.015);
                r.setMaxVolatilityPercent(0.03);
            }
            case PASSIVE -> {
                r.setMaxPositionPercent(0.10);
                r.setRiskPerTradePercent(0.02);
                r.setStopLossPercent(0.05);
                r.setTakeProfitPercent(0.10);
                r.setTrailingStopPercent(0.03);
                r.setDailyLossLimitPercent(0.03);
                r.setMaxSpreadPercent(0.01);
                r.setMaxVolatilityPercent(0.04);
            }
            case AGGRESSIVE -> {
                r.setMaxPositionPercent(0.20);
                r.setRiskPerTradePercent(0.03);
                r.setStopLossPercent(0.08);
                r.setTakeProfitPercent(0.15);
                r.setTrailingStopPercent(0.05);
                r.setDailyLossLimitPercent(0.05);
                r.setMaxSpreadPercent(0.008);
                r.setMaxVolatilityPercent(0.06);
            }
            case CUSTOM -> throw new IllegalStateException("CUSTOM uses catalog baseRiskPreset via effectiveRiskStyle()");
        }
        r.setPortfolioValue(portfolioValue);
        return r;
    }

    public Map<String, Object> describe() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("style", current.name());
        m.put("rsiOversold", getRsiOversold());
        m.put("rsiOverbought", getRsiOverbought());
        m.put("defaultAutoQty", getDefaultAutoQty());
        m.put("safeSummary", "Tighter RSI bands, smaller size, stricter risk — fewer trades.");
        m.put("passiveSummary", "Baseline demo: classic 30/70 RSI gates with moderate sizing.");
        m.put("aggressiveSummary", "Looser RSI gates, larger size, wider risk — more frequent signals.");
        m.put("customSummary", "Pick a published strategy from the marketplace (simulated catalog).");

        if (current == Style.CUSTOM && customStrategyId != null) {
            strategyCatalogService.find(customStrategyId).ifPresent(c -> {
                m.put("customStrategyId", c.id());
                m.put("customStrategyTitle", c.name());
                m.put("customStrategyAuthor", c.author());
                m.put("strategy", c.name() + " — " + c.summary());
            });
        } else {
            m.put("strategy", "SMA50 / SMA200 crossover + RSI filter (simulated bot)");
        }
        return m;
    }
}
