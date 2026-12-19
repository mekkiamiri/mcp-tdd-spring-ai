package io.github.mekkiamiri.toolchoice.junit;

import java.net.URI;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.extension.ExtensionContext;

import io.github.mekkiamiri.toolchoice.domain.Mode;
import io.github.mekkiamiri.toolchoice.model.ModelFactory;

record Configuration(Mode mode, URI server, Path cassettes, String modelName, double budget, Optional<Path> runLog,
        String system, Class<? extends ModelFactory> engine) {

    static Configuration from(ExtensionContext context, ToolChoice annotation) {
        Mode mode = Mode.from(context.getConfigurationParameter("toolchoice.mode").orElse(null));
        String server = context.getConfigurationParameter("toolchoice.server").orElse(annotation.server());
        if (server.isBlank()) {
            throw new IllegalStateException("no MCP server: set @ToolChoice(server = \"…\") or -Dtoolchoice.server");
        }
        return new Configuration(mode, URI.create(server.strip()),
                Path.of(context.getConfigurationParameter("toolchoice.cassettes").orElse("src/test/resources/choices")),
                context.getConfigurationParameter("toolchoice.model").orElse("claude-haiku-5-5"),
                Double.parseDouble(context.getConfigurationParameter("toolchoice.budget").orElse("0.50")),
                context.getConfigurationParameter("toolchoice.log").map(Path::of), annotation.system(),
                context.getConfigurationParameter("toolchoice.engine").<Class<? extends ModelFactory>>map(Configuration::engine)
                        .orElse(annotation.engine()));
    }

    private static Class<? extends ModelFactory> engine(String name) {
        try {
            return Class.forName(name.strip(), true, Thread.currentThread().getContextClassLoader())
                    .asSubclass(ModelFactory.class);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("engine not found: " + name, e);
        }
    }
}
