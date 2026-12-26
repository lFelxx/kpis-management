package com.fcastro.backend_kpis_management.characterization;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** @Transactional (rollback) evita choques de PK al recargar el fixture en el contexto compartido. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/la_estacion_2026_11.sql")
@Import(TestClockConfig.class)
abstract class CharacterizationTestBase {

    @Autowired TestClockConfig.FixedDayClock clock;

    @BeforeEach
    void defaultToday() {
        clock.setDay(LocalDate.of(2026, 11, 20));
    }
}
