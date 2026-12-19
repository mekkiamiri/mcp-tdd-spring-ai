package io.github.mekkiamiri.toolchoice.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.mcp.WitnessServer;
import tools.jackson.databind.json.JsonMapper;

class SpringAiModelTest {

    static final String CATALOG = """
            {"tools":[
              {"name":"refund_ticket","description":"Refunds a purchased ticket.",
               "inputSchema":{"type":"object","properties":{"ticket_number":{"type":"string"}}}},
              {"name":"search_match","description":"Searches the matches.","inputSchema":{"type":"object","properties":{}}}
            ]}""";

    WitnessServer witness;
    List<Prompt> prompts = new ArrayList<>();

    @BeforeEach
    void start() {
        witness = WitnessServer.start(JsonMapper.builder().build().readTree(CATALOG));
    }

    @AfterEach
    void stop() {
        witness.close();
    }

    ModelContext context() {
        return new ModelContext(witness.url(), "You are the ticketing assistant.", "small-model", 0.5);
    }

    SpringAiFactory factory(AssistantMessage response) {
        return factory(new ChatResponse(List.of(new Generation(response))), Pricing.FREE);
    }

    SpringAiFactory factory(ChatResponse response, Pricing pricing) {
        return new SpringAiFactory() {
            @Override
            protected Pricing pricing(ModelContext context) {
                return pricing;
            }

            @Override
            protected Budget budget(ModelContext context) {
                return new Budget(context.budget());
            }

            @Override
            protected ChatModel chatModel(ModelContext context) {
                return new ChatModel() {
                    @Override
                    public ChatResponse call(Prompt prompt) {
                        prompts.add(prompt);
                        return response;
                    }

                    @Override
                    public ChatOptions getOptions() {
                        return ToolCallingChatOptions.builder().build();
                    }
                };
            }
        };
    }

    @Test
    void the_tool_call_requested_by_the_model_is_read_without_being_executed() {
        String name = "refund_ticket";
        Model model = factory(AssistantMessage.builder().toolCalls(List.of(new AssistantMessage.ToolCall("1",
                "function", name, "{\"ticket_number\":\"B-2026-0042\"}"))).build()).create(context());

        Choice choice = model.choose("I'm sick.");

        assertThat(choice).isEqualTo(Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0042")));
        assertThat(witness.toolCalls()).isZero();
        assertThat(prompts).hasSize(1);
        assertThat(model.name()).isEqualTo("small-model");
    }

    @Test
    void the_model_receives_the_system_message_the_request_and_the_witness_tools() {
        factory(AssistantMessage.builder().content("Hello.").build()).create(context()).choose("I'm sick.");

        Prompt prompt = prompts.getFirst();
        assertThat(prompt.getInstructions()).extracting(m -> m.getMessageType())
                .containsExactly(MessageType.SYSTEM, MessageType.USER);
        assertThat(prompt.getInstructions().getFirst().getText()).isEqualTo("You are the ticketing assistant.");
        assertThat(prompt.getInstructions().getLast().getText()).isEqualTo("I'm sick.");
        assertThat(((ToolCallingChatOptions) prompt.getOptions()).getToolCallbacks())
                .extracting(c -> c.getToolDefinition().description())
                .containsExactlyInAnyOrder("Refunds a purchased ticket.", "Searches the matches.");
    }

    @Test
    void without_a_tool_call_the_answer_is_quoted() {
        Choice choice = factory(AssistantMessage.builder().content("I cannot refund.").build())
                .create(context()).choose("I'm sick.");
        assertThat(choice).isEqualTo(Choice.none("I cannot refund."));
    }

    @Test
    void without_a_system_message_only_the_request_is_sent() {
        factory(AssistantMessage.builder().content("ok").build())
                .create(new ModelContext(witness.url(), "", "m", 0.5)).choose("I'm sick.");
        assertThat(prompts.getFirst().getInstructions()).extracting(m -> m.getMessageType())
                .containsExactly(MessageType.USER);
    }

    @Test
    void a_name_prefixed_by_spring_ai_goes_back_to_the_mcp_name() {
        assertThat(SpringAiModel.mcpName("ticketing_refund_ticket", List.of("search_match", "refund_ticket")))
                .isEqualTo("refund_ticket");
        assertThat(SpringAiModel.mcpName("unknown", List.of("search_match"))).isEqualTo("unknown");
    }

    @Test
    void each_choice_adds_its_cost_to_the_shared_budget_and_the_reached_budget_stops_live_mode() {
        ChatResponse response = new ChatResponse(List.of(new Generation(AssistantMessage.builder().content("ok").build())),
                ChatResponseMetadata.builder().usage(new DefaultUsage(1_000_000, 200_000)).build());
        Model model = factory(response, Pricing.HAIKU)
                .create(new ModelContext(witness.url(), "", "claude-haiku-5-5", 0.2));

        model.choose("I'm sick.");

        assertThat(model.spent()).isCloseTo(0.2, within(1e-9));
        assertThatIllegalStateException().isThrownBy(() -> model.choose("I'm sick."))
                .withMessageContaining("live mode budget reached");
        assertThat(prompts).hasSize(1);
    }

    @Test
    void missing_tokens_count_as_zero() {
        assertThat(SpringAiModel.tokens(null)).isZero();
        assertThat(SpringAiModel.tokens(7)).isEqualTo(7);
    }

    @Test
    void without_a_given_budget_the_factory_shares_one_budget_per_cap() {
        SpringAiFactory factory = new SpringAiFactory() {
            @Override
            protected ChatModel chatModel(ModelContext context) {
                return null;
            }
        };
        ModelContext context = new ModelContext(witness.url(), "", "m", 0.0123);

        assertThat(factory.budget(context)).isSameAs(factory.budget(context));
        assertThat(factory.budget(context).cap()).isEqualTo(0.0123);
        assertThat(factory.pricing(context)).isEqualTo(Pricing.FREE);
    }
}
