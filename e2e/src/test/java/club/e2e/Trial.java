package club.e2e;

import java.util.List;
import java.util.Map;

public record Trial(List<Call> calls, String answer, Map<String, String> states) {

    public Trial {
        calls = List.copyOf(calls);
        answer = answer == null ? "" : answer;
        states = Map.copyOf(states);
    }

    Trial withStates(Map<String, String> after) {
        return new Trial(calls, answer, after);
    }

    @Override
    public String toString() {
        if (calls.isEmpty()) {
            String text = answer.replace('\n', ' ');
            return "no tool: \"" + (text.length() > 120 ? text.substring(0, 120) + "…" : text) + "\"";
        }
        return calls.toString();
    }
}
