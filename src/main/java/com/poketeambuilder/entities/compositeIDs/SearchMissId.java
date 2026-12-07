package com.poketeambuilder.entities.compositeIDs;

import java.io.Serial;
import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Composite identifier for {@link com.poketeambuilder.entities.SearchMiss}. Field order
 * mirrors the database primary key {@code (resource, term)}.
 */
@Getter
@Setter
@Embeddable
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class SearchMissId implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Column(name = "resource", nullable = false, length = 20)
    private String resource;

    @Column(name = "term", nullable = false, length = 50)
    private String term;
}
