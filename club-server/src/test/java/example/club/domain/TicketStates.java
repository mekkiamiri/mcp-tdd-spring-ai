package example.club.domain;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class TicketStates {

    private TicketStates() {
    }

    public static String of(TicketOffice office, String number) {
        return Optional.ofNullable(office.snapshot().get(number)).map(Enum::name).orElse("UNKNOWN");
    }

    public static Map<String, String> all(TicketOffice office) {
        Map<String, String> states = new TreeMap<>();
        office.snapshot().forEach((number, state) -> states.put(number, state.name()));
        return states;
    }
}
