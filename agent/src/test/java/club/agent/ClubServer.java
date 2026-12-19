package club.agent;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import example.club.CallCounter;
import example.club.McpServerApplication;

final class ClubServer implements AutoCloseable {

    private final ConfigurableApplicationContext context;

    private ClubServer(ConfigurableApplicationContext context) {
        this.context = context;
    }

    static ClubServer start(String catalog, String... tickets) {
        return new ClubServer(new SpringApplicationBuilder(McpServerApplication.class).run("--server.port=0",
                "--catalog.version=" + catalog, "--ticketing.purchased=" + String.join(",", tickets),
                "--spring.main.banner-mode=off"));
    }

    String url() {
        return "http://localhost:" + context.getEnvironment().getProperty("local.server.port") + "/mcp";
    }

    int toolCalls() {
        return context.getBean(CallCounter.class).toolCalls();
    }

    @Override
    public void close() {
        context.close();
    }
}
