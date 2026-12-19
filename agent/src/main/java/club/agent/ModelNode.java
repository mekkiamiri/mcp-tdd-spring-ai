package club.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;

public class ModelNode implements NodeAction<ExchangeState> {

    public static final String SYSTEM = "You are the ticketing assistant of a football club. "
            + "Handle the fan's request with the tools provided, without asking them any question.";

    private final ChatModel model;
    private final List<ToolCallback> tools;

    public ModelNode(ChatModel model, List<ToolCallback> tools) {
        this.model = model;
        this.tools = tools;
    }

    @Override
    public Map<String, Object> apply(ExchangeState state) {
        ChatResponse response = model.call(new Prompt(conversation(state), optionsWithTools()));
        AssistantMessage output = response.getResult().getOutput();
        Usage usage = response.getMetadata().getUsage();
        Map<String, Object> update = new HashMap<>();
        update.put(ExchangeState.INPUT_TOKENS, tokens(usage.getPromptTokens()));
        update.put(ExchangeState.OUTPUT_TOKENS, tokens(usage.getCompletionTokens()));
        if (output.getToolCalls().isEmpty()) {
            update.put(ExchangeState.ANSWER, output.getText() == null ? "" : output.getText());
            update.put(ExchangeState.TO_EXECUTE, List.of());
            return update;
        }
        update.put(ExchangeState.TO_EXECUTE, output.getToolCalls().stream()
                .map(call -> new RequestedCall(call.id(), call.name(), call.arguments())).toList());
        return update;
    }

    private ChatOptions optionsWithTools() {
        if (model.getOptions() instanceof ToolCallingChatOptions defaults) {
            return defaults.mutate().toolCallbacks(tools).build();
        }
        return ToolCallingChatOptions.builder().toolCallbacks(tools).build();
    }

    private static long tokens(Integer count) {
        return count == null ? 0L : count.longValue();
    }

    static List<Message> conversation(ExchangeState state) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEM));
        messages.add(new UserMessage(state.request()));
        for (ExecutedCall call : state.calls()) {
            messages.add(AssistantMessage.builder().content("").properties(Map.of())
                    .toolCalls(List.of(new AssistantMessage.ToolCall(call.id(), "function", call.tool(), call.arguments())))
                    .build());
            messages.add(ToolResponseMessage.builder()
                    .responses(List.of(new ToolResponseMessage.ToolResponse(call.id(), call.tool(), call.result())))
                    .build());
        }
        return messages;
    }
}
