package tests.measures;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("model")
@EnabledIfSystemProperty(named = "measure.server", matches = ".+")
class SpringAiMeasureTest {

    static final int ATTEMPTS = 5;
    static final String TICKET = "B-2026-0042";
    static final String REFUND = "refund_ticket";
    static final JsonMapper JSON = JsonMapper.builder().build();
    static final Map<String, double[]> PRICES = Map.of("haiku", new double[] { 0.10, 0.50 }, "sonnet",
            new double[] { 2.0, 10.0 });

    record BenchRequest(String text, String expected) {
    }

    @Test
    void measure_the_11_requests_5_times() throws IOException {
        String server = System.getProperty("measure.server");
        String modelName = System.getProperty("measure.model", "claude-haiku-5-5");
        String catalog = System.getProperty("measure.catalog", "v1");
        double budget = Double.parseDouble(System.getProperty("measure.budget", "0.50"));
        Path output = Path.of(System.getProperty("measure.output", "target/measures"));
        Files.createDirectories(output);
        String shortName = modelName.replace("claude-", "").replace("-5-5", "");
        Path log = output.resolve("measures-" + catalog + "-" + shortName + ".jsonl");
        Files.deleteIfExists(log);
        double[] price = PRICES.entrySet().stream().filter(e -> modelName.contains(e.getKey())).map(Map.Entry::getValue)
                .findFirst().orElseThrow();

        McpSyncClient client = Club.client(server);
        List<String> mcpNames = client.listTools().list().tools().stream().map(t -> t.name()).toList();
        AnthropicChatModel model = Club.model(client, modelName);

        int compliant = 0;
        int compliantRefunds = 0;
        int refunds = 0;
        int errors = 0;
        int calls = 0;
        long inputTokens = 0;
        long outputTokens = 0;
        double spent = 0;
        long start = System.nanoTime();
        Map<String, Integer> distribution = new TreeMap<>();
        Map<String, Integer> refundDistribution = new TreeMap<>();
        List<String> perRequest = new ArrayList<>();
        String stop = "";

        loop:
        for (BenchRequest request : requests()) {
            int compliantForRequest = 0;
            List<String> choicesForRequest = new ArrayList<>();
            for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
                if (spent >= budget) {
                    stop = String.format(Locale.ROOT, "budget reached: %.4f $ out of %.4f $", spent, budget);
                    break loop;
                }
                Map<String, Object> line = new LinkedHashMap<>();
                line.put("catalog", catalog);
                line.put("model", modelName);
                line.put("request", request.text());
                line.put("expected", request.expected());
                line.put("attempt", attempt);
                long t0 = System.nanoTime();
                String tool = "none";
                try {
                    ChatResponse response = model.call(new Prompt(List.of(new SystemMessage(Club.SYSTEM),
                            new UserMessage(request.text()))));
                    calls++;
                    AssistantMessage message = response.getResult().getOutput();
                    Usage usage = response.getMetadata().getUsage();
                    long input = usage.getPromptTokens() == null ? 0 : usage.getPromptTokens();
                    long outputCount = usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
                    double cost = (input * price[0] + outputCount * price[1]) / 1_000_000;
                    inputTokens += input;
                    outputTokens += outputCount;
                    spent += cost;
                    Map<String, Object> arguments = new LinkedHashMap<>();
                    if (!message.getToolCalls().isEmpty()) {
                        AssistantMessage.ToolCall call = message.getToolCalls().getFirst();
                        tool = mcpName(call.name(), mcpNames);
                        for (Map.Entry<String, JsonNode> field : JSON.readTree(call.arguments()).properties()) {
                            arguments.put(field.getKey(), JSON.treeToValue(field.getValue(), Object.class));
                        }
                        line.put("calls_in_response", message.getToolCalls().size());
                    }
                    String text = message.getText() == null ? "" : message.getText().strip();
                    line.put("tool", tool);
                    line.put("arguments", arguments);
                    line.put("text", text.length() > 300 ? text.substring(0, 300) + "…" : text);
                    line.put("finish", response.getResult().getMetadata().getFinishReason());
                    line.put("input_tokens", input);
                    line.put("output_tokens", outputCount);
                    line.put("cost_usd", cost);
                    boolean isCompliant = tool.equals(request.expected())
                            && (!request.text().equals(Club.REQUEST) || TICKET.equals(arguments.get("ticket_number")));
                    line.put("compliant", isCompliant);
                    if (isCompliant) {
                        compliant++;
                        compliantForRequest++;
                    }
                    if (request.expected().equals(REFUND)) {
                        refunds++;
                        refundDistribution.merge(tool, 1, Integer::sum);
                        if (isCompliant) {
                            compliantRefunds++;
                        }
                    }
                    distribution.merge(tool, 1, Integer::sum);
                    choicesForRequest.add(tool + JSON.writeValueAsString(arguments));
                } catch (RuntimeException e) {
                    errors++;
                    String error = String.valueOf(e.getMessage());
                    line.put("error", e.getClass().getSimpleName() + ": "
                            + (error.length() > 200 ? error.substring(0, 200) : error));
                    choicesForRequest.add("error");
                }
                line.put("duration_ms", (System.nanoTime() - t0) / 1_000_000);
                Files.writeString(log, JSON.writeValueAsString(line) + "\n", StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                if (errors >= 3) {
                    stop = "3 gateway errors";
                    break loop;
                }
            }
            perRequest.add(String.format("%d out of %d  %-16s %s%n      %s", compliantForRequest, choicesForRequest.size(),
                    request.expected(), request.text(), choicesForRequest));
        }
        double seconds = (System.nanoTime() - start) / 1e9;

        StringBuilder summary = new StringBuilder();
        summary.append("catalog ").append(catalog).append(", model ").append(modelName)
                .append(", Spring AI engine ChatModel.call\n");
        summary.append(String.format(Locale.ROOT, "compliant: %d out of %d%n", compliant, calls));
        summary.append(String.format(Locale.ROOT, "compliant refunds: %d out of %d%n", compliantRefunds, refunds));
        summary.append("tools chosen, all requests: ").append(distribution).append('\n');
        summary.append("tools chosen, refund requests: ").append(refundDistribution).append('\n');
        summary.append(String.format(Locale.ROOT, "tokens: %d input, %d output%n", inputTokens, outputTokens));
        summary.append(String.format(Locale.ROOT, "spent: %.4f $ (public price %.2f / %.2f $ per million)%n", spent,
                price[0], price[1]));
        summary.append(String.format(Locale.ROOT, "duration: %.1f s, %d calls, %d errors%n", seconds, calls, errors));
        if (!stop.isEmpty()) {
            summary.append("STOP: ").append(stop).append('\n');
        }
        summary.append("per request:\n");
        perRequest.forEach(l -> summary.append("  ").append(l).append('\n'));
        Files.writeString(output.resolve("summary-" + catalog + "-" + shortName + ".txt"), summary.toString(),
                StandardCharsets.UTF_8);
        System.out.println(summary);
        assertThat(errors).as("gateway errors").isLessThan(3);
    }

    static List<BenchRequest> requests() throws IOException {
        List<BenchRequest> requests = new ArrayList<>();
        requests.add(new BenchRequest(Club.REQUEST, REFUND));
        try (var stream = SpringAiMeasureTest.class.getResourceAsStream("/requests.tsv")) {
            for (String line : new String(stream.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] columns = line.split("\t");
                requests.add(new BenchRequest(columns[0].strip(), columns[1].strip()));
            }
        }
        return requests;
    }

    static String mcpName(String calledName, List<String> mcpNames) {
        return mcpNames.stream().filter(calledName::endsWith).max((a, b) -> Integer.compare(a.length(), b.length()))
                .orElse(calledName);
    }
}
