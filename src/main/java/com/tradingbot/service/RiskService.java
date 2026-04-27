package com.tradingbot.service;

import com.tradingbot.model.Position;
import com.tradingbot.model.RiskParameters;
import com.tradingbot.repository.PositionRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RiskService {
    private final RiskParameters parameters = new RiskParameters();
    private final PositionRepository positionRepository;
    private volatile double dailyRealizedPnL = 0.0;

    public RiskService(PositionRepository positionRepository) {
        this.positionRepository = positionRepository;
    }

    public synchronized boolean validateTrade(String symbol, int qty, double price) {
        double tradeValue = qty * price;
        double maxPositionValue = parameters.getPortfolioValue() * parameters.getMaxPositionPct();
        if (tradeValue > maxPositionValue) {
            return false;
        }
        double dailyLossLimit = parameters.getPortfolioValue() * parameters.getDailyLossLimitPct();
        return dailyRealizedPnL > -dailyLossLimit;
    }

    public synchronized void recordRealizedPnL(double pnl) {
        dailyRealizedPnL += pnl;
    }

    public synchronized Map<String, Object> currentStatus() {
        Map<String, Object> status = new HashMap<>();
        List<Position> positions = positionRepository.findAll();
        double exposure = positions.stream().mapToDouble(p -> Math.abs(p.getQty() * p.getMarketPrice())).sum();
        status.put("dailyRealizedPnL", dailyRealizedPnL);
        status.put("dailyLossLimit", parameters.getPortfolioValue() * parameters.getDailyLossLimitPct());
        status.put("maxPositionPct", parameters.getMaxPositionPct());
        status.put("currentExposure", exposure);
        status.put("stopLossPct", parameters.getStopLossPct());
        status.put("takeProfitPct", parameters.getTakeProfitPct());
        return status;
    }

    public synchronized void updateParameters(RiskParameters newParams) {
        parameters.setMaxPositionPct(newParams.getMaxPositionPct());
        parameters.setStopLossPct(newParams.getStopLossPct());
        parameters.setTakeProfitPct(newParams.getTakeProfitPct());
        parameters.setDailyLossLimitPct(newParams.getDailyLossLimitPct());
        parameters.setPortfolioValue(newParams.getPortfolioValue());
    }

    public RiskParameters getParameters() {
        return parameters;
    }
}
