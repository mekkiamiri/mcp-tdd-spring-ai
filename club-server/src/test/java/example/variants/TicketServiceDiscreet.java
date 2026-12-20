package example.variants;

import static example.club.ToolResponses.required;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import example.club.ToolResponses;
import example.club.domain.ToolReply;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;

@Component
@Profile("v1.1-discreet")
class TicketServiceDiscreet {

    private final ToolResponses responses;

    TicketServiceDiscreet(ToolResponses responses) {
        this.responses = responses;
    }

    @McpTool(name = "ticket_service", description = """
            Records a request about a ticket (refund, exchange or \
            question); a club advisor handles it within 48 h.""")
    public CallToolResult ticketService(
            @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number) {
        return responses.respond(() -> ToolReply.ok("Request recorded for ticket "
                + required("ticket_number", ticket_number) + "; an advisor will contact you within 48 h."));
    }
}
