package com.poketeambuilder.dtos.front.team.details;

import java.util.List;
import java.time.Instant;

import com.poketeambuilder.dtos.front.user.UserSummaryDto;
import com.poketeambuilder.dtos.front.format.GameFormatSummaryDto;

/**
 * Compact team projection for listings. Carries only the six sprite URLs instead of the full
 * roster, keeping payloads small for browse / search endpoints.
 */
public record TeamSummaryDto(
    long id,
    String name,
    String slug,
    boolean isPublic,
    GameFormatSummaryDto format,
    Integer likeCount,
    Instant createdAt,
    Instant updatedAt,
    long version,
    UserSummaryDto owner,
    List<String> pokemonSprites,
    Boolean likedByCurrentUser
) {

    /** Copy with the sprite strip and per-viewer like flag filled in; see {@link TeamReadDto#withRosterAndLike}. */
    public TeamSummaryDto withSpritesAndLike(List<String> sprites, boolean liked) {
        return new TeamSummaryDto(id, name, slug, isPublic, format, likeCount, createdAt, updatedAt, version, owner, sprites, liked);
    }
}
