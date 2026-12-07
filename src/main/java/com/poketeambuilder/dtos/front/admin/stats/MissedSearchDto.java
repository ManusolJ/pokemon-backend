package com.poketeambuilder.dtos.front.admin.stats;

import java.time.Instant;

/** A catalog search term that found nothing, and how often. */
public record MissedSearchDto(
    String resource,
    String term,
    long count,
    Instant lastSeen
) {}
