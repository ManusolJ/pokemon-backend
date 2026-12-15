package com.poketeambuilder.services.query;

import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto;
import com.poketeambuilder.dtos.front.admin.stats.DailyUsageDto;
import com.poketeambuilder.dtos.front.admin.stats.UsageTotalsDto;
import com.poketeambuilder.dtos.front.admin.stats.PokemonUsageDto;

import com.poketeambuilder.mappers.implementation.SearchMissMapper;

import com.poketeambuilder.utils.enums.UserRole;

import com.poketeambuilder.repositories.TeamRepository;
import com.poketeambuilder.repositories.UserRepository;
import com.poketeambuilder.repositories.TeamLikeRepository;
import com.poketeambuilder.repositories.SearchMissRepository;
import com.poketeambuilder.repositories.TeamPokemonRepository;
import com.poketeambuilder.repositories.RefreshTokenRepository;

import com.poketeambuilder.infrastructure.exceptions.InvalidInputException;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Site usage for the admin dashboard, counted from the app's own tables: registrations, teams,
 * likes, signed-in activity, the most used Pokémon and searches that found nothing. Nothing is
 * tracked in the browser for this, so ad blockers don't skew it. Days are UTC.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsageStatsQueryService {

    public static final int MAX_DAYS = 90;

    private static final int TOP_POKEMON = 10;
    private static final int TOP_MISSED_SEARCHES = 20;

    private static final Sort MOST_MISSED_FIRST =
            Sort.by(Sort.Order.desc("missCount"), Sort.Order.desc("lastSeen"));

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamLikeRepository teamLikeRepository;
    private final SearchMissRepository searchMissRepository;
    private final TeamPokemonRepository teamPokemonRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SearchMissMapper searchMissMapper;

    /** Usage over the last {@code days} days (1 to {@link #MAX_DAYS}), today included. */
    public UsageStatsDto stats(int days) {
        if (days < 1 || days > MAX_DAYS) {
            throw new InvalidInputException("days must be between 1 and " + MAX_DAYS);
        }
        Instant now = Instant.now();
        LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        LocalDate firstDay = today.minusDays(days - 1L);
        Instant since = firstDay.atStartOfDay(ZoneOffset.UTC).toInstant();

        UsageTotalsDto totals = new UsageTotalsDto(
                userRepository.countByDeletedAtIsNull(),
                teamRepository.count(),
                teamRepository.countByIsPublicTrue(),
                teamLikeRepository.count());

        List<DailyUsageDto> daily = dailySeries(firstDay, today,
                countPerDay(userRepository.findCreatedAtSince(since)),
                countPerDay(teamRepository.findCreatedAtSince(since)),
                countPerDay(teamLikeRepository.findCreatedAtSince(since)));

        List<PokemonUsageDto> topPokemon = teamPokemonRepository
                .findMostUsedPokemon(PageRequest.of(0, TOP_POKEMON))
                .stream()
                .map(usage -> new PokemonUsageDto(usage.getPokemonId(), usage.getName(), usage.getTeams()))
                .toList();

        return new UsageStatsDto(
                now,
                days,
                totals,
                refreshTokenRepository.countUsersIssuedTokensSince(now.minus(1, ChronoUnit.DAYS), UserRole.ADMIN),
                refreshTokenRepository.countUsersIssuedTokensSince(now.minus(7, ChronoUnit.DAYS), UserRole.ADMIN),
                teamRepository.countEditedSince(since),
                daily,
                topPokemon,
                searchMissRepository
                        .findByLastSeenGreaterThanEqual(since, PageRequest.of(0, TOP_MISSED_SEARCHES, MOST_MISSED_FIRST))
                        .stream()
                        .map(searchMissMapper::toReadDto)
                        .toList());
    }

    /** How many of {@code instants} fall on each UTC day. */
    static Map<LocalDate, Long> countPerDay(List<Instant> instants) {
        return instants.stream().collect(Collectors.groupingBy(
                instant -> LocalDate.ofInstant(instant, ZoneOffset.UTC), Collectors.counting()));
    }

    /** One entry per day from {@code first} to {@code last}, with 0 for days without activity. */
    static List<DailyUsageDto> dailySeries(LocalDate first, LocalDate last, Map<LocalDate, Long> registrations,
                                           Map<LocalDate, Long> teams, Map<LocalDate, Long> likes) {
        List<DailyUsageDto> series = new ArrayList<>();
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            series.add(new DailyUsageDto(day,
                    registrations.getOrDefault(day, 0L),
                    teams.getOrDefault(day, 0L),
                    likes.getOrDefault(day, 0L)));
        }
        return series;
    }
}
