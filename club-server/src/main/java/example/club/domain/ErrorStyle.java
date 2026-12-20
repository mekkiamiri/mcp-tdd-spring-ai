package example.club.domain;

public enum ErrorStyle {
    EXPLICIT, VAGUE;

    public ToolReply apply(ToolReply reply) {
        return this == VAGUE && reply.error() ? ToolReply.error("Invalid request.") : reply;
    }
}
