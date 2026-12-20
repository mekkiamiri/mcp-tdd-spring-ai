package example.club;

import static example.club.ToolResponses.required;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import example.club.domain.TicketOffice;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;

@Component
public class TicketingTools {

    private final TicketOffice office;
    private final ToolResponses responses;

    public TicketingTools(TicketOffice office, ToolResponses responses) {
        this.office = office;
        this.responses = responses;
    }

    @McpTool(name = "search_match", description = """
            Searches the club's upcoming home matches in a competition, \
            with the date and remaining seats.""")
    public CallToolResult searchMatch(@McpToolParam(description = "Competition: league or cup.") String competition) {
        return responses.respond(() -> office.search(required("competition", competition)));
    }

    @McpTool(name = "refund_ticket", description = """
            Refunds a purchased ticket. Use when the fan wants to return \
            their ticket or can no longer come to the match.""")
    public CallToolResult refund(
            @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number) {
        return responses.respond(() -> office.refund(required("ticket_number", ticket_number)));
    }

    @McpTool(name = "exchange_ticket", description = """
            Exchanges a ticket for a seat at another match. Use when \
            the fan wants to keep their seat but change the date.""")
    public CallToolResult exchange(
            @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number,
            @McpToolParam(description = "Identifier of the desired match, for example M-07.") String target_match) {
        return responses.respond(() -> office.exchange(required("ticket_number", ticket_number),
                required("target_match", target_match)));
    }
}
