package com.tradingbot.model;

import java.time.Instant;

public class Signal {
    private String action;
    private double confidence;
    private double sma20;
    private double sma50;
    private double rsi;
    private Instant timestamp;

    public Signal() {
    }

    public Signal(String action, double confidence, double sma20, double sma50, double rsi, Instant timestamp) {
        this.action = action;
        this.confidence = confidence;
        this.sma20 = sma20;
        this.sma50 = sma50;
        this.rsi = rsi;
        this.timestamp = timestamp;
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public double getSma20() { return sma20; }
    public void setSma20(double sma20) { this.sma20 = sma20; }
    public double getSma50() { return sma50; }
    public void setSma50(double sma50) { this.sma50 = sma50; }
    public double getRsi() { return rsi; }
    public void setRsi(double rsi) { this.rsi = rsi; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
