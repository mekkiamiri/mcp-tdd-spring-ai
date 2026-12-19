package club.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

@Tag("model")
class EvalHaikuTest {

    static final int ATTEMPTS = 5;
    static final int THRESHOLD = 4;
    static final long INPUT_TOKEN_BUDGET_PER_ATTEMPT = 20_000;
    static final long OUTPUT_TOKEN_BUDGET_PER_ATTEMPT = 4_000;

    static ClubServer server;

    @BeforeAll
    static void start() {
        server = ClubServer.start("v1", "B-2026-0061", "B-2026-0062", "B-2026-0063", "B-2026-0064", "B-2026-0065");
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    static String request(String ticket) {
        return "Hello, I have ticket " + ticket + " for Saturday's league match, but I can't come. "
                + "I'd like to exchange it for Sunday's match.";
    }

    static boolean succeeded(ExchangeState end, String ticket) {
        List<ExecutedCall> exchanges = end.calls().stream().filter(a -> a.tool().equals("exchange_ticket")).toList();
        int firstSearch = end.trajectory().indexOf("search_match");
        int firstExchange = end.trajectory().indexOf("exchange_ticket");
        return firstSearch >= 0 && firstExchange > firstSearch
                && exchanges.getLast().arguments().contains(ticket) && exchanges.getLast().arguments().contains("M-09")
                && exchanges.getLast().result().contains("exchanged for a seat at M-09");
    }

    @Test
    void haiku_searches_the_match_then_exchanges_the_ticket_at_least_4_times_out_of_5() throws Exception {
        ChatModel haiku = HaikuModel.create(null, null);
        int successes = 0;
        long input = 0;
        long output = 0;
        for (int i = 1; i <= ATTEMPTS; i++) {
            String ticket = "B-2026-006" + i;
            try (ClubMcp club = ClubMcp.connect(server.url())) {
                ExchangeState end = ExchangeAgent.compile(haiku, club.tools(), new MemorySaver())
                        .invoke(Map.of(ExchangeState.REQUEST, request(ticket)),
                                RunnableConfig.builder().threadId("attempt-" + i).build())
                        .orElseThrow();
                boolean ok = succeeded(end, ticket);
                successes += ok ? 1 : 0;
                input += end.inputTokens();
                output += end.outputTokens();
                System.out.printf("ATTEMPT\t%d\t%s\t%s\tinput=%d\toutput=%d\t%s%n", i, ok ? "ok" : "missed", end.trajectory(),
                        end.inputTokens(), end.outputTokens(), end.answer().replace("\n", " "));
                assertThat(end.inputTokens()).isPositive().isLessThanOrEqualTo(INPUT_TOKEN_BUDGET_PER_ATTEMPT);
                assertThat(end.outputTokens()).isPositive().isLessThanOrEqualTo(OUTPUT_TOKEN_BUDGET_PER_ATTEMPT);
            }
        }
        System.out.printf("TOTAL\t%d/%d\tinput=%d\toutput=%d\tcost=%.5f $%n", successes, ATTEMPTS, input, output,
                HaikuModel.cost(input, output));
        assertThat(successes).isGreaterThanOrEqualTo(THRESHOLD);
    }
}
