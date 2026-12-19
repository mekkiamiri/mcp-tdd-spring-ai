package io.github.mekkiamiri.toolchoice.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Expectation(String tool, Map<String, Object> arguments) {

    public Expectation {
        if (tool == null || tool.isBlank()) {
            throw new IllegalArgumentException("empty expected tool");
        }
        arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    public static Expectation call(String tool) {
        return new Expectation(tool, Map.of());
    }

    public Expectation withArgument(String name, Object value) {
        Map<String, Object> next = new LinkedHashMap<>(arguments);
        next.put(name, value);
        return new Expectation(tool, next);
    }

    public boolean metBy(Choice choice) {
        if (!tool.equals(choice.tool())) {
            return false;
        }
        return arguments.entrySet().stream().allMatch(expected -> choice.arguments().containsKey(expected.getKey())
                && String.valueOf(expected.getValue()).equals(String.valueOf(choice.arguments().get(expected.getKey()))));
    }

    @Override
    public String toString() {
        return Choice.call(tool, arguments);
    }
}
