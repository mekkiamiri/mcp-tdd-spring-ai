package example.club.domain;

public record ToolReply(boolean error, String text) {

    static ToolReply ok(String text) {
        return new ToolReply(false, text);
    }

    static ToolReply error(String text) {
        return new ToolReply(true, text);
    }
}
