package com.tradingbot.model;

public class RiskParameters {
    private double maxPositionPct = 0.10;
    private double stopLossPct = 0.05;
    private double takeProfitPct = 0.10;
    private double dailyLossLimitPct = 0.03;
    private double portfolioValue = 100000.0;

    public double getMaxPositionPct() { return maxPositionPct; }
    public void setMaxPositionPct(double maxPositionPct) { this.maxPositionPct = maxPositionPct; }
    public double getStopLossPct() { return stopLossPct; }
    public void setStopLossPct(double stopLossPct) { this.stopLossPct = stopLossPct; }
    public double getTakeProfitPct() { return takeProfitPct; }
    public void setTakeProfitPct(double takeProfitPct) { this.takeProfitPct = takeProfitPct; }
    public double getDailyLossLimitPct() { return dailyLossLimitPct; }
    public void setDailyLossLimitPct(double dailyLossLimitPct) { this.dailyLossLimitPct = dailyLossLimitPct; }
    public double getPortfolioValue() { return portfolioValue; }
    public void setPortfolioValue(double portfolioValue) { this.portfolioValue = portfolioValue; }
}
