package com.poketeambuilder.entities;

import java.time.Instant;
import java.time.LocalDate;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.BattleStyle;

import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Version;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.PrePersist;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * A format a team can be built for, such as "Champions Reg M-D Doubles". Managed by admins and
 * never deleted, so a team's format always exists. Whether it is upcoming, current or outdated
 * comes from {@link #startsOn} and {@link #endsOn}; see
 * {@link com.poketeambuilder.utils.enums.FormatStatus}.
 *
 * <p>{@link #version} goes up on every edit. Later checks record the version they ran against,
 * so a result is known to be stale once an admin changes the format.</p>
 */
@Entity
@Getter
@Setter
@Builder
@Table(name = "game_format")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameFormat {

    @Id
    @EqualsAndHashCode.Include
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Integer id;

    @Column(name = "name", nullable = false, unique = true, length = 80)
    private String name;

    @Column(name = "game", nullable = false, length = 16)
    private Game game;

    @Column(name = "battle_style", nullable = false, length = 8)
    private BattleStyle battleStyle;

    @Column(name = "showdown_id", length = 80)
    private String showdownId;

    @Column(name = "starts_on")
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    private void onCreate() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
