package example.club;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

import io.github.mekkiamiri.toolchoice.spring.McpContractTester;
import io.github.mekkiamiri.toolchoice.spring.McpToolChoiceTest;

@McpToolChoiceTest(tools = TicketingTools.class)
@Import({TicketingConfiguration.class, ToolResponses.class, CallCounter.class})
@EnableConfigurationProperties(TicketingProperties.class)
class ClubContractTest {

    @Autowired
    McpContractTester contract;

    @Test
    void the_club_server_matches_its_approved_contract() {
        assertThat(contract).matchesApproved("mcp-contract");
    }
}
