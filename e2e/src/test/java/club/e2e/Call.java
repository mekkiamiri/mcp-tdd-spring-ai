package club.e2e;

import java.util.Map;

public record Call(String tool, Map<String, Object> arguments, boolean error, String reply) {

    public Call {
        arguments = Map.copyOf(arguments);
        reply = reply == null ? "" : reply;
    }

    boolean is(String expectedTool, Map<String, Object> expectedArguments) {
        return tool.equals(expectedTool) && arguments.equals(expectedArguments);
    }

    @Override
    public String toString() {
        return tool + arguments + (error ? " -> error" : " -> ok");
    }
}
