package club.e2e;

import java.net.URI;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

import org.opentest4j.TestAbortedException;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import example.club.domain.TicketOffice;
import example.club.domain.TicketStates;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.mekkiamiri.toolchoice.domain.CatalogFingerprint;
import io.github.mekkiamiri.toolchoice.mcp.CatalogReader;
import io.github.mekkiamiri.toolchoice.model.Pricing;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;

public class TicketOfficeSteps {

    private static double spent;

    @Autowired
    TicketOffice office;

    @Value("${local.server.port}")
    int port;

    @Value("${e2e.mode}")
    String mode;

    @Value("${e2e.attempts}")
    int attempts;

    @Value("${e2e.threshold}")
    int threshold;

    @Value("${e2e.max-cost}")
    double maxCost;

    @Value("${e2e.cassette}")
    String cassette;

    @Value("${e2e.system}")
    String system;

    @Value("${spring.ai.anthropic.api-key}")
    String apiKey;

    @Value("${spring.ai.anthropic.base-url}")
    String baseUrl;

    @Value("${spring.ai.anthropic.chat.options.model}")
    String modelName;

    private final List<String> purchased = new ArrayList<>();
    private final List<Trial> trials = new ArrayList<>();
    private String words;

    @Given("ticket {word} was purchased")
    public void purchased(String ticket) {
        purchased.add(ticket);
        office.buy(ticket);
    }

    @When("the fan asks to refund ticket {word}, in their own words:")
    public void asksToRefund(String ticket, String fanWords) {
        play(fanWords.strip());
    }

    @When("the fan asks to exchange ticket {word} for match {word}, in their own words:")
    public void asksToExchange(String ticket, String match, String fanWords) {
        play(fanWords.strip());
    }

    @Then("{word} is called with ticket_number {word}")
    public void calledWith(String tool, String ticket) {
        called(tool, Map.of("ticket_number", ticket));
    }

    @Then("{word} is called with ticket_number {word} and target_match {word}")
    public void calledWith(String tool, String ticket, String match) {
        called(tool, Map.of("ticket_number", ticket, "target_match", match));
    }

    @Then("ticket {word} is refunded")
    public void refunded(String ticket) {
        atLeast("ticket " + ticket + " REFUNDED", trial -> "REFUNDED".equals(trial.states().get(ticket)));
    }

    @Then("ticket {word} is exchanged")
    public void exchanged(String ticket) {
        atLeast("ticket " + ticket + " EXCHANGED", trial -> "EXCHANGED".equals(trial.states().get(ticket)));
    }

    @Then("ticket {word} is still purchased")
    public void stillPurchased(String ticket) {
        atLeast("ticket " + ticket + " PURCHASED", trial -> "PURCHASED".equals(trial.states().get(ticket)));
    }

    @Then("the ticket office answers that ticket {word} is unknown")
    public void unknown(String ticket) {
        atLeast("the server answers \"Ticket " + ticket + " unknown\"",
                trial -> trial.calls().stream().anyMatch(call -> call.reply().contains("Ticket " + ticket + " unknown")));
    }

    private void play(String fanWords) {
        words = fanWords;
        String url = "http://localhost:" + port + "/mcp";
        McpSyncClient client = McpClient.sync(HttpClientMcpTransport.builder(URI.create(url)).build()).build();
        String fingerprint = CatalogFingerprint.of(new CatalogReader(URI.create(url)).tools()).value();
        Cassette store = new Cassette(Path.of(cassette));
        if ("replay".equals(mode)) {
            store.trials(words, fingerprint, attempts).forEach(recorded -> trials.add(replay(client, recorded)));
            report("replay", 0);
            return;
        }
        if (apiKey.isBlank()) {
            throw new TestAbortedException("E2E_MODE=" + mode + " needs a model key (ANTHROPIC_API_KEY, or "
                    + "ANTHROPIC_AUTH_TOKEN for a gateway): scenario skipped, not failed");
        }
        MeteredChatModel model = new MeteredChatModel(AnthropicChatModel.builder().options(AnthropicChatOptions.builder()
                .model(modelName).maxTokens(1024).baseUrl(baseUrl).apiKey(apiKey).build()).build());
        TestAgent agent = new TestAgent(model, client, system);
        for (int i = 0; i < attempts; i++) {
            if (spent >= maxCost) {
                throw new IllegalStateException(String.format(Locale.ROOT, "e2e max cost reached: %.4f $ (E2E_MAX_COST)", spent));
            }
            reset();
            trials.add(agent.ask(words).withStates(TicketStates.all(office)));
        }
        double cost = Pricing.forModel(modelName).cost(model.inputTokens(), model.outputTokens());
        spent += cost;
        if ("record".equals(mode)) {
            store.write(words, new Recording(fingerprint, model.lastModel(), LocalDate.now().toString(),
                    trials.stream().map(trial -> trial.withStates(Map.of())).toList()));
        }
        System.out.printf(Locale.ROOT, "e2e tokens input=%d output=%d model=%s%n", model.inputTokens(),
                model.outputTokens(), model.lastModel());
        report(mode, cost);
    }

    private Trial replay(McpSyncClient client, Trial recorded) {
        reset();
        List<Call> calls = recorded.calls().stream().map(call -> {
            McpSchema.CallToolResult result = client.tool(call.tool()).arguments(call.arguments()).call();
            String reply = result.content().isEmpty() ? "" : ((McpSchema.TextContent) result.content().getFirst()).text();
            return new Call(call.tool(), call.arguments(), Boolean.TRUE.equals(result.isError()), reply);
        }).toList();
        return new Trial(calls, recorded.answer(), TicketStates.all(office));
    }

    private void reset() {
        purchased.forEach(office::buy);
    }

    private void report(String playedMode, double cost) {
        System.out.printf(Locale.ROOT, "e2e mode=%s fingerprint-bound cassette=%s words=\"%s\" cost=%.6f $ total=%.6f $%n",
                playedMode, cassette, words, cost, spent);
        for (int i = 0; i < trials.size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, trials.get(i));
        }
    }

    private void called(String tool, Map<String, Object> arguments) {
        atLeast(tool + arguments, trial -> trial.calls().stream().anyMatch(call -> call.is(tool, arguments)));
    }

    private void atLeast(String expectation, Predicate<Trial> met) {
        long compliant = trials.stream().filter(met).count();
        if (compliant >= threshold) {
            return;
        }
        StringBuilder message = new StringBuilder("end to end, \"").append(words).append("\"\n")
                .append("expected: ").append(expectation).append(", at least ").append(threshold).append(" out of ")
                .append(trials.size()).append('\n').append("obtained: ").append(compliant).append(" out of ")
                .append(trials.size());
        for (int i = 0; i < trials.size(); i++) {
            message.append("\n  ").append(i + 1).append(". ").append(trials.get(i));
        }
        throw new AssertionError(message.toString());
    }
}
