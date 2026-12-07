package com.poketeambuilder.dtos.front.admin.stats;

import java.time.LocalDate;

/** What happened on one UTC day. */
public record DailyUsageDto(
    LocalDate day,
    long registrations,
    long teamsCreated,
    long likes
) {}
