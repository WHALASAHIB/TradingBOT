package com.tradingbot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class IndicatorTelemetry {
    private static final Logger log = LoggerFactory.getLogger(IndicatorTelemetry.class);
    private final MarketDataService marketDataService;
    private final AnalysisService analysisService;
    private final ObjectMapper objectMapper;

    public IndicatorTelemetry(MarketDataService marketDataService,
                              AnalysisService analysisService,
                              ObjectMapper objectMapper) {
        this.marketDataService = marketDataService;
        this.analysisService = analysisService;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedRateString = "${telemetry.indicators-log-ms:5000}")
    public void logIndicators() {
        try {
            String sym = marketDataService.getFocusSymbol();
            var ohlc = marketDataService.getHistoricalOhlc(sym, "1D");
            Map<String, Object> snap = analysisService.indicatorSnapshot(ohlc);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("channel", "indicators.telemetry");
            row.put("symbol", sym);
            row.put("indicators", snap);
            log.info("[INDICATORS] {}", objectMapper.writeValueAsString(row));
        } catch (Exception ex) {
            log.debug("indicator telemetry skip: {}", ex.getMessage());
        }
    }
}
