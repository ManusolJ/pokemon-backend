package com.poketeambuilder.entities;

import com.poketeambuilder.entities.compositeIDs.SearchMissId;

import java.time.Instant;

import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.PrePersist;

import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * A catalog search term that found nothing, counted per resource ({@code Pokemon},
 * {@code Move}...). Only the normalised term and the counts are kept: nothing identifies who
 * searched. Rows unseen for a while are purged by
 * {@link com.poketeambuilder.infrastructure.scheduling.SearchMissCleanupTask}.
 */
@Entity
@Getter
@Setter
@Builder
@Table(name = "search_miss")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SearchMiss {

    @EmbeddedId
    @EqualsAndHashCode.Include
    private SearchMissId id;

    @Builder.Default
    @Column(name = "miss_count", nullable = false)
    private Integer missCount = 1;

    @Column(name = "first_seen", nullable = false, updatable = false)
    private Instant firstSeen;

    @Column(name = "last_seen", nullable = false)
    private Instant lastSeen;

    /** Stamps both timestamps with the current instant before the first insert. */
    @PrePersist
    private void onCreate() {
        Instant now = Instant.now();
        this.firstSeen = now;
        this.lastSeen = now;
    }
}
