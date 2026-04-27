package com.tradingbot.model;

public class RiskParameters {
    private double maxPositionPercent = 0.10;
    /** Max notional per trade as fraction of portfolio (e.g. 0.02 = 2% at risk sizing). */
    private double riskPerTradePercent = 0.02;
    private double stopLossPercent = 0.05;
    private double takeProfitPercent = 0.10;
    private double trailingStopPercent = 0.03;
    private double dailyLossLimitPercent = 0.03;
    private double maxSpreadPercent = 0.01;
    private double maxVolatilityPercent = 0.04;
    private double portfolioValue = 100000;

    public double getMaxPositionPercent() { return maxPositionPercent; }
    public void setMaxPositionPercent(double maxPositionPercent) { this.maxPositionPercent = maxPositionPercent; }
    public double getRiskPerTradePercent() { return riskPerTradePercent; }
    public void setRiskPerTradePercent(double riskPerTradePercent) { this.riskPerTradePercent = riskPerTradePercent; }
    public double getStopLossPercent() { return stopLossPercent; }
    public void setStopLossPercent(double stopLossPercent) { this.stopLossPercent = stopLossPercent; }
    public double getTakeProfitPercent() { return takeProfitPercent; }
    public void setTakeProfitPercent(double takeProfitPercent) { this.takeProfitPercent = takeProfitPercent; }
    public double getTrailingStopPercent() { return trailingStopPercent; }
    public void setTrailingStopPercent(double trailingStopPercent) { this.trailingStopPercent = trailingStopPercent; }
    public double getDailyLossLimitPercent() { return dailyLossLimitPercent; }
    public void setDailyLossLimitPercent(double dailyLossLimitPercent) { this.dailyLossLimitPercent = dailyLossLimitPercent; }
    public double getMaxSpreadPercent() { return maxSpreadPercent; }
    public void setMaxSpreadPercent(double maxSpreadPercent) { this.maxSpreadPercent = maxSpreadPercent; }
    public double getMaxVolatilityPercent() { return maxVolatilityPercent; }
    public void setMaxVolatilityPercent(double maxVolatilityPercent) { this.maxVolatilityPercent = maxVolatilityPercent; }
    public double getPortfolioValue() { return portfolioValue; }
    public void setPortfolioValue(double portfolioValue) { this.portfolioValue = portfolioValue; }
}
