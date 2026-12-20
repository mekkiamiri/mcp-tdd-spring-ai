package io.github.mekkiamiri.toolchoice.mcp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.github.mekkiamiri.toolchoice.domain.DescribedTool;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public final class CatalogReader {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String VERSION = "2026-07-28";
    private static final String SCHEMA_KEYWORD = "$schema";
    private static final String LIST = """
            {"jsonrpc":"2.0","id":"list","method":"tools/list","params":{"_meta":{\
            "io.modelcontextprotocol/protocolVersion":"2026-07-28",\
            "io.modelcontextprotocol/clientInfo":{"name":"tool-choice","version":"0.1.0"},\
            "io.modelcontextprotocol/clientCapabilities":{}}}}""";

    private final URI server;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public CatalogReader(URI server) {
        this.server = server;
    }

    public JsonNode toolsList() {
        return read(post(LIST), "list").path("result");
    }

    public List<DescribedTool> tools() {
        return described(toolsList());
    }

    static List<DescribedTool> described(JsonNode toolsList) {
        List<DescribedTool> tools = new ArrayList<>();
        for (JsonNode tool : toolsList.path("tools")) {
            JsonNode schema = sorted(tool.path("inputSchema"));
            if (schema instanceof ObjectNode root) {
                root.remove(SCHEMA_KEYWORD);
            }
            tools.add(new DescribedTool(tool.path("name").asString(), tool.path("description").asString(""),
                    JSON.writeValueAsString(schema)));
        }
        return tools;
    }

    static JsonNode message(String contentType, String body, String id) {
        JsonNode message = contentType.startsWith("text/event-stream") ? fromStream(body, id) : JSON.readTree(body);
        if (message.has("error")) {
            throw new IllegalStateException("the MCP server refuses " + id + ": "
                    + message.path("error").path("message").asString());
        }
        return message;
    }

    private static JsonNode fromStream(String body, String id) {
        for (String line : body.split("\n")) {
            if (line.startsWith("data:")) {
                JsonNode message = JSON.readTree(line.substring("data:".length()).trim());
                if (id.equals(message.path("id").asString())) {
                    return message;
                }
            }
        }
        throw new IllegalStateException("no response to " + id + " in the MCP server stream");
    }

    private static JsonNode read(HttpResponse<String> response, String id) {
        return message(response.headers().firstValue("Content-Type").orElse("application/json"), response.body(), id);
    }

    private HttpResponse<String> post(String body) {
        HttpRequest.Builder request = HttpRequest.newBuilder(server).timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
                .header("Mcp-Method", "tools/list").header("MCP-Protocol-Version", VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        try {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("MCP server unreachable: " + server, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("catalog read interrupted: " + server, e);
        }
    }

    private static JsonNode sorted(JsonNode node) {
        if (node.isObject()) {
            TreeMap<String, JsonNode> fields = new TreeMap<>();
            for (Map.Entry<String, JsonNode> field : node.properties()) {
                fields.put(field.getKey(), sorted(field.getValue()));
            }
            ObjectNode sorted = JSON.createObjectNode();
            fields.forEach(sorted::set);
            return sorted;
        }
        if (node.isArray()) {
            ArrayNode array = JSON.createArrayNode();
            node.forEach(element -> array.add(sorted(element)));
            return array;
        }
        return node;
    }
}
