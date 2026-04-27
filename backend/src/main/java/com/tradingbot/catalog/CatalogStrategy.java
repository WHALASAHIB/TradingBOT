package com.tradingbot.catalog;

import java.util.List;

/**
 * Demo marketplace strategy (simulated metrics — not live AlphaInsider data).
 */
public record CatalogStrategy(
        String id,
        String name,
        String author,
        String summary,
        String description,
        List<String> tags,
        /** Monthly subscription in USD (0 = free). */
        double monthlyPrice,
        double maxDrawdownPct,
        double sharpe,
        double winRate,
        int tradesPerYear,
        /** SAFE, PASSIVE, or AGGRESSIVE — drives simulated risk preset. */
        String baseRiskPreset,
        double rsiOversold,
        double rsiOverbought,
        int defaultAutoQty
) {}
