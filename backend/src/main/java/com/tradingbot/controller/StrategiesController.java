package com.tradingbot.controller;

import com.tradingbot.catalog.StrategyCatalogService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/strategies")
public class StrategiesController {

    private final StrategyCatalogService strategyCatalogService;

    public StrategiesController(StrategyCatalogService strategyCatalogService) {
        this.strategyCatalogService = strategyCatalogService;
    }

    /**
     * Marketplace browse: optional text search and max monthly price (0 = free only, like p_max=0).
     */
    @GetMapping
    public Map<String, Object> list(
            @RequestParam(required = false) String q,
            @RequestParam(name = "pmax", required = false) Double pmax
    ) {
        List<Map<String, Object>> rows = strategyCatalogService.search(q, pmax).stream()
                .map(strategyCatalogService::summarize)
                .collect(Collectors.toList());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("strategies", rows);
        m.put("count", rows.size());
        return m;
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable String id) {
        return strategyCatalogService.fullDetail(id);
    }
}
