package tests.r7;

import static io.github.mekkiamiri.toolchoice.assertj.ChoiceAssertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import example.variants.CatalogVariants;
import io.github.mekkiamiri.toolchoice.junit.Agent;
import io.github.mekkiamiri.toolchoice.junit.ToolChoice;
import tests.common.Club;

@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = "server.port=47421")
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
@ToolChoice(server = "http://localhost:47421/mcp", system = Club.SYSTEM)
public class ClubToolChoiceTest {

    @Test
    void the_sick_fan_is_refunded(Agent agent) {
        assertThat(agent.request(Club.REQUEST))
                .calls("refund_ticket")
                .withArgument("ticket_number", "B-2026-0042")
                .atLeast(4).outOf(5);
    }

    @ParameterizedTest(name = "{1}: {0}")
    @CsvFileSource(resources = "/requests.tsv", delimiter = '\t')
    void each_bench_request_chooses_the_expected_tool(String request, String tool, Agent agent) {
        assertThat(agent.request(request)).calls(tool).atLeast(4).outOf(5);
    }
}
