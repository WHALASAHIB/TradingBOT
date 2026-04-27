package com.tradingbot.scheduler;

import com.tradingbot.model.Candle;
import com.tradingbot.model.OrderRequest;
import com.tradingbot.model.Signal;
import com.tradingbot.service.AnalysisService;
import com.tradingbot.service.MarketDataService;
import com.tradingbot.service.OrderService;
import com.tradingbot.service.RiskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class TradingScheduler {
    private static final Logger log = LoggerFactory.getLogger(TradingScheduler.class);
    private final MarketDataService marketDataService;
    private final AnalysisService analysisService;
    private final RiskService riskService;
    private final OrderService orderService;

    public TradingScheduler(MarketDataService marketDataService,
                            AnalysisService analysisService,
                            RiskService riskService,
                            OrderService orderService) {
        this.marketDataService = marketDataService;
        this.analysisService = analysisService;
        this.riskService = riskService;
        this.orderService = orderService;
    }

    @Scheduled(fixedRate = 60000)
    public void executeStrategy() {
        String symbol = "AAPL";
        double price = marketDataService.getCurrentPrice(symbol);
        List<Candle> candles = marketDataService.getOhlc(symbol, "5m");
        if (candles.isEmpty()) {
            log.warn("No candles available for analysis.");
            return;
        }

        Signal signal = analysisService.generateSignal(candles);
        log.info("[{}] Price: {} | SMA20: {} | SMA50: {} | RSI: {} | SIGNAL: {}",
                Instant.now(), round(price), round(signal.getSma20()), round(signal.getSma50()),
                round(signal.getRsi()), signal.getAction());

        orderService.evaluateStops(price, riskService);

        if ("BUY".equals(signal.getAction()) || "SELL".equals(signal.getAction())) {
            int qty = Math.max(1, (int) ((riskService.getParameters().getPortfolioValue() * 0.02) / Math.max(price, 1)));
            if (riskService.validateTrade(symbol, qty, price)) {
                OrderRequest request = new OrderRequest();
                request.setSymbol(symbol);
                request.setQty(qty);
                request.setType("market");
                if ("BUY".equals(signal.getAction())) {
                    orderService.buy(request);
                } else {
                    orderService.sell(request);
                }
            } else {
                log.info("Trade blocked by risk rules.");
            }
        }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
