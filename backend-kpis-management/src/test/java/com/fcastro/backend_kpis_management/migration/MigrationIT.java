package com.fcastro.backend_kpis_management.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.images.builder.Transferable;

import com.fcastro.backend_kpis_management.BackendKpisManagementApplication;

/**
 * Prueba la migración Flyway sobre el volcado REAL de producción (esquema {@code mysql} de MySQL 8.4).
 * El volcado se lee de KPIS_DUMP_PATH y nunca se copia al repo; sin la variable la prueba se salta.
 */
@EnabledIfEnvironmentVariable(named = "KPIS_DUMP_PATH", matches = ".+")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MigrationIT {

    private static final String DB = "kpis_management";
    private static final String PASS = "test";

    private static MySQLContainer<?> mysql;
    private static final Map<String, Long> filasAntes = new LinkedHashMap<>();
    private static final Map<String, Long> duplicados = new LinkedHashMap<>();
    /** V3 borra roles/user_roles (el rol pasa a users.role) y V2 store_metrics. */
    private static final List<String> BORRADAS = List.of("store_metrics", "roles", "user_roles");
    private static long asesoresActivosAntes;

    @BeforeAll
    static void cargarDump() throws Exception {
        mysql = new MySQLContainer<>("mysql:8.4").withDatabaseName(DB).withUsername("kpis").withPassword(PASS);
        mysql.start();

        // El volcado apunta al esquema `mysql`; aquí se carga en kpis_management reescribiéndolo en memoria.
        String dump = Files.readString(Path.of(System.getenv("KPIS_DUMP_PATH")), StandardCharsets.UTF_8)
                .replaceAll("(?m)^USE `?mysql`?;\s*$", "")
                .replace("`mysql`.", "");
        mysql.copyFileToContainer(Transferable.of(dump.getBytes(StandardCharsets.UTF_8)), "/tmp/dump.sql");
        var res = mysql.execInContainer("sh", "-c",
                "mysql -uroot -p" + PASS + " --default-character-set=utf8mb4 " + DB + " < /tmp/dump.sql");
        assertThat(res.getExitCode()).as(res.getStderr()).isZero();

        try (Connection c = conexion(); Statement st = c.createStatement()) {
            for (String t : tablas(c)) {
                filasAntes.put(t, contar(st, "SELECT COUNT(*) FROM `" + t + "`"));
            }
            for (String t : List.of("monthly_goal", "monthly_summary")) {
                duplicados.put(t, contar(st, "SELECT COUNT(*) - (SELECT COUNT(*) FROM "
                        + "(SELECT 1 FROM `" + t + "` GROUP BY adviser_id, year, month) x) FROM `" + t + "`"));
            }
            asesoresActivosAntes = contar(st, "SELECT COUNT(*) FROM advisers WHERE active = 1");
        }
    }

    @AfterAll
    static void parar() {
        if (mysql != null) mysql.stop();
    }

    @Test
    @Order(1)
    void migrar_sobreDumpDeProduccion_conservaFilas() throws Exception {
        // Misma configuración que application.properties; el contexto se prueba en los otros tests
        // porque AdminInitializer siembra usuario/app_config y alteraría los conteos.
        Flyway.configure().dataSource(mysql.getJdbcUrl(), mysql.getUsername(), PASS)
                .baselineOnMigrate(true).baselineVersion("1")
                .placeholders(Map.of("adminuser", "admin")).load().migrate();

        try (Connection c = conexion(); Statement st = c.createStatement()) {
            List<String> despues = tablas(c);
            assertThat(despues).doesNotContainAnyElementsOf(BORRADAS);
            for (var e : filasAntes.entrySet()) {
                if (BORRADAS.contains(e.getKey())) continue;
                long esperado = e.getValue() - duplicados.getOrDefault(e.getKey(), 0L);
                assertThat(contar(st, "SELECT COUNT(*) FROM `" + e.getKey() + "`"))
                        .as("filas de " + e.getKey()).isEqualTo(esperado);
            }
        }
    }

    @Test
    @Order(2)
    void v3_asignaLaEstacionATodo() throws Exception {
        try (Connection c = conexion(); Statement st = c.createStatement()) {
            assertThat(contar(st, "SELECT COUNT(*) FROM store s JOIN zone z ON z.id = s.zone_id "
                    + "WHERE s.code = '036' AND s.name = 'La Estación' AND z.name = 'Central'")).isEqualTo(1);
            for (String t : List.of("advisers", "budget_template", "weekly_schedule", "weekly_top_product",
                    "schedule_config", "shift_templates")) {
                assertThat(contar(st, "SELECT COUNT(*) FROM `" + t + "` x JOIN store s ON s.id = x.store_id "
                        + "WHERE s.code = '036'"))
                        .as("filas de " + t + " en La Estación")
                        .isEqualTo(contar(st, "SELECT COUNT(*) FROM `" + t + "`"));
            }
            assertThat(contar(st, "SELECT COUNT(*) FROM advisers WHERE status = 'ACTIVE'")).isEqualTo(asesoresActivosAntes);
            assertThat(contar(st, "SELECT COUNT(*) FROM advisers WHERE status NOT IN ('ACTIVE', 'INACTIVE')")).isZero();

            assertThat(contar(st, "SELECT COUNT(*) FROM users WHERE username = 'admin' AND role = 'PLATFORM_ADMIN' "
                    + "AND store_id IS NULL")).isEqualTo(1);
            assertThat(contar(st, "SELECT COUNT(*) FROM users u JOIN store s ON s.id = u.store_id "
                    + "WHERE u.role = 'STORE_ADMIN' AND s.code = '036'"))
                    .isEqualTo(contar(st, "SELECT COUNT(*) FROM users WHERE username <> 'admin'"));
            assertThat(contar(st, "SELECT COUNT(*) FROM app_config WHERE "
                    + "(config_key = 'commission.base_pct' AND config_value = '1.2') "
                    + "OR (config_key = 'commission.threshold_pct' AND config_value = '80')")).isEqualTo(2);
        }
    }

    @Test
    @Order(3)
    void segundoArranque_noReaplicaMigraciones() throws Exception {
        arrancar().close();
        arrancar().close();

        try (Connection c = conexion(); Statement st = c.createStatement()) {
            assertThat(contar(st, "SELECT COUNT(*) FROM flyway_schema_history WHERE version IS NOT NULL"))
                    .isEqualTo(contar(st, "SELECT COUNT(DISTINCT version) FROM flyway_schema_history"));
            assertThat(contar(st, "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 0")).isZero();
        }
    }

    @Test
    @Order(4)
    void validate_pasa() {
        try (ConfigurableApplicationContext ctx = arrancar()) {
            assertThat(ctx.getEnvironment().getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
            assertThat(ctx.isRunning()).isTrue();
        }
    }

    private static ConfigurableApplicationContext arrancar() {
        return SpringApplication.run(BackendKpisManagementApplication.class,
                "--server.port=0",
                "--spring.datasource.url=" + mysql.getJdbcUrl(),
                "--spring.datasource.username=" + mysql.getUsername(),
                "--spring.datasource.password=" + PASS,
                "--jwt.secret=dGVzdFNlY3JldEtleUZvclRlc3RpbmdPbmx5MTIzNDU2Nzg=",
                "--app.admin.password=solo-para-esta-prueba");
    }

    private static Connection conexion() throws SQLException {
        return DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), PASS);
    }

    private static List<String> tablas(Connection c) throws SQLException {
        List<String> r = new ArrayList<>();
        try (ResultSet rs = c.createStatement().executeQuery(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = '" + DB
                        + "' AND table_name <> 'flyway_schema_history' ORDER BY 1")) {
            while (rs.next()) r.add(rs.getString(1));
        }
        return r;
    }

    private static long contar(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
