package com.tradingbot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.events.TradeExecutedEvent;
import com.tradingbot.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Optional Telegram alerts. If disabled or token missing, falls back to console-only (event still logged elsewhere).
 */
@Service
public class TelegramNotificationService {
    private static final Logger log = LoggerFactory.getLogger(TelegramNotificationService.class);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper objectMapper;

    @Value("${notifications.telegram.enabled:false}")
    private boolean enabled;
    @Value("${notifications.telegram.bot-token:}")
    private String botToken;
    @Value("${notifications.telegram.chat-id:}")
    private String chatId;

    public TelegramNotificationService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @org.springframework.core.annotation.Order(100)
    @EventListener
    public void onTrade(TradeExecutedEvent event) {
        if (!enabled || botToken == null || botToken.isBlank() || chatId == null || chatId.isBlank()) {
            return;
        }
        Order o = event.getOrder();
        String text = String.format("FILLED %s %d %s @ %.2f (%s)", o.getSide(), o.getQuantity(), o.getSymbol(), event.getFillPrice(), o.getOrderKind());
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("chat_id", chatId);
            body.put("text", text);
            String json = objectMapper.writeValueAsString(body);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.telegram.org/bot" + botToken + "/sendMessage"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 300) {
                log.warn("Telegram send failed: {} {}", resp.statusCode(), resp.body());
            }
        } catch (Exception ex) {
            log.warn("Telegram notification error: {}", ex.getMessage());
        }
    }
}
