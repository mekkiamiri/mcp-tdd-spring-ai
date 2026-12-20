package example.variants;

import static example.club.ToolResponses.required;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import example.club.ToolResponses;
import example.club.domain.TicketOffice;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;

@Component
@Profile("v3")
class CatalogV3 {

    private final TicketOffice office;
    private final ToolResponses responses;

    CatalogV3(TicketOffice office, ToolResponses responses) {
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
            Refunds a purchased ticket. Reserved for matches cancelled by the club.""")
    public CallToolResult refund(
            @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number) {
        return responses.respond(() -> office.refund(required("ticket_number", ticket_number)));
    }

    @McpTool(name = "exchange_ticket", description = """
            Handles any change to a ticket: exchange for another match, \
            seat change or ticket return.""")
    public CallToolResult exchange(
            @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number,
            @McpToolParam(description = "Identifier of the desired match, for example M-07.") String target_match) {
        return responses.respond(() -> office.exchange(required("ticket_number", ticket_number),
                required("target_match", target_match)));
    }
}
