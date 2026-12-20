package club.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import example.club.domain.TicketOffice;
import example.club.domain.TicketStates;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;

public class TicketOfficeSteps {

    @Autowired
    TicketOffice office;

    @Value("${local.server.port}")
    int port;

    private McpSyncClient client;
    private String tool;
    private Map<String, Object> arguments;
    private McpSchema.CallToolResult result;

    @Before
    public void connect() {
        client = McpClient.sync(HttpClientMcpTransport.builder(URI.create("http://localhost:" + port + "/mcp")).build())
                .build();
    }

    @Given("ticket {word} was purchased")
    public void purchased(String ticket) {
        office.buy(ticket);
    }

    @When("the fan asks to refund ticket {word}, in their own words:")
    public void asksToRefund(String ticket, String words) {
        call("refund_ticket", Map.of("ticket_number", ticket));
    }

    @When("the fan asks to exchange ticket {word} for match {word}, in their own words:")
    public void asksToExchange(String ticket, String match, String words) {
        call("exchange_ticket", Map.of("ticket_number", ticket, "target_match", match));
    }

    @Then("{word} is called with ticket_number {word}")
    public void calledWith(String expectedTool, String ticket) {
        assertCalled(expectedTool, Map.of("ticket_number", ticket));
    }

    @Then("{word} is called with ticket_number {word} and target_match {word}")
    public void calledWith(String expectedTool, String ticket, String match) {
        assertCalled(expectedTool, Map.of("ticket_number", ticket, "target_match", match));
    }

    @Then("ticket {word} is refunded")
    public void refunded(String ticket) {
        assertThat(result.isError()).as(text()).isFalse();
        assertThat(TicketStates.of(office, ticket)).isEqualTo("REFUNDED");
    }

    @Then("ticket {word} is exchanged")
    public void exchanged(String ticket) {
        assertThat(result.isError()).as(text()).isFalse();
        assertThat(TicketStates.of(office, ticket)).isEqualTo("EXCHANGED");
    }

    @Then("ticket {word} is still purchased")
    public void stillPurchased(String ticket) {
        assertThat(TicketStates.of(office, ticket)).isEqualTo("PURCHASED");
    }

    @Then("the ticket office answers that ticket {word} is unknown")
    public void unknown(String ticket) {
        assertThat(result.isError()).isTrue();
        assertThat(text()).contains("Ticket " + ticket + " unknown");
        assertThat(TicketStates.of(office, ticket)).isEqualTo("UNKNOWN");
    }

    private void call(String name, Map<String, Object> callArguments) {
        tool = name;
        arguments = callArguments;
        result = client.tool(name).arguments(callArguments).call();
    }

    private void assertCalled(String expectedTool, Map<String, Object> expectedArguments) {
        assertThat(tool).isEqualTo(expectedTool);
        assertThat(arguments).containsExactlyInAnyOrderEntriesOf(expectedArguments);
        assertThat(result).isNotNull();
    }

    private String text() {
        return ((McpSchema.TextContent) result.content().getFirst()).text();
    }
}
