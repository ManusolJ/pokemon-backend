package com.poketeambuilder.controllers;

import com.poketeambuilder.entities.SeedLog;

import com.poketeambuilder.dtos.front.admin.seed.SeedLogReadDto;
import com.poketeambuilder.dtos.front.admin.seed.SeedLogFilterDto;
import com.poketeambuilder.dtos.front.admin.audit.AuditLogReadDto;
import com.poketeambuilder.dtos.front.admin.audit.AuditLogFilterDto;
import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto;

import com.poketeambuilder.infrastructure.security.AuthenticatedUser;

import com.poketeambuilder.services.query.SeedLogQueryService;
import com.poketeambuilder.services.query.AuditLogQueryService;
import com.poketeambuilder.services.command.SeedLogCommandService;
import com.poketeambuilder.services.query.UsageStatsQueryService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import lombok.RequiredArgsConstructor;

/**
 * Admin-only operations rooted at {@code /api/admin}.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
public class AdminController {

    private final SeedLogCommandService seedService;
    private final SeedLogQueryService seedLogQueryService;
    private final AuditLogQueryService auditLogQueryService;
    private final UsageStatsQueryService usageStatsQueryService;

    /**
     * Fire-and-poll: commits a RUNNING seed log, dispatches the pipeline on a background
     * thread, and returns 202 Accepted with the log row immediately.
     */
    @PostMapping("/seed")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SeedLogReadDto> triggerSeed(@AuthenticationPrincipal AuthenticatedUser user) {
        SeedLog seedLog = seedService.triggerSeed(user.getId(), user.getUsername());
        SeedLogReadDto seedLogReadDto = seedLogQueryService.findById(seedLog.getId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(seedLogReadDto);
    }

    /** Paged seed-log listing for the admin dashboard. */
    @PostMapping("/seed-logs/filter")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<SeedLogReadDto>> getSeedLogs(
            @PageableDefault(page = 0, size = 20, sort = "id", direction = Direction.DESC) Pageable pageable,
            @Valid @RequestBody SeedLogFilterDto filter) {
        Page<SeedLogReadDto> page = seedLogQueryService.filterEntities(filter, pageable);
        return ResponseEntity.ok(page);
    }

    /** Paged audit-log listing for the admin dashboard. */
    @PostMapping("/audit-logs/filter")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AuditLogReadDto>> getAuditLogs(
            @PageableDefault(page = 0, size = 20, sort = "id", direction = Direction.DESC) Pageable pageable,
            @Valid @RequestBody AuditLogFilterDto filter) {
        Page<AuditLogReadDto> page = auditLogQueryService.filterEntities(filter, pageable);
        return ResponseEntity.ok(page);
    }

    /** Site usage over the last {@code days} days (UTC), counted from the app's own tables. */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsageStatsDto> getUsageStats(
            @RequestParam(defaultValue = "30") @Min(1) @Max(UsageStatsQueryService.MAX_DAYS) int days) {
        return ResponseEntity.ok(usageStatsQueryService.stats(days));
    }
}
