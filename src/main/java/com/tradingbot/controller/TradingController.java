package com.tradingbot.controller;

import com.tradingbot.model.Order;
import com.tradingbot.model.OrderRequest;
import com.tradingbot.model.Position;
import com.tradingbot.model.RiskParameters;
import com.tradingbot.model.Signal;
import com.tradingbot.service.AnalysisService;
import com.tradingbot.service.MarketDataService;
import com.tradingbot.service.OrderService;
import com.tradingbot.service.RiskService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping
public class TradingController {
    private final AnalysisService analysisService;
    private final OrderService orderService;
    private final RiskService riskService;
    private final MarketDataService marketDataService;

    public TradingController(AnalysisService analysisService,
                             OrderService orderService,
                             RiskService riskService,
                             MarketDataService marketDataService) {
        this.analysisService = analysisService;
        this.orderService = orderService;
        this.riskService = riskService;
        this.marketDataService = marketDataService;
    }

    @GetMapping("/signal/latest")
    public Signal latestSignal() {
        return analysisService.getLatestSignal();
    }

    @PostMapping("/order/buy")
    @ResponseStatus(HttpStatus.CREATED)
    public Order buy(@RequestBody OrderRequest request) {
        double price = marketDataService.getCurrentPrice(request.getSymbol());
        if (!riskService.validateTrade(request.getSymbol(), request.getQty(), price)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trade rejected by risk rules");
        }
        return orderService.buy(request);
    }

    @PostMapping("/order/sell")
    @ResponseStatus(HttpStatus.CREATED)
    public Order sell(@RequestBody OrderRequest request) {
        double price = marketDataService.getCurrentPrice(request.getSymbol());
        if (!riskService.validateTrade(request.getSymbol(), request.getQty(), price)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trade rejected by risk rules");
        }
        return orderService.sell(request);
    }

    @GetMapping("/orders")
    public List<Order> orders() {
        return orderService.allOrders();
    }

    @GetMapping("/positions")
    public List<Position> positions() {
        return orderService.openPositions();
    }

    @GetMapping("/risk/status")
    public Map<String, Object> riskStatus() {
        return riskService.currentStatus();
    }

    @PostMapping("/risk/config")
    public RiskParameters riskConfig(@RequestBody RiskParameters params) {
        riskService.updateParameters(params);
        return riskService.getParameters();
    }
}
