package com.poketeambuilder.configuration;

import com.poketeambuilder.controllers.AdminController;
import com.poketeambuilder.controllers.MoveController;
import com.poketeambuilder.controllers.CatalogController;
import com.poketeambuilder.controllers.PokemonController;
import com.poketeambuilder.controllers.TeamController;
import com.poketeambuilder.controllers.UserController;

import com.poketeambuilder.infrastructure.security.AuthEntryPoint;
import com.poketeambuilder.infrastructure.security.AuthenticatedUser;
import com.poketeambuilder.infrastructure.security.AuthAccessDeniedHandler;
import com.poketeambuilder.infrastructure.security.AuthRateLimitFilter;
import com.poketeambuilder.infrastructure.security.ClientAddressResolver;
import com.poketeambuilder.infrastructure.security.JwtAuthenticationFilter;
import com.poketeambuilder.infrastructure.security.SecurityErrorWriter;

import com.poketeambuilder.services.auth.JwtService;
import com.poketeambuilder.services.command.SeedLogCommandService;
import com.poketeambuilder.services.command.TeamCommandService;
import com.poketeambuilder.services.command.UserCommandService;
import com.poketeambuilder.services.query.AuditLogQueryService;
import com.poketeambuilder.services.query.UsageStatsQueryService;
import com.poketeambuilder.services.query.MoveQueryService;
import com.poketeambuilder.services.query.CatalogIndexQueryService;
import com.poketeambuilder.services.query.PokemonQueryService;
import com.poketeambuilder.services.query.SeedLogQueryService;
import com.poketeambuilder.services.query.TeamQueryService;
import com.poketeambuilder.services.query.UserQueryService;

import com.poketeambuilder.entities.SeedLog;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Exercises {@code SecurityConfig} against the real controller routes.
 *
 */
@WebMvcTest(controllers = {
    TeamController.class,
    UserController.class,
    AdminController.class,
    PokemonController.class,
    MoveController.class,
    CatalogController.class,
})
@Import({
    JwtService.class,
    CacheConfig.class,
    SecurityConfig.class,
    AuthEntryPoint.class,
    AuthRateLimitFilter.class,
    ClientAddressResolver.class,
    SecurityErrorWriter.class,
    AuthAccessDeniedHandler.class,
    JwtAuthenticationFilter.class,
})
@ActiveProfiles("test")
@EnableConfigurationProperties({ CorsProperties.class, JwtProperties.class, RateLimitProperties.class })
class SecurityRulesTest {

    private static final String EMPTY_FILTER = "{}";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private PokemonQueryService pokemonQueryService;
    @MockitoBean private TeamQueryService teamQueryService;
    @MockitoBean private TeamCommandService teamCommandService;
    @MockitoBean private UserQueryService userQueryService;
    @MockitoBean private UserCommandService userCommandService;
    @MockitoBean private SeedLogQueryService seedLogQueryService;
    @MockitoBean private SeedLogCommandService seedLogCommandService;
    @MockitoBean private AuditLogQueryService auditLogQueryService;
    @MockitoBean private UsageStatsQueryService usageStatsQueryService;
    @MockitoBean private MoveQueryService moveQueryService;
    @MockitoBean private CatalogIndexQueryService catalogIndexQueryService;
    @MockitoBean private UserDetailsService userDetailsService;

    @BeforeEach
    void stubSeedTrigger() {
        when(seedLogCommandService.triggerSeed(any(), any())).thenReturn(SeedLog.builder().id(1L).build());
    }

    @Nested
    @DisplayName("Public catalogue")
    class PublicCatalogue {

        @Test
        @DisplayName("The four read paths are reachable without a token")
        void catalogueReadsAreOpen() throws Exception {
            for (String path : new String[] { "filter", "id", "summaries", "count" }) {
                mockMvc.perform(post("/api/pokemon/" + path)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(EMPTY_FILTER))
                        .andExpect(status().isOk());
            }
        }

        @Test
        @DisplayName("Catalog reads by slug and the page index are open GETs that browsers and Cloudflare may cache")
        void catalogGetsAreOpenAndCacheable() throws Exception {
            for (String path : new String[] { "/api/pokemon/species/garchomp", "/api/moves/name/swords-dance", "/api/catalog/index" }) {
                mockMvc.perform(get(path))
                        .andExpect(status().isOk())
                        .andExpect(header().string("Cache-Control", "max-age=3600, public"));
            }
        }

        @Test
        @DisplayName("robots.txt is public and lets crawlers fetch the API the site's pages render from")
        void robotsTxtIsPublicAndAllowsCrawling() throws Exception {
            mockMvc.perform(get("/robots.txt"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Allow: /")));
        }

        @Test
        @DisplayName("Every response, errors included, asks search engines not to list it")
        void responsesAreNotIndexed() throws Exception {
            mockMvc.perform(get("/api/moves/name/swords-dance"))
                    .andExpect(header().string("X-Robots-Tag", "noindex"));
            mockMvc.perform(post("/api/teams/me/filter").contentType(MediaType.APPLICATION_JSON).content(EMPTY_FILTER))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string("X-Robots-Tag", "noindex"));
        }

        @Test
        @DisplayName("A path under the same prefix that isn't listed is not open")
        void unlistedPathsUnderTheSamePrefixAreClosed() throws Exception {
            mockMvc.perform(post("/api/pokemon/import")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(EMPTY_FILTER))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Public team reads are open; the rest of /api/teams is not")
        void onlyPublicTeamReadsAreOpen() throws Exception {
            mockMvc.perform(post("/api/teams/public/filter")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(EMPTY_FILTER))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/teams/me/filter")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(EMPTY_FILTER))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("A share link opens anonymously, but rotating one needs the owner signed in")
        void shareLinksAreReadOnlyForAnonymousCallers() throws Exception {
            mockMvc.perform(get("/api/teams/shared/00000000-0000-4000-8000-000000000000"))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/teams/1/share-link/rotate"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Authenticated routes")
    class AuthenticatedRoutes {

        @Test
        @DisplayName("Creating a team requires a token")
        void teamCreationRequiresAuthentication() throws Exception {
            mockMvc.perform(post("/api/teams")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(EMPTY_FILTER))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("The profile route requires a token")
        void profileRequiresAuthentication() throws Exception {
            mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());

            mockMvc.perform(get("/api/users/me").with(user(signedIn(2L, "ash", "ROLE_USER"))))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("Administration")
    class Administration {

        @Test
        @DisplayName("Anonymous callers get 401 from the admin routes")
        void adminRoutesRejectAnonymous() throws Exception {
            mockMvc.perform(post("/api/admin/seed")).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("A signed-in non-admin gets 403, not 401")
        void adminRoutesRejectOrdinaryUsers() throws Exception {
            mockMvc.perform(post("/api/admin/seed").with(user(signedIn(2L, "ash", "ROLE_USER"))))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("An admin reaches the seed trigger")
        void adminReachesTheSeedTrigger() throws Exception {
            mockMvc.perform(post("/api/admin/seed").with(user(signedIn(1L, "oak", "ROLE_ADMIN"))))
                    .andExpect(status().isAccepted());
        }

        @Test
        @DisplayName("Usage stats are for admins only, and the window is bounded")
        void usageStatsAreAdminOnly() throws Exception {
            mockMvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
            mockMvc.perform(get("/api/admin/stats").with(user(signedIn(2L, "ash", "ROLE_USER"))))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/stats").with(user(signedIn(1L, "oak", "ROLE_ADMIN"))))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/admin/stats").param("days", "365")
                            .with(user(signedIn(1L, "oak", "ROLE_ADMIN"))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("The nested admin routes on other resources are guarded too")
        void nestedAdminRoutesAreGuarded() throws Exception {
            mockMvc.perform(post("/api/users/admin/filter")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(EMPTY_FILTER)
                            .with(user(signedIn(2L, "ash", "ROLE_USER"))))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/teams/admin/1").with(user(signedIn(2L, "ash", "ROLE_USER"))))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/teams/admin/1").with(user(signedIn(1L, "oak", "ROLE_ADMIN"))))
                    .andExpect(status().isNoContent());
        }
    }

    /**
     * The principal the JWT filter installs. Controllers read the caller's id off it, so a plain
     * {@code user("ash")} principal would resolve to {@code null} there.
     */
    private static AuthenticatedUser signedIn(long id, String username, String role) {
        return new AuthenticatedUser(id, username, "", true, List.of(new SimpleGrantedAuthority(role)));
    }
}
