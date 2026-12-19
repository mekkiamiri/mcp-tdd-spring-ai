package club.agent;

public final class Routing {

    public static final String TOOLS = "tools";
    public static final String DONE = "end";

    private Routing() {
    }

    public static String afterModel(ExchangeState state) {
        return state.toExecute().isEmpty() ? DONE : TOOLS;
    }
}
