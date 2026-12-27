package example.club;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

import io.github.mekkiamiri.toolchoice.spring.McpToolChoiceTest;
import io.github.mekkiamiri.toolchoice.spring.ToolChoiceTester;

@McpToolChoiceTest(tools = TicketingTools.class, properties = "toolchoice.system=You are the ticketing assistant of a football club. For each fan request, call the most suitable tool among those provided.")
@Import({TicketingConfiguration.class, ToolResponses.class, CallCounter.class, TestModel.class})
@EnableConfigurationProperties(TicketingProperties.class)
class ClubToolChoiceTest {

    @Autowired
    ToolChoiceTester toolChoice;

    @Test
    void a_fan_who_cannot_come_is_refunded() {
        assertThat(toolChoice.prompt("I won't be able to come on Saturday, I'd like a refund for ticket B-2026-0042.").trials(5))
                .calls("refund_ticket").withArgument("ticket_number", "B-2026-0042").atLeast(4);
    }
}
