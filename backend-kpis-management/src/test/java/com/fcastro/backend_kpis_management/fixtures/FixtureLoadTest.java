package com.fcastro.backend_kpis_management.fixtures;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Sql("/fixtures/la_estacion_2026_11.sql")
@Transactional // rollback: si no, el fixture queda en la BD compartida y contamina otros tests
class FixtureLoadTest {

    @Autowired JdbcTemplate jdbc;

    @Test
    void fixture_carga_en_h2() {
        assertThat(jdbc.queryForObject("select count(*) from advisers", Integer.class)).isEqualTo(12);
        assertThat(jdbc.queryForObject("select count(*) from daily_budget_distribution", Integer.class)).isEqualTo(30);
        assertThat(jdbc.queryForObject("select count(*) from sales", Integer.class)).isPositive();
    }
}
