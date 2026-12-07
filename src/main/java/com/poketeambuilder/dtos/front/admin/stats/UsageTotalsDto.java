package com.poketeambuilder.dtos.front.admin.stats;

/** All-time totals. {@code users} excludes deleted accounts. */
public record UsageTotalsDto(
    long users,
    long teams,
    long publicTeams,
    long likes
) {}
