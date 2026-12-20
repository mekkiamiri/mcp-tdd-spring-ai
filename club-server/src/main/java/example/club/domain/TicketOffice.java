package example.club.domain;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TicketOffice {

    enum State { PURCHASED, REFUNDED, EXCHANGED }

    static final Set<String> CALENDAR = Set.of("M-07", "M-09");

    private final Map<String, State> tickets = new ConcurrentHashMap<>();

    public void buy(String number) {
        tickets.put(number, State.PURCHASED);
    }

    Map<String, State> snapshot() {
        return Map.copyOf(tickets);
    }

    public ToolReply refund(String number) {
        return change(number, State.REFUNDED, "Ticket " + number + " refunded.", "No refund made.");
    }

    public ToolReply exchange(String number, String match) {
        if (!CALENDAR.contains(match)) {
            return ToolReply.error("Match " + match + " unknown: use search_match to get "
                    + "the match identifier (for example M-07). No exchange made.");
        }
        return change(number, State.EXCHANGED, "Ticket " + number + " exchanged for a seat at " + match + ".",
                "No exchange made.");
    }

    private ToolReply change(String number, State target, String success, String noEffect) {
        State[] before = new State[1];
        tickets.computeIfPresent(number, (key, state) -> {
            before[0] = state;
            return state == State.PURCHASED ? target : state;
        });
        if (before[0] == null) {
            return ToolReply.error("Ticket " + number + " unknown: check the number with the fan. " + noEffect);
        }
        if (before[0] == State.REFUNDED) {
            return ToolReply.error("Ticket " + number + " already refunded.");
        }
        if (before[0] == State.EXCHANGED) {
            return ToolReply.error("Ticket " + number + " already exchanged.");
        }
        return ToolReply.ok(success);
    }

    public ToolReply search(String competition) {
        if ("league".equalsIgnoreCase(competition)) {
            return ToolReply.ok("M-07 Saturday 6 pm, 1,200 seats; M-09 Sunday 4 pm, 340 seats.");
        }
        return ToolReply.ok("No home match in " + competition + ".");
    }
}
