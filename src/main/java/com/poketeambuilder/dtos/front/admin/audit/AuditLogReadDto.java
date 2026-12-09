package com.poketeambuilder.dtos.front.admin.audit;

import java.time.Instant;

/**
 * One audit entry. {@code actorId} identifies who acted even after a rename or the account's
 * deletion; it is {@code null} only on entries older than the column. {@code username} is the
 * name the actor had when the entry was written.
 */
public record AuditLogReadDto(
    long id,
    Long actorId,
    String username,
    String action,
    String entity,
    String entityId,
    String details,
    Instant createdAt
) {}