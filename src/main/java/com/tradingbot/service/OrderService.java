package com.tradingbot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.config.AlpacaConfig;
import com.tradingbot.model.Order;
import com.tradingbot.model.OrderRequest;
import com.tradingbot.model.Position;
import com.tradingbot.repository.OrderRepository;
import com.tradingbot.repository.PositionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final OrderRepository orderRepository;
    private final PositionRepository positionRepository;
    private final RestTemplate restTemplate;
    private final AlpacaConfig alpacaConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OrderService(OrderRepository orderRepository,
                        PositionRepository positionRepository,
                        RestTemplate restTemplate,
                        AlpacaConfig alpacaConfig) {
        this.orderRepository = orderRepository;
        this.positionRepository = positionRepository;
        this.restTemplate = restTemplate;
        this.alpacaConfig = alpacaConfig;
    }

    public Order buy(OrderRequest req) {
        return place(req, "buy");
    }

    public Order sell(OrderRequest req) {
        return place(req, "sell");
    }

    public List<Order> allOrders() {
        return orderRepository.findAll();
    }

    public List<Position> openPositions() {
        return positionRepository.findAll();
    }

    public void evaluateStops(double marketPrice, RiskService riskService) {
        var params = riskService.getParameters();
        for (Position p : positionRepository.findAll()) {
            if (p.getQty() == 0) {
                continue;
            }
            p.setMarketPrice(marketPrice);
            double pnlPct = (marketPrice - p.getAvgPrice()) / p.getAvgPrice();
            p.setUnrealizedPnL((marketPrice - p.getAvgPrice()) * p.getQty());
            positionRepository.save(p);
            if (pnlPct <= -params.getStopLossPct() || pnlPct >= params.getTakeProfitPct()) {
                OrderRequest close = new OrderRequest();
                close.setSymbol(p.getSymbol());
                close.setQty(Math.abs(p.getQty()));
                close.setType("market");
                String side = p.getQty() > 0 ? "sell" : "buy";
                Order order = place(close, side);
                if (order.getStatus() == Order.OrderStatus.FILLED) {
                    riskService.recordRealizedPnL(p.getUnrealizedPnL());
                }
            }
        }
    }

    private Order place(OrderRequest req, String side) {
        Order order = new Order();
        order.setSymbol(req.getSymbol());
        order.setQty(req.getQty());
        order.setType(req.getType() == null ? "market" : req.getType());
        order.setLimitPrice(req.getLimitPrice() == null ? 0.0 : req.getLimitPrice());
        order.setSide(side);
        order.setCreatedAt(Instant.now());
        order.setStatus(Order.OrderStatus.NEW);

        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("symbol", req.getSymbol());
            payload.put("qty", String.valueOf(req.getQty()));
            payload.put("side", side);
            payload.put("type", order.getType());
            payload.put("time_in_force", "day");
            if ("limit".equalsIgnoreCase(order.getType()) && req.getLimitPrice() != null) {
                payload.put("limit_price", req.getLimitPrice());
            }

            ResponseEntity<String> response = restTemplate.exchange(
                    alpacaConfig.getBaseUrl() + "/v2/orders",
                    HttpMethod.POST,
                    new HttpEntity<>(payload, authHeaders()),
                    String.class
            );
            JsonNode root = objectMapper.readTree(response.getBody());
            order.setAlpacaOrderId(root.path("id").asText());
            String status = root.path("status").asText("new").toUpperCase();
            order.setStatus(parseStatus(status));
            updatePosition(req, side, req.getLimitPrice() == null ? 0.0 : req.getLimitPrice());
        } catch (Exception ex) {
            log.error("Order rejected by API: {}", ex.getMessage());
            order.setStatus(Order.OrderStatus.REJECTED);
        }
        return orderRepository.save(order);
    }

    private void updatePosition(OrderRequest req, String side, double executionPrice) {
        Optional<Position> existing = positionRepository.findBySymbol(req.getSymbol());
        Position p = existing.orElseGet(Position::new);
        p.setSymbol(req.getSymbol());
        int signedQty = "buy".equalsIgnoreCase(side) ? req.getQty() : -req.getQty();
        int newQty = p.getQty() + signedQty;
        p.setQty(newQty);
        if (executionPrice > 0) {
            p.setAvgPrice(executionPrice);
            p.setMarketPrice(executionPrice);
        }
        p.setUnrealizedPnL(0);
        if (newQty == 0 && p.getId() != null) {
            positionRepository.delete(p);
        } else {
            positionRepository.save(p);
        }
    }

    private Order.OrderStatus parseStatus(String status) {
        try {
            return Order.OrderStatus.valueOf(status);
        } catch (Exception ex) {
            if ("PARTIALLY_FILLED".equals(status) || "PARTIALLYFILLED".equals(status)) {
                return Order.OrderStatus.PARTIALLY_FILLED;
            }
            return Order.OrderStatus.NEW;
        }
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("APCA-API-KEY-ID", alpacaConfig.getApiKeyId());
        headers.set("APCA-API-SECRET-KEY", alpacaConfig.getApiSecretKey());
        return headers;
    }
}
