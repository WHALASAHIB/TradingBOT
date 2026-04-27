package com.tradingbot.model;

public class OrderRequest {
    private String symbol;
    private int qty;
    private String type = "market";
    private Double limitPrice;

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Double getLimitPrice() { return limitPrice; }
    public void setLimitPrice(Double limitPrice) { this.limitPrice = limitPrice; }
}
