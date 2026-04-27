package com.tradingbot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.events.TradeExecutedEvent;
import com.tradingbot.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One-line JSON audit for each fill (search loggers for TRADE_AUDIT).
 */
@Component
public class TradeJsonAuditLogger {
    private static final Logger AUDIT = LoggerFactory.getLogger("TRADE_AUDIT");
    private final ObjectMapper objectMapper;

    public TradeJsonAuditLogger(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @org.springframework.core.annotation.Order(0)
    @EventListener
    public void onTrade(TradeExecutedEvent event) {
        Order o = event.getOrder();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("ts", Instant.now().toString());
        row.put("type", "trade");
        row.put("orderId", o.getId());
        row.put("symbol", o.getSymbol());
        row.put("side", o.getSide());
        row.put("qty", o.getQuantity());
        row.put("fillPrice", event.getFillPrice());
        row.put("orderKind", o.getOrderKind());
        row.put("status", o.getStatus() != null ? o.getStatus().name() : "");
        try {
            AUDIT.info(objectMapper.writeValueAsString(row));
        } catch (Exception ex) {
            AUDIT.info("trade_audit_fallback orderId={} symbol={}", o.getId(), o.getSymbol());
        }
    }
}
