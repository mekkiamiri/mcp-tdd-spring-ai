package io.github.mekkiamiri.toolchoice.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.mekkiamiri.toolchoice.domain.Cassette;
import io.github.mekkiamiri.toolchoice.domain.CatalogFingerprint;
import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.domain.Recording;

class CassetteStoreTest {

    @TempDir
    Path directory;

    static final CatalogFingerprint V1 = new CatalogFingerprint("ab".repeat(32));

    @Test
    void a_missing_cassette_is_empty() {
        assertThat(new CassetteStore(directory).read("RefundTest").requests()).isEmpty();
    }

    @Test
    void the_round_trip_loses_nothing() {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("ticket_number", "B-2026-0042");
        arguments.put("seats", 2);
        Recording recording = new Recording(V1, "claude-haiku-5-5", LocalDate.of(2026, 12, 14),
                List.of(Choice.tool("refund_ticket", arguments), Choice.none("I cannot \"refund\".")));
        Cassette cassette = Cassette.empty().with("I'm sick.", recording);
        CassetteStore store = new CassetteStore(directory.resolve("choices"));

        store.write("RefundTest", cassette);

        assertThat(store.read("RefundTest")).isEqualTo(cassette);
        assertThat(store.file("RefundTest")).isEqualTo(directory.resolve("choices/RefundTest.json"));
    }

    @Test
    void the_file_is_readable_and_stable() throws IOException {
        Recording recording = new Recording(V1, "m", LocalDate.of(2026, 12, 14),
                List.of(Choice.tool("search_match", Map.of("competition", "cup"))));
        CassetteStore store = new CassetteStore(directory);
        store.write("T", Cassette.empty().with("b", recording).with("a", recording));
        String first = Files.readString(directory.resolve("T.json"));
        store.write("T", store.read("T"));

        assertThat(Files.readString(directory.resolve("T.json"))).isEqualTo(first);
        assertThat(first).contains("\"fingerprint\" : \"" + V1.value() + "\"").contains("\"date\" : \"2026-12-14\"")
                .contains("\"tool\" : \"search_match\"").endsWith("\n");
        assertThat(first.indexOf("\"a\"")).isLessThan(first.indexOf("\"b\""));
    }
}
