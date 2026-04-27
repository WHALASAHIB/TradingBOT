package com.tradingbot.model;

public class BacktestResult {
    private double sharpeRatio;
    private double maxDrawdownPct;
    private double winRatePct;
    private double totalPnL;
    private int totalTrades;

    public double getSharpeRatio() { return sharpeRatio; }
    public void setSharpeRatio(double sharpeRatio) { this.sharpeRatio = sharpeRatio; }
    public double getMaxDrawdownPct() { return maxDrawdownPct; }
    public void setMaxDrawdownPct(double maxDrawdownPct) { this.maxDrawdownPct = maxDrawdownPct; }
    public double getWinRatePct() { return winRatePct; }
    public void setWinRatePct(double winRatePct) { this.winRatePct = winRatePct; }
    public double getTotalPnL() { return totalPnL; }
    public void setTotalPnL(double totalPnL) { this.totalPnL = totalPnL; }
    public int getTotalTrades() { return totalTrades; }
    public void setTotalTrades(int totalTrades) { this.totalTrades = totalTrades; }
}
