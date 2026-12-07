package com.poketeambuilder.utils.http;

import java.time.Duration;

import org.springframework.http.CacheControl;

/**
 * Caching for public catalog reads served over GET. Catalog data only changes when the seed runs,
 * so browsers and Cloudflare may keep a copy for an hour.
 */
public final class CatalogCacheControl {

    private static final Duration MAX_AGE = Duration.ofHours(1);

    private CatalogCacheControl() {
    }

    /** {@code Cache-Control: max-age=3600, public}. */
    public static CacheControl publicCatalog() {
        return CacheControl.maxAge(MAX_AGE).cachePublic();
    }
}
