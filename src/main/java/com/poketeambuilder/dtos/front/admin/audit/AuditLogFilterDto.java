package com.poketeambuilder.dtos.front.admin.audit;

import com.poketeambuilder.interfaces.FilterDtoInterface;

import java.time.Instant;

import lombok.Getter;

/**
 * Filter payload for the admin audit-log listing. {@code actorId} matches exactly and follows an
 * account across renames, unlike the username filters.
 */
@Getter
public class AuditLogFilterDto implements FilterDtoInterface {

    private Long id;

    private Long actorId;

    private String username;

    private String usernameExact;

    private String action;

    private String entity;

    private String entityId;

    private Instant dateFrom;

    private Instant dateTo;
}
