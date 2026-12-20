package example.club;

import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import example.club.domain.ErrorStyle;
import example.club.domain.ToolReply;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;

@Component
public class ToolResponses {

    private final CallCounter counter;
    private final ErrorStyle style;

    public ToolResponses(CallCounter counter, TicketingProperties properties) {
        this.counter = counter;
        this.style = properties.errors();
    }

    public CallToolResult respond(Supplier<ToolReply> call) {
        counter.count();
        ToolReply reply = style.apply(reply(call));
        return CallToolResult.builder().addContent(TextContent.builder(reply.text()).build()).isError(reply.error())
                .build();
    }

    public static String required(String field, String value) {
        if (value == null) {
            throw new MissingField(field);
        }
        return value;
    }

    private static ToolReply reply(Supplier<ToolReply> call) {
        try {
            return call.get();
        } catch (MissingField missing) {
            return ToolReply.error("Missing required field: " + missing.field + ".");
        }
    }

    private static final class MissingField extends RuntimeException {

        private final String field;

        MissingField(String field) {
            super(null, null, false, false);
            this.field = field;
        }
    }
}
