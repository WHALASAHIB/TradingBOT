package com.tradingbot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AlpacaConfig {

    @Value("${alpaca.base-url:https://paper-api.alpaca.markets}")
    private String baseUrl;

    @Value("${alpaca.data-url:https://data.alpaca.markets}")
    private String dataUrl;

    @Value("${alpaca.stream-url:wss://stream.data.alpaca.markets/v2/iex}")
    private String streamUrl;

    @Value("${APCA_API_KEY_ID:}")
    private String apiKeyId;

    @Value("${APCA_API_SECRET_KEY:}")
    private String apiSecretKey;

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getDataUrl() {
        return dataUrl;
    }

    public String getStreamUrl() {
        return streamUrl;
    }

    public String getApiKeyId() {
        return apiKeyId;
    }

    public String getApiSecretKey() {
        return apiSecretKey;
    }
}
