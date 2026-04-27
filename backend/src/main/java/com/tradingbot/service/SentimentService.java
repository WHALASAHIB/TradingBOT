package com.tradingbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

/**
 * Lightweight keyword sentiment (no API key). Optional RSS fetch for headlines — bot works with neutral 0 if disabled.
 */
@Service
public class SentimentService {
    private static final Logger log = LoggerFactory.getLogger(SentimentService.class);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    @Value("${sentiment.rss-url:}")
    private String rssUrl;

    public boolean hasRssSource() {
        return rssUrl != null && !rssUrl.isBlank();
    }

    /** Empty when RSS is not configured — callers should not gate trades on empty. */
    public Optional<Double> scoreSymbol(String symbol) {
        String sym = symbol == null ? "" : symbol.toUpperCase(Locale.ROOT);
        if (rssUrl == null || rssUrl.isBlank()) {
            return Optional.empty();
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(rssUrl))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 300) {
                return Optional.empty();
            }
            return Optional.of(keywordScore(resp.body() + " " + sym));
        } catch (Exception ex) {
            log.debug("Sentiment RSS skip: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    /** Rough score in [-1, 1] from headline keywords. */
    public double keywordScore(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        String t = text.toLowerCase(Locale.ROOT);
        double s = 0;
        if (t.contains("beat") || t.contains("surge") || t.contains("upgrade") || t.contains("record")) {
            s += 0.35;
        }
        if (t.contains("miss") || t.contains("lawsuit") || t.contains("downgrade") || t.contains("probe")) {
            s -= 0.35;
        }
        if (t.contains("profit") || t.contains("growth")) {
            s += 0.15;
        }
        if (t.contains("loss") || t.contains("layoff")) {
            s -= 0.15;
        }
        return Math.max(-1, Math.min(1, s));
    }
}
