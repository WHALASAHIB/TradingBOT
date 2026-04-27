package com.tradingbot.events;

import com.tradingbot.model.Order;
import org.springframework.context.ApplicationEvent;

public class TradeExecutedEvent extends ApplicationEvent {
    private final Order order;
    private final double fillPrice;

    public TradeExecutedEvent(Object source, Order order, double fillPrice) {
        super(source);
        this.order = order;
        this.fillPrice = fillPrice;
    }

    public Order getOrder() {
        return order;
    }

    public double getFillPrice() {
        return fillPrice;
    }
}
