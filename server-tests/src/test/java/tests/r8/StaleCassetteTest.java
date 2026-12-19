package tests.r8;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.testkit.engine.EventConditions.event;
import static org.junit.platform.testkit.engine.EventConditions.finishedWithFailure;
import static org.junit.platform.testkit.engine.EventConditions.test;
import static org.junit.platform.testkit.engine.TestExecutionResultConditions.message;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Events;
import org.springframework.context.ConfigurableApplicationContext;

import example.club.CallCounter;
import tests.common.Club;
import tests.r7.ClubToolChoiceTest;

class StaleCassetteTest {

    @Test
    void in_v1_the_11_recorded_choices_are_replayed_without_a_model() {
        try (ConfigurableApplicationContext server = Club.start("v1")) {
            Events events = replay(server);

            events.assertStatistics(s -> s.started(11).succeeded(11));
            assertThat(server.getBean(CallCounter.class).toolCalls()).isZero();
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "v3", "v1-neutral", "v1.1-bis" })
    void any_change_of_the_catalog_makes_the_cassette_stale(String version) {
        try (ConfigurableApplicationContext server = Club.start(version)) {
            Events events = replay(server);

            events.assertStatistics(s -> s.started(11).failed(11));
            events.assertThatEvents().haveExactly(1, event(test("the_sick_fan_is_refunded"),
                    finishedWithFailure(message(m -> m.startsWith("stale cassette for \"I'm sick")))));
            assertThat(server.getBean(CallCounter.class).toolCalls()).isZero();
        }
    }

    static Events replay(ConfigurableApplicationContext server) {
        return EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(ClubToolChoiceTest.class))
                .configurationParameter("toolchoice.server", Club.url(server) + "/mcp")
                .configurationParameter("toolchoice.mode", "replay")
                .configurationParameter("toolchoice.engine", ForbiddenEngine.class.getName())
                .execute().testEvents();
    }
}
