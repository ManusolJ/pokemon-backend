package com.poketeambuilder.infrastructure.scheduling;

import com.poketeambuilder.services.command.SearchMissCommandService;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Daily purge of missed-search terms nobody has searched for in a while, so the table
 * reflects what people look for now.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchMissCleanupTask {

    private final SearchMissCommandService searchMissCommandService;

    @Scheduled(cron = "0 30 3 * * *")
    public void purgeStaleSearchMisses() {
        try {
            int removed = searchMissCommandService.purgeStale();
            log.info("Purged {} stale missed-search terms", removed);
        } catch (Exception e) {
            log.error("Failed to purge stale missed-search terms", e);
        }
    }
}
