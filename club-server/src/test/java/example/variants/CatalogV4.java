package example.variants;

import static example.club.ToolResponses.required;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import example.club.TicketingTools;
import example.club.ToolResponses;
import example.club.domain.ToolReply;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;

@Component
@Profile("v4")
@Import(TicketingTools.class)
class CatalogV4 {

    private final ToolResponses responses;

    CatalogV4(ToolResponses responses) {
        this.responses = responses;
    }

    @McpTool(name = "transfer_ticket", description = "Transfers a ticket.")
    public CallToolResult transfer(
            @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number,
            @McpToolParam(description = "Name of the person receiving the ticket.") String recipient) {
        return responses.respond(() -> ToolReply.ok("Ticket " + required("ticket_number", ticket_number)
                + " transferred to " + required("recipient", recipient) + "; the new ticket is sent to them."));
    }
}
