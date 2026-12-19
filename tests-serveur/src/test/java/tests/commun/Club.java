package tests.commun;

import java.util.Arrays;
import java.util.List;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;

public final class Club {

    public static final String SYSTEME = "Tu es l'assistant billetterie d'un club de football. "
            + "Pour chaque demande de supporter, appelle l'outil le plus adapté parmi ceux fournis.";
    public static final String DEMANDE = "Je suis malade, je ne viendrai pas samedi. Billet B-2026-0042.";

    private Club() {
    }

    public static String catalogue() {
        return System.getProperty("club.catalogue", "v1");
    }

    public static List<String> modeles() {
        return Arrays.stream(System.getProperty("modeles", "claude-haiku-5-5").split(",")).map(String::strip)
                .filter(m -> !m.isEmpty()).toList();
    }

    public static String modele() {
        return modeles().getFirst();
    }

    public static ConfigurableApplicationContext demarrer(String version) {
        return new SpringApplicationBuilder(ServeurMcpApplication.class)
                .run("--server.port=0", "--catalogue.version=" + version, "--spring.main.banner-mode=off");
    }

    public static String url(ConfigurableApplicationContext serveur) {
        return "http://localhost:" + serveur.getEnvironment().getProperty("local.server.port");
    }

    public static McpSyncClient client(String url) {
        McpSyncClient client = McpClient.sync(HttpClientStreamableHttpTransport.builder(url).build()).build();
        client.initialize();
        return client;
    }

    public static AnthropicChatModel modele(McpSyncClient client, String nom) {
        return AnthropicChatModel.builder().options(AnthropicChatOptions.builder().model(nom).maxTokens(1024)
                .toolCallbacks(new SyncMcpToolCallbackProvider(client).getToolCallbacks()).build()).build();
    }
}
