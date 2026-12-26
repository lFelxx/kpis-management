package com.fcastro.backend_kpis_management.characterization;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Compara un objeto contra src/test/resources/snapshots/&lt;name&gt;.json. Con -Dsnapshot.update=true lo reescribe. */
public final class Snapshot {

    private static final Path DIR = Path.of("src/test/resources/snapshots");
    private static final ObjectMapper MAPPER = Jackson2ObjectMapperBuilder.json()
            .featuresToEnable(SerializationFeature.INDENT_OUTPUT, SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    private Snapshot() {}

    public static void assertMatches(String name, Object actual) throws Exception {
        String json = MAPPER.writeValueAsString(actual);
        Path file = DIR.resolve(name + ".json");
        if (Boolean.getBoolean("snapshot.update")) {
            Files.createDirectories(DIR);
            Files.writeString(file, json + "\n", StandardCharsets.UTF_8);
            return;
        }
        if (!Files.exists(file)) {
            throw new AssertionError("Falta el snapshot " + file + " (generarlo con -Dsnapshot.update=true)");
        }
        JSONAssert.assertEquals(Files.readString(file, StandardCharsets.UTF_8), json, JSONCompareMode.STRICT);
    }
}
