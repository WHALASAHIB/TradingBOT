package com.tradingbot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.config.AlpacaConfig;
import com.tradingbot.model.Candle;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class MarketDataService {
    private static final Logger log = LoggerFactory.getLogger(MarketDataService.class);
    private final RestTemplate restTemplate;
    private final AlpacaConfig alpacaConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicReference<Double> lastPrice = new AtomicReference<>(0.0);
    private final AtomicReference<Double> lastBid = new AtomicReference<>(0.0);
    private final AtomicReference<Double> lastAsk = new AtomicReference<>(0.0);
    private final AtomicReference<Double> lastTrade = new AtomicReference<>(0.0);
    private final AtomicReference<Instant> lastPriceTime = new AtomicReference<>(Instant.now());

    public MarketDataService(RestTemplate restTemplate, AlpacaConfig alpacaConfig) {
        this.restTemplate = restTemplate;
        this.alpacaConfig = alpacaConfig;
    }

    @PostConstruct
    public void startWebsocket() {
        connectWebSocketWithRetry(0);
    }

    public double getCurrentPrice(String symbol) {
        return getPriceSnapshot(symbol).get("mid");
    }

    public java.util.Map<String, Double> getPriceSnapshot(String symbol) {
        try {
            HttpHeaders headers = authHeaders();
            String url = alpacaConfig.getDataUrl() + "/v2/stocks/" + symbol + "/quotes/latest?feed=iex";
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode quote = root.path("quote");
            double bid = quote.path("bp").asDouble(lastBid.get());
            double ask = quote.path("ap").asDouble(lastAsk.get());
            double mid = (bid + ask) / 2.0;
            String tradesUrl = alpacaConfig.getDataUrl() + "/v2/stocks/" + symbol + "/trades/latest?feed=iex";
            ResponseEntity<String> tradeResponse = restTemplate.exchange(tradesUrl, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            JsonNode tradeNode = objectMapper.readTree(tradeResponse.getBody()).path("trade");
            double trade = tradeNode.path("p").asDouble(lastTrade.get());
            if (mid > 0) {
                lastBid.set(bid);
                lastAsk.set(ask);
                lastTrade.set(trade);
                lastPrice.set(mid);
                lastPriceTime.set(Instant.now());
            }
            return java.util.Map.of("bid", lastBid.get(), "ask", lastAsk.get(), "last", lastTrade.get(), "mid", lastPrice.get());
        } catch (Exception ex) {
            log.warn("REST price retrieval failed; using last stream price: {}", ex.getMessage());
            return java.util.Map.of("bid", lastBid.get(), "ask", lastAsk.get(), "last", lastTrade.get(), "mid", lastPrice.get());
        }
    }

    public List<Candle> getOhlc(String symbol, String interval) {
        List<Candle> candles = new ArrayList<>();
        try {
            String timeframe = switch (interval) {
                case "1m" -> "1Min";
                case "5m" -> "5Min";
                case "15m" -> "15Min";
                default -> "5Min";
            };
            String url = alpacaConfig.getDataUrl() + "/v2/stocks/" + symbol + "/bars?timeframe=" + timeframe + "&limit=200&feed=iex";
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(authHeaders()), String.class);
            JsonNode bars = objectMapper.readTree(response.getBody()).path("bars");
            for (JsonNode bar : bars) {
                candles.add(new Candle(
                        Instant.parse(bar.path("t").asText()),
                        bar.path("o").asDouble(),
                        bar.path("h").asDouble(),
                        bar.path("l").asDouble(),
                        bar.path("c").asDouble(),
                        bar.path("v").asLong()
                ));
            }
        } catch (Exception ex) {
            log.warn("Failed to fetch OHLC from Alpaca: {}", ex.getMessage());
        }
        return candles;
    }

    public Instant getLastPriceTime() {
        return lastPriceTime.get();
    }

    private void connectWebSocketWithRetry(int attempt) {
        if (alpacaConfig.getApiKeyId().isBlank() || alpacaConfig.getApiSecretKey().isBlank()) {
            log.warn("Alpaca credentials are not set in environment variables.");
            return;
        }
        try {
            HttpClient.newHttpClient().newWebSocketBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .buildAsync(URI.create(alpacaConfig.getStreamUrl()), new AlpacaWsListener())
                    .join();
            log.info("Connected to Alpaca WebSocket stream.");
        } catch (Exception ex) {
            int waitSeconds = Math.min(30, (int) Math.pow(2, Math.min(attempt, 5)));
            log.error("WebSocket connect attempt {} failed: {}", attempt + 1, ex.getMessage());
            try {
                Thread.sleep(waitSeconds * 1000L);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            connectWebSocketWithRetry(attempt + 1);
        }
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("APCA-API-KEY-ID", alpacaConfig.getApiKeyId());
        headers.set("APCA-API-SECRET-KEY", alpacaConfig.getApiSecretKey());
        return headers;
    }

    private class AlpacaWsListener implements WebSocket.Listener {
        @Override
        public void onOpen(WebSocket webSocket) {
            WebSocket.Listener.super.onOpen(webSocket);
            webSocket.sendText("[{\"action\":\"auth\",\"key\":\"" + alpacaConfig.getApiKeyId() + "\",\"secret\":\""
                    + alpacaConfig.getApiSecretKey() + "\"}]", true);
            webSocket.sendText("[{\"action\":\"subscribe\",\"trades\":[\"AAPL\"]}]", true);
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            try {
                JsonNode root = objectMapper.readTree(data.toString());
                for (JsonNode event : root) {
                    if ("t".equals(event.path("T").asText())) {
                        double price = event.path("p").asDouble();
                        if (price > 0) {
                            lastPrice.set(price);
                            lastPriceTime.set(Instant.now());
                        }
                    }
                }
            } catch (Exception ex) {
                log.debug("WebSocket parse message ignored: {}", ex.getMessage());
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            log.warn("WebSocket closed: {} {}", statusCode, reason);
            connectWebSocketWithRetry(1);
            return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            log.error("WebSocket error: {}", error.getMessage());
            connectWebSocketWithRetry(1);
        }
    }
}
