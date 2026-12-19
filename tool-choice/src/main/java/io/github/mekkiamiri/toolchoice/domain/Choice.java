package io.github.mekkiamiri.toolchoice.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public record Choice(String tool, Map<String, Object> arguments, String answer) {

    private static final int QUOTE_LENGTH = 160;

    public Choice {
        arguments = arguments == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
        answer = answer == null ? "" : answer;
    }

    public static Choice tool(String tool, Map<String, Object> arguments) {
        return new Choice(tool, arguments, "");
    }

    public static Choice none(String answer) {
        return new Choice(null, Map.of(), answer);
    }

    public boolean noTool() {
        return tool == null;
    }

    @Override
    public String toString() {
        if (noTool()) {
            String text = answer.replace('\n', ' ');
            String quote = text.length() > QUOTE_LENGTH ? text.substring(0, QUOTE_LENGTH) + "…" : text;
            return "no tool: \"" + quote + "\"";
        }
        return call(tool, arguments);
    }

    static String call(String tool, Map<String, Object> arguments) {
        return tool + arguments.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(", ", "(", ")"));
    }
}
