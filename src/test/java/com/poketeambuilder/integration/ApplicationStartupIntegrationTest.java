package com.poketeambuilder.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.context.ApplicationContext;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the whole application against the real schema, as a deploy would. The slice tests
 * (web layer with mocked services, JPA only) can all pass while a bean the full app needs
 * cannot be created; that once took the API down on deploy.
 */
@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(PostgresTestBase.DatabaseAvailable.class)
class ApplicationStartupIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        PostgresTestBase.registerDatasource(registry);
    }

    @Autowired private ApplicationContext context;

    @Test
    @DisplayName("The application context starts with every bean wired")
    void contextStarts() {
        assertThat(context.getBeanDefinitionCount()).isPositive();
    }
}
