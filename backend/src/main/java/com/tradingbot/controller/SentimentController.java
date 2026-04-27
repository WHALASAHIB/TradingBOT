package com.tradingbot.controller;

import com.tradingbot.service.SentimentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/sentiment")
public class SentimentController {
    private final SentimentService sentimentService;

    public SentimentController(SentimentService sentimentService) {
        this.sentimentService = sentimentService;
    }

    @GetMapping
    public Map<String, Object> score(@RequestParam(defaultValue = "AAPL") String symbol) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("symbol", symbol.toUpperCase());
        m.put("rssConfigured", sentimentService.hasRssSource());
        m.put("range", "[-1,1]");
        sentimentService.scoreSymbol(symbol).ifPresentOrElse(
                s -> m.put("score", s),
                () -> m.put("score", "neutral (no RSS or fetch failed)")
        );
        return m;
    }
}
