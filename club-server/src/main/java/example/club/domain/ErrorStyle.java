package example.club.domain;

import java.util.Arrays;

public enum ErrorStyle {
    EXPLICIT, VAGUE;

    public static ErrorStyle from(String name) {
        return Arrays.stream(values()).filter(s -> s.name().equalsIgnoreCase(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown error style: " + name));
    }

    ToolReply apply(ToolReply reply) {
        return this == VAGUE && reply.error() ? ToolReply.error("Invalid request.") : reply;
    }
}
