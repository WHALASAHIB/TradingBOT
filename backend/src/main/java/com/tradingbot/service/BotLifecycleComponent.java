package com.tradingbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.time.Instant;

@Component
public class BotLifecycleComponent {
    private static final Logger log = LoggerFactory.getLogger(BotLifecycleComponent.class);

    @Scheduled(fixedRate = 3_600_000)
    public void heartbeat() {
        log.info("[HEARTBEAT] Bot alive at {}", Instant.now());
    }

    @PreDestroy
    public void onShutdown() {
        log.info("[SHUTDOWN] Graceful stop: in-memory H2 state is not persisted in this demo build.");
    }
}
