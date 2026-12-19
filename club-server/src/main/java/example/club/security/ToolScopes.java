package example.club.security;

import java.util.Map;

public final class ToolScopes {

    public static final Map<String, String> BY_TOOL = Map.of(
            "search_match", "tickets:read",
            "stadium_schedule", "tickets:read",
            "refund_ticket", "tickets:refund",
            "exchange_ticket", "tickets:exchange",
            "transfer_ticket", "tickets:exchange",
            "ticket_service", "tickets:refund");

    private ToolScopes() {
    }
}
