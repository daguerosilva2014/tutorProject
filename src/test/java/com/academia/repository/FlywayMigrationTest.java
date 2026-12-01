package com.academia.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class FlywayMigrationTest {
    private static final String LATEST_VERSION = "14";

    @Autowired Flyway flyway;

    @Test
    void allMigrationsApplyOnEmptyPostgresDatabase() {
        MigrationInfo[] applied = flyway.info().applied();

        assertEquals(0, flyway.info().pending().length);
        assertTrue(Arrays.stream(applied).allMatch(migration -> migration.getState() == MigrationState.SUCCESS));
        assertEquals(LATEST_VERSION, flyway.info().current().getVersion().getVersion());
    }
}
