package example.club.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ToolService {

    private final CatalogVersion version;
    private final TicketOffice office;
    private final ErrorStyle style;

    public ToolService(CatalogVersion version, TicketOffice office) {
        this(version, office, ErrorStyle.EXPLICIT);
    }

    public ToolService(CatalogVersion version, TicketOffice office, ErrorStyle style) {
        this.version = version;
        this.office = office;
        this.style = style;
    }

    public ToolReply call(String toolName, Map<String, ?> arguments) {
        return style.apply(execute(toolName, arguments));
    }

    private ToolReply execute(String toolName, Map<String, ?> arguments) {
        Optional<ToolSpec> spec = TicketingCatalog.of(version).stream()
                .filter(d -> d.name().equals(toolName)).findFirst();
        if (spec.isEmpty()) {
            return ToolReply.error("Unknown tool: " + toolName + ".");
        }
        List<ToolField> fields = spec.get().fields();
        for (ToolField field : fields) {
            if (field.required() && arguments.get(field.name()) == null) {
                return ToolReply.error("Missing required field: " + field.name() + ".");
            }
        }
        return switch (toolName) {
            case "search_match" -> office.search(value(arguments, fields.get(0)));
            case "refund_ticket" -> office.refund(value(arguments, fields.get(0)));
            case "exchange_ticket" -> office.exchange(value(arguments, fields.get(0)), value(arguments, fields.get(1)));
            case "ticket_service" -> ToolReply.ok("Request recorded for ticket " + value(arguments, fields.get(0))
                    + "; an advisor will contact you within 48 h.");
            case "transfer_ticket" -> ToolReply.ok("Ticket " + value(arguments, fields.get(0)) + " transferred to "
                    + value(arguments, fields.get(1)) + "; the new ticket is sent to them.");
            default -> ToolReply.ok("Gates open 2 h before kick-off.");
        };
    }

    private static String value(Map<String, ?> arguments, ToolField field) {
        return String.valueOf(arguments.get(field.name()));
    }
}
