package example.club.domain;

public record ToolReply(boolean error, String text) {

    public static ToolReply ok(String text) {
        return new ToolReply(false, text);
    }

    public static ToolReply error(String text) {
        return new ToolReply(true, text);
    }
}
