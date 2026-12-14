package com.poketeambuilder.entities;

import java.time.Instant;

import jakarta.persistence.Id;
import jakarta.persistence.Version;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.PrePersist;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * A user-owned team of up to six {@link TeamPokemon}, public or private. {@link #slug} is a
 * random UUID that works as a read-only share link: anyone holding it can view the team,
 * private or not. The owner can rotate it to revoke links already handed out, and it rotates
 * on its own when a public team (whose slug was on show in the public listing) goes private.
 * {@link #likeCount} is denormalised from {@link TeamLike} so listings don't need an aggregate
 * query. A database trigger owns it; the mapping is read-only after insert so saving a team
 * loaded before a like can't write a stale count back.
 *
 * <p>{@link #version} is the optimistic-lock counter. Clients send back the version they read,
 * so an edit based on an outdated copy (another tab, another device) is refused instead of
 * silently overwriting the newer state - visibility included.</p>
 */
@Entity
@Getter
@Setter
@Builder
@Table(name = "team")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Team {
    
    @Id
    @EqualsAndHashCode.Include
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser owner;

    @NotBlank
    @Size(max = 50)
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Builder.Default
    @Column(name = "is_public", nullable = false)
    private Boolean isPublic = false;

    /** The format the team is built for, or {@code null} for a Free build. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "format_id")
    private GameFormat format;

    @Size(max = 10000)
    @Column(name = "strategy", columnDefinition = "TEXT")
    private String strategy;

    @Size(max = 36)
    @Column(name = "share_slug", unique = true, length = 36)
    private String slug;

    @Builder.Default
    @Column(name = "like_count", nullable = false, updatable = false)
    private Integer likeCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /** Sets {@link #createdAt} and {@link #updatedAt} to the current instant before the first insert. */
    @PrePersist
    private void onCreate() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    /** Refreshes {@link #updatedAt} before every update. */
    @PreUpdate
    private void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
