package com.tradingbot.service;

import com.tradingbot.model.Position;
import com.tradingbot.model.RiskParameters;
import com.tradingbot.repository.PositionRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class RiskService {
    private static final Logger log = LoggerFactory.getLogger(RiskService.class);

    private final RiskParameters params = new RiskParameters();
    private final PositionRepository positionRepository;
    private final PortfolioService portfolioService;

    /** Session anchor for daily drawdown (reset at UTC midnight). */
    private double sessionAnchorEquity = -1;
    private volatile boolean dailyLossHalted;

    @Value("${risk.max-position-percent:0.10}")
    private double configuredMaxPositionPercent;
    @Value("${risk.risk-per-trade-percent:0.02}")
    private double configuredRiskPerTradePercent;
    @Value("${risk.stop-loss-percent:0.05}")
    private double configuredStopLossPercent;
    @Value("${risk.take-profit-percent:0.10}")
    private double configuredTakeProfitPercent;
    @Value("${risk.trailing-stop-percent:0.03}")
    private double configuredTrailingStopPercent;
    @Value("${risk.daily-loss-limit-percent:0.03}")
    private double configuredDailyLossLimitPercent;
    /** Max (bid-ask spread) / mid as a fraction, e.g. 0.01 = 1%. */
    @Value("${risk.max-spread-percent:0.01}")
    private double configuredMaxSpreadPercent;
    @Value("${risk.max-volatility-percent:0.04}")
    private double configuredMaxVolatilityPercent;
    @Value("${risk.portfolio-value:100000}")
    private double configuredPortfolioValue;

    public RiskService(PositionRepository positionRepository, PortfolioService portfolioService) {
        this.positionRepository = positionRepository;
        this.portfolioService = portfolioService;
    }

    @PostConstruct
    public void loadFromConfig() {
        params.setMaxPositionPercent(configuredMaxPositionPercent);
        params.setRiskPerTradePercent(configuredRiskPerTradePercent);
        params.setStopLossPercent(configuredStopLossPercent);
        params.setTakeProfitPercent(configuredTakeProfitPercent);
        params.setTrailingStopPercent(configuredTrailingStopPercent);
        params.setDailyLossLimitPercent(configuredDailyLossLimitPercent);
        params.setMaxSpreadPercent(configuredMaxSpreadPercent);
        params.setMaxVolatilityPercent(configuredMaxVolatilityPercent);
        params.setPortfolioValue(configuredPortfolioValue);
        portfolioService.seedFromConfiguredPortfolio(configuredPortfolioValue);
    }

    /**
     * @param tradeNotional absolute dollars (qty * reference price)
     * @param spreadRatio   (ask - bid) / mid price (unitless fraction)
     * @param volatility    estimated vol from recent closes (fraction)
     */
    public synchronized boolean validate(double tradeNotional, double spreadRatio, double volatility) {
        return rejectReasonIfInvalid(tradeNotional, spreadRatio, volatility, true).isEmpty();
    }

    public synchronized boolean validate(double tradeNotional) {
        return validate(tradeNotional, 0.0, 0.0);
    }

    /**
     * Human-readable block reason for API errors. Per-trade % is used by the auto-trader for sizing only,
     * not as a second hard cap on manual orders (otherwise almost every 10-lot order fails).
     *
     * @param applySessionDailyHalt when false (manual ticket), session daily-loss halt does not block the order.
     */
    public synchronized Optional<String> rejectReasonIfInvalid(double tradeNotional, double spreadRatio, double volatility,
                                                                 boolean applySessionDailyHalt) {
        if (applySessionDailyHalt && dailyLossHalted) {
            return Optional.of("Daily loss limit reached (session). Resets at UTC midnight, or adjust risk.daily-loss-limit-percent.");
        }
        double pv = params.getPortfolioValue();
        double maxNotional = pv * params.getMaxPositionPercent();
        if (tradeNotional > maxNotional) {
            return Optional.of(String.format(
                    "Order too large: $%.0f notional exceeds max position value $%.0f (%.0f%% of portfolio). Reduce quantity.",
                    tradeNotional, maxNotional, params.getMaxPositionPercent() * 100));
        }
        if (spreadRatio > params.getMaxSpreadPercent()) {
            return Optional.of(String.format(
                    "Spread too wide: %.4f vs max %.4f of mid. Try again when the quote tightens.",
                    spreadRatio, params.getMaxSpreadPercent()));
        }
        if (volatility > params.getMaxVolatilityPercent()) {
            return Optional.of(String.format(
                    "Volatility too high: %.4f vs max %.4f (estimated from history). Lower risk.max-volatility-percent or wait.",
                    volatility, params.getMaxVolatilityPercent()));
        }
        if (isAggregateRiskBreached()) {
            return Optional.of("Aggregate portfolio loss exceeds daily risk budget.");
        }
        return Optional.empty();
    }

    /** Same as {@link #rejectReasonIfInvalid(double, double, double, boolean)} with session halt enforced (auto-trader). */
    public synchronized Optional<String> rejectReasonIfInvalid(double tradeNotional, double spreadRatio, double volatility) {
        return rejectReasonIfInvalid(tradeNotional, spreadRatio, volatility, true);
    }

    /** Update session P&amp;L anchor and possibly halt new risk when drawdown from session open exceeds limit. */
    public synchronized void observeEquity(double equity) {
        if (sessionAnchorEquity < 0) {
            sessionAnchorEquity = equity;
        }
        double drop = sessionAnchorEquity - equity;
        double limit = sessionAnchorEquity * params.getDailyLossLimitPercent();
        if (drop > limit && sessionAnchorEquity > 0) {
            if (!dailyLossHalted) {
                log.warn("[RISK] Daily loss limit hit: drop {} vs limit {} (anchor {}). New trades blocked until UTC midnight.",
                        round(drop), round(limit), round(sessionAnchorEquity));
            }
            dailyLossHalted = true;
        }
    }

    @Scheduled(cron = "0 0 0 * * *", zone = "UTC")
    public synchronized void resetDailyRiskSession() {
        sessionAnchorEquity = -1;
        dailyLossHalted = false;
        log.info("[RISK] Daily risk session reset (UTC midnight).");
    }

    public synchronized boolean isDailyLossHalted() {
        return dailyLossHalted;
    }

    public synchronized String evaluateExit(Position position) {
        if (position.getQuantity() == 0 || position.getEntryPrice() <= 0) {
            return "NONE";
        }
        double pnlPct = (position.getCurrentPrice() - position.getEntryPrice()) / position.getEntryPrice();
        double trailTrigger = (position.getPeakPrice() - position.getCurrentPrice()) / Math.max(position.getPeakPrice(), 1);

        if (pnlPct <= -params.getStopLossPercent()) {
            return "STOP_LOSS";
        }
        if (pnlPct >= params.getTakeProfitPercent()) {
            return "TAKE_PROFIT";
        }
        if (trailTrigger >= params.getTrailingStopPercent()) {
            return "TRAILING_STOP";
        }
        return "NONE";
    }

    public synchronized boolean isAggregateRiskBreached() {
        double aggregate = positionRepository.findAll().stream().mapToDouble(Position::getUnrealizedPnl).sum();
        return aggregate < -(params.getPortfolioValue() * params.getDailyLossLimitPercent());
    }

    public synchronized void update(RiskParameters r) {
        params.setMaxPositionPercent(r.getMaxPositionPercent());
        params.setRiskPerTradePercent(r.getRiskPerTradePercent());
        params.setStopLossPercent(r.getStopLossPercent());
        params.setTakeProfitPercent(r.getTakeProfitPercent());
        params.setTrailingStopPercent(r.getTrailingStopPercent());
        params.setDailyLossLimitPercent(r.getDailyLossLimitPercent());
        params.setMaxSpreadPercent(r.getMaxSpreadPercent());
        params.setMaxVolatilityPercent(r.getMaxVolatilityPercent());
        params.setPortfolioValue(r.getPortfolioValue());
    }

    /** Legacy hook — cumulative loss tracker (optional); session halt is primary. */
    public synchronized void recordDailyLoss(double pnl) {
        if (pnl < 0) {
            log.debug("[RISK] recordDailyLoss {}", pnl);
        }
    }

    public RiskParameters getParams() {
        return params;
    }

    public Map<String, Object> status() {
        double exposure = positionRepository.findAll().stream().mapToDouble(p -> p.getQuantity() * p.getCurrentPrice()).sum();
        double aggregatePnL = positionRepository.findAll().stream().mapToDouble(Position::getUnrealizedPnl).sum();
        Map<String, Object> m = new HashMap<>();
        m.put("dailyLossHalted", dailyLossHalted);
        m.put("sessionAnchorEquity", sessionAnchorEquity < 0 ? null : round(sessionAnchorEquity));
        m.put("portfolioValue", params.getPortfolioValue());
        m.put("dailyLossLimitPercent", params.getDailyLossLimitPercent());
        m.put("maxPositionValue", round(params.getPortfolioValue() * params.getMaxPositionPercent()));
        m.put("maxRiskPerTradeValue", round(params.getPortfolioValue() * params.getRiskPerTradePercent()));
        m.put("currentExposure", round(exposure));
        m.put("aggregateUnrealizedPnL", round(aggregatePnL));
        m.put("aggregateRiskBreached", isAggregateRiskBreached());
        m.put("params", params);
        return m;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
