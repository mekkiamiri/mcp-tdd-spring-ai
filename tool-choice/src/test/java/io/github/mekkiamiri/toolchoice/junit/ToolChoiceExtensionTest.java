package io.github.mekkiamiri.toolchoice.junit;

import static io.github.mekkiamiri.toolchoice.assertj.ChoiceAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.testkit.engine.EventConditions.event;
import static org.junit.platform.testkit.engine.EventConditions.finishedSuccessfully;
import static org.junit.platform.testkit.engine.EventConditions.finishedWithFailure;
import static org.junit.platform.testkit.engine.EventConditions.test;
import static org.junit.platform.testkit.engine.TestExecutionResultConditions.message;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import io.github.mekkiamiri.toolchoice.domain.Cassette;
import io.github.mekkiamiri.toolchoice.domain.CatalogFingerprint;
import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.domain.Recording;
import io.github.mekkiamiri.toolchoice.mcp.CatalogReader;
import io.github.mekkiamiri.toolchoice.mcp.WitnessServer;
import io.github.mekkiamiri.toolchoice.model.Model;
import io.github.mekkiamiri.toolchoice.model.ModelContext;
import io.github.mekkiamiri.toolchoice.model.ModelFactory;
import io.github.mekkiamiri.toolchoice.storage.CassetteStore;
import tools.jackson.databind.json.JsonMapper;

class ToolChoiceExtensionTest {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final String SICK = "I'm sick, ticket B-2026-0042.";
    static final Choice GOOD = Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0042"));
    static final Choice REFUSAL = Choice.none("I cannot refund this ticket.");
    static final String CATALOG_V1 = """
            {"tools":[{"name":"refund_ticket","description":"Refunds a purchased ticket.",
              "inputSchema":{"type":"object","properties":{"ticket_number":{"type":"string"}}}}]}""";

    static final List<Choice> SCRIPT = new ArrayList<>();
    static final AtomicInteger CREATIONS = new AtomicInteger();
    static final AtomicInteger EXECUTED_CALLS = new AtomicInteger();
    static final AtomicBoolean CALL_WITNESS = new AtomicBoolean();
    static volatile ModelContext lastContext;

    @TempDir
    Path directory;

    WitnessServer server;
    CatalogFingerprint fingerprint;

    @BeforeEach
    void start() {
        server = WitnessServer.start(JSON.readTree(CATALOG_V1));
        fingerprint = CatalogFingerprint.of(new CatalogReader(server.url()).tools());
        SCRIPT.clear();
        CREATIONS.set(0);
        EXECUTED_CALLS.set(0);
        CALL_WITNESS.set(false);
        lastContext = null;
    }

    @AfterEach
    void stop() {
        server.close();
    }

    @Test
    void in_replay_a_cassette_that_meets_the_threshold_passes_without_creating_a_model() {
        record(fingerprint, List.of(GOOD, GOOD, GOOD, GOOD, REFUSAL));

        run("replay", RefundExample.class).testEvents()
                .assertThatEvents().haveExactly(1, event(test("the_sick_fan_is_refunded"), finishedSuccessfully()));

        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void in_replay_a_changed_catalog_makes_the_cassette_stale_without_a_model() {
        record(new CatalogFingerprint("0".repeat(64)), Collections.nCopies(5, GOOD));

        run("replay", RefundExample.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("the_sick_fan_is_refunded"), finishedWithFailure(
                        message(m -> m.startsWith("stale cassette for \"" + SICK + "\"")
                                && m.contains("recorded fingerprint 000000000000, current catalog " + fingerprint.abbreviated())))));

        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void without_a_mode_replay_applies_and_a_missing_request_is_reported() {
        run(null, RefundExample.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("the_sick_fan_is_refunded"),
                        finishedWithFailure(message(m -> m.startsWith("no choice recorded for \"" + SICK)))));
        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void in_live_mode_a_missed_threshold_fails_with_the_choices_and_the_answer_without_writing_a_cassette() {
        SCRIPT.addAll(Collections.nCopies(5, REFUSAL));

        run("live", RefundExample.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("the_sick_fan_is_refunded"), finishedWithFailure(message(m -> m.contains("obtained: 0 out of 5")
                        && m.contains("1. no tool: \"I cannot refund this ticket.\"")
                        && m.contains("mode live, model scripted-model, catalog " + fingerprint.abbreviated()
                                + ", tools/call received by the witness: 0")))));

        assertThat(CREATIONS).hasValue(1);
        assertThat(Files.exists(directory.resolve("RefundExample.json"))).isFalse();
    }

    @Test
    void in_live_mode_the_model_talks_to_the_witness_and_never_to_the_real_server() {
        SCRIPT.addAll(Collections.nCopies(5, GOOD));
        CALL_WITNESS.set(true);

        run("live", RefundExample.class).testEvents().assertThatEvents()
                .haveExactly(1, event(test("the_sick_fan_is_refunded"), finishedSuccessfully()));

        assertThat(lastContext.witnessServer()).isNotEqualTo(server.url());
        assertThat(lastContext.system()).isEqualTo("You are the club's ticketing assistant.");
        assertThat(lastContext.modelName()).isEqualTo("scripted-model");
        assertThat(lastContext.budget()).isEqualTo(0.25);
        assertThat(EXECUTED_CALLS).hasValue(5);
        assertThat(server.toolCalls()).isZero();
    }

    @Test
    void in_record_mode_the_cassette_is_written_with_the_current_fingerprint() {
        SCRIPT.addAll(List.of(GOOD, GOOD, GOOD, GOOD, GOOD));

        run("record", RefundExample.class).testEvents().assertThatEvents()
                .haveExactly(1, event(test("the_sick_fan_is_refunded"), finishedSuccessfully()));

        Cassette cassette = new CassetteStore(directory).read("RefundExample");
        Recording recording = cassette.requests().get(SICK);
        assertThat(recording.fingerprint()).isEqualTo(fingerprint);
        assertThat(recording.model()).isEqualTo("scripted-model");
        assertThat(recording.date()).isEqualTo(LocalDate.now());
        assertThat(recording.choices()).hasSize(5).containsOnly(GOOD);
    }

    @Test
    void in_record_mode_the_other_requests_of_the_cassette_are_kept() {
        record(fingerprint, List.of(REFUSAL), "other request");
        SCRIPT.addAll(Collections.nCopies(5, GOOD));

        run("record", RefundExample.class);

        assertThat(new CassetteStore(directory).read("RefundExample").requests())
                .containsKeys("other request", SICK);
    }

    @Test
    void the_run_log_keeps_each_live_run() throws Exception {
        SCRIPT.addAll(Collections.nCopies(5, GOOD));
        CALL_WITNESS.set(true);
        Path log = directory.resolve("log/runs.jsonl");

        runWithLog("live", log);
        runWithLog("live", log);

        List<String> lines = Files.readAllLines(log);
        assertThat(lines).hasSize(2);
        assertThat(JSON.readTree(lines.getFirst()).path("request").asString()).isEqualTo(SICK);
        assertThat(JSON.readTree(lines.getFirst()).path("mode").asString()).isEqualTo("live");
        assertThat(JSON.readTree(lines.getFirst()).path("compliant").asInt()).isEqualTo(5);
        assertThat(JSON.readTree(lines.getFirst()).path("witness_tools_call").asInt()).isEqualTo(5);
        assertThat(JSON.readTree(lines.getFirst()).path("choices")).hasSize(5);
    }

    @Test
    void an_unknown_mode_fails_the_test() {
        run("real", RefundExample.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("the_sick_fan_is_refunded"),
                        finishedWithFailure(message(m -> m.endsWith(": unknown mode: real (replay, live or record)")))));
    }

    @Test
    void without_a_server_the_test_fails_and_says_what_to_do() {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(RefundExample.class))
                .configurationParameter("toolchoice.testkit", "yes").configurationParameter("toolchoice.server", " ")
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("the_sick_fan_is_refunded"),
                        finishedWithFailure(message(m -> m.endsWith(": no MCP server: set "
                                + "@ToolChoice(server = \"…\") or -Dtoolchoice.server")))));
    }

    @Test
    void the_server_of_the_annotation_is_the_default() {
        SCRIPT.addAll(Collections.nCopies(5, GOOD));
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(AnnotatedServerExample.class))
                .configurationParameter("toolchoice.testkit", "yes").configurationParameter("toolchoice.mode", "live")
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("sick"),
                        finishedWithFailure(message(m -> m.startsWith("MCP server unreachable: http://127.0.0.1:1/mcp")))));
    }

    @Test
    void the_agent_plays_nothing_until_out_of_is_called() {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(NoEngineExample.class))
                .configurationParameter("toolchoice.testkit", "yes").configurationParameter("toolchoice.mode", "live")
                .configurationParameter("toolchoice.server", server.url().toString())
                .configurationParameter("toolchoice.cassettes", directory.toString())
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("sick"), finishedSuccessfully()));
    }

    @Test
    void the_engine_can_also_be_chosen_by_parameter() {
        SCRIPT.addAll(Collections.nCopies(1, GOOD));
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(AnnotatedServerExample.class))
                .configurationParameter("toolchoice.testkit", "yes").configurationParameter("toolchoice.mode", "live")
                .configurationParameter("toolchoice.server", server.url().toString())
                .configurationParameter("toolchoice.engine", ForbiddenEngine.class.getName())
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("sick"),
                        finishedWithFailure(message("forbidden engine called"))));
        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void an_unknown_engine_is_reported() {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(AnnotatedServerExample.class))
                .configurationParameter("toolchoice.testkit", "yes").configurationParameter("toolchoice.mode", "live")
                .configurationParameter("toolchoice.server", server.url().toString())
                .configurationParameter("toolchoice.engine", "example.Missing")
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("sick"),
                        finishedWithFailure(message(m -> m.endsWith(": engine not found: example.Missing")))));
    }

    public static final class ForbiddenEngine implements ModelFactory {
        @Override
        public Model create(ModelContext context) {
            throw new IllegalStateException("forbidden engine called");
        }
    }

    void record(CatalogFingerprint recordedFingerprint, List<Choice> choices) {
        record(recordedFingerprint, choices, SICK);
    }

    void record(CatalogFingerprint recordedFingerprint, List<Choice> choices, String request) {
        new CassetteStore(directory).write("RefundExample", Cassette.empty().with(request,
                new Recording(recordedFingerprint, "scripted-model", LocalDate.of(2026, 12, 14), choices)));
    }

    EngineExecutionResults run(String mode, Class<?> testClass) {
        var kit = EngineTestKit.engine("junit-jupiter").selectors(selectClass(testClass))
                .configurationParameter("toolchoice.testkit", "yes")
                .configurationParameter("toolchoice.server", server.url().toString())
                .configurationParameter("toolchoice.cassettes", directory.toString())
                .configurationParameter("toolchoice.model", "scripted-model")
                .configurationParameter("toolchoice.budget", "0.25");
        if (mode != null) {
            kit.configurationParameter("toolchoice.mode", mode);
        }
        return kit.execute();
    }

    void runWithLog(String mode, Path log) {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(RefundExample.class))
                .configurationParameter("toolchoice.testkit", "yes").configurationParameter("toolchoice.mode", mode)
                .configurationParameter("toolchoice.server", server.url().toString())
                .configurationParameter("toolchoice.cassettes", directory.toString())
                .configurationParameter("toolchoice.model", "scripted-model")
                .configurationParameter("toolchoice.log", log.toString()).execute();
    }

    static final class OnlyInTestkit implements ExecutionCondition {
        @Override
        public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
            return context.getConfigurationParameter("toolchoice.testkit").isPresent()
                    ? ConditionEvaluationResult.enabled("testkit")
                    : ConditionEvaluationResult.disabled("run only by EngineTestKit");
        }
    }

    public static final class ScriptedModel implements ModelFactory {
        @Override
        public Model create(ModelContext context) {
            CREATIONS.incrementAndGet();
            lastContext = context;
            AtomicInteger rank = new AtomicInteger();
            return new Model() {
                @Override
                public Choice choose(String request) {
                    if (CALL_WITNESS.get()) {
                        new WitnessCall(context).call();
                    }
                    return SCRIPT.get(rank.getAndIncrement() % SCRIPT.size());
                }

                @Override
                public String name() {
                    return context.modelName();
                }
            };
        }
    }

    record WitnessCall(ModelContext context) {
        void call() {
            try {
                java.net.http.HttpClient.newHttpClient().send(java.net.http.HttpRequest.newBuilder(context.witnessServer())
                        .header("Content-Type", "application/json").header("Mcp-Method", "tools/call")
                        .header("MCP-Protocol-Version", "2026-07-28").POST(java.net.http.HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"refund_ticket\"}}"))
                        .build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                EXECUTED_CALLS.incrementAndGet();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @ExtendWith(OnlyInTestkit.class)
    @ToolChoice(system = "You are the club's ticketing assistant.", engine = ScriptedModel.class)
    static class RefundExample {
        @Test
        void the_sick_fan_is_refunded(Agent agent) {
            assertThat(agent.request(SICK)).calls("refund_ticket").withArgument("ticket_number", "B-2026-0042")
                    .atLeast(4).outOf(5);
        }
    }

    @ExtendWith(OnlyInTestkit.class)
    @ToolChoice(server = "http://127.0.0.1:1/mcp", engine = ScriptedModel.class)
    static class AnnotatedServerExample {
        @Test
        void sick(Agent agent) {
            assertThat(agent.request(SICK)).calls("refund_ticket").atLeast(1).outOf(1);
        }
    }

    @ExtendWith(OnlyInTestkit.class)
    @ToolChoice
    static class NoEngineExample {
        @Test
        void sick(Agent agent) {
            org.assertj.core.api.Assertions.assertThat(agent).isNotNull();
        }
    }
}
