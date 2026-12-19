package club.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

public class ExchangeState extends AgentState {

    public static final String REQUEST = "request";
    public static final String TO_EXECUTE = "to_execute";
    public static final String CALLS = "calls";
    public static final String ANSWER = "answer";
    public static final String INPUT_TOKENS = "input_tokens";
    public static final String OUTPUT_TOKENS = "output_tokens";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            TO_EXECUTE, Channels.base(() -> List.<RequestedCall>of()),
            CALLS, Channels.appenderWithDuplicate(ArrayList::new),
            INPUT_TOKENS, Channels.<Long>base(Long::sum, () -> 0L),
            OUTPUT_TOKENS, Channels.<Long>base(Long::sum, () -> 0L));

    public ExchangeState(Map<String, Object> data) {
        super(data);
    }

    public String request() {
        return this.<String>value(REQUEST).orElse("");
    }

    public List<RequestedCall> toExecute() {
        return this.<List<RequestedCall>>value(TO_EXECUTE).orElse(List.of());
    }

    public List<ExecutedCall> calls() {
        return this.<List<ExecutedCall>>value(CALLS).orElse(List.of());
    }

    public List<String> trajectory() {
        return calls().stream().map(ExecutedCall::tool).toList();
    }

    public long inputTokens() {
        return this.<Long>value(INPUT_TOKENS).orElse(0L);
    }

    public long outputTokens() {
        return this.<Long>value(OUTPUT_TOKENS).orElse(0L);
    }

    public String answer() {
        return this.<String>value(ANSWER).orElse("");
    }
}
