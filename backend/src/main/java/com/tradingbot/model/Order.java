package com.tradingbot.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "orders")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String symbol;
    private String side;
    private int quantity;
    private double price;
    @Enumerated(EnumType.STRING)
    private Status status;
    /** MARKET, LIMIT, or STOP (stop-loss / buy-stop). */
    private String orderKind = "MARKET";
    /** LIMIT: max buy / min sell price. STOP: buy triggers at or above; sell triggers at or below. */
    private Double triggerPrice;
    private Instant createdAt = Instant.now();
    /**
     * Realized P/L for this fill (USD): positive = profit, negative = loss.
     * {@code null} when not realized on this leg (e.g. opening a long, or increasing a short).
     */
    private Double realizedPnl;
    /**
     * Exact simulated cash movement from this fill (USD): negative = cash paid out (buys),
     * positive = cash received (sells). Includes the demo commission multipliers.
     */
    private Double cashFlowUsd;

    public enum Status { NEW, PENDING, FILLED, CANCELLED }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public String getSide() { return side; }
    public void setSide(String side) { this.side = side; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getOrderKind() { return orderKind; }
    public void setOrderKind(String orderKind) { this.orderKind = orderKind; }
    public Double getTriggerPrice() { return triggerPrice; }
    public void setTriggerPrice(Double triggerPrice) { this.triggerPrice = triggerPrice; }
    public Double getRealizedPnl() { return realizedPnl; }
    public void setRealizedPnl(Double realizedPnl) { this.realizedPnl = realizedPnl; }
    public Double getCashFlowUsd() { return cashFlowUsd; }
    public void setCashFlowUsd(Double cashFlowUsd) { this.cashFlowUsd = cashFlowUsd; }
}
