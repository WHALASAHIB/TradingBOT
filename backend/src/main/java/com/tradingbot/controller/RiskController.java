package com.tradingbot.controller;

import com.tradingbot.model.RiskParameters;
import com.tradingbot.service.RiskService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/risk")
public class RiskController {
    private final RiskService riskService;
    public RiskController(RiskService riskService) { this.riskService = riskService; }

    @GetMapping("/status")
    public Map<String, Object> status() { return riskService.status(); }

    @PostMapping("/config")
    public RiskParameters config(@RequestBody RiskParameters params) {
        riskService.update(params);
        return riskService.getParams();
    }
}
