package com.tradingbot.service;

import com.tradingbot.scheduler.TradingScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Component
public class MarketStreamPublisher {
    private static final Logger log = LoggerFactory.getLogger(MarketStreamPublisher.class);

    private final MarketDataService marketDataService;
    private final SimpMessagingTemplate messagingTemplate;
    private final OrderService orderService;
    private final PortfolioService portfolioService;
    private final AnalysisService analysisService;
    private final RiskService riskService;
    private final TradingScheduler tradingScheduler;

    public MarketStreamPublisher(MarketDataService marketDataService,
                                 SimpMessagingTemplate messagingTemplate,
                                 OrderService orderService,
                                 PortfolioService portfolioService,
                                 AnalysisService analysisService,
                                 RiskService riskService,
                                 TradingScheduler tradingScheduler) {
        this.marketDataService = marketDataService;
        this.messagingTemplate = messagingTemplate;
        this.orderService = orderService;
        this.portfolioService = portfolioService;
        this.analysisService = analysisService;
        this.riskService = riskService;
        this.tradingScheduler = tradingScheduler;
    }

    @Scheduled(fixedRate = 1000)
    public void publishQuotes() {
        Set<String> symbols = marketDataService.getSubscribedSymbols();
        try {
            for (String symbol : symbols) {
                try {
                    Map<String, Object> quote = new HashMap<>(marketDataService.getCurrentPrice(symbol));
                    orderService.processPendingOrdersForSymbol(symbol, quote);
                } catch (Exception ex) {
                    log.warn("Quote/pending step failed for {}: {}", symbol, ex.getMessage());
                }
            }

            orderService.markToMarketAll();
            double mv = orderService.positionsMarketValue();
            double u = orderService.unrealizedSum();
            Map<String, Object> port = portfolioService.snapshot(mv, u);
            try {
                double equity = ((Number) port.getOrDefault("equity", 0)).doubleValue();
                riskService.observeEquity(equity);
                tradingScheduler.applyEquityStopRules(equity);
            } catch (Exception ex) {
                log.debug("equity observe skip: {}", ex.getMessage());
            }

            for (String symbol : symbols) {
                try {
                    Map<String, Object> quote = new HashMap<>(marketDataService.peekQuote(symbol));
                    quote.put("channel", "market.quote");
                    quote.put("ts", java.time.Instant.now().toString());
                    quote.put("portfolio", port);
                    try {
                        var ohlc = marketDataService.getHistoricalOhlc(symbol, "1D");
                        quote.put("indicators", analysisService.indicatorSnapshot(ohlc));
                    } catch (Exception ex) {
                        quote.put("indicators", Map.of("note", ex.getMessage()));
                    }
                    messagingTemplate.convertAndSend("/topic/market." + symbol, quote);
                } catch (Exception ex) {
                    log.warn("Failed to publish quote for {}: {}", symbol, ex.getMessage());
                }
            }
        } catch (Exception ex) {
            log.warn("publishQuotes batch failed: {}", ex.getMessage());
        }
    }
}
