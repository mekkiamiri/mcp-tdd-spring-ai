package io.github.mekkiamiri.toolchoice.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.mekkiamiri.toolchoice.domain.DescribedTool;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WitnessServerTest {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final String CATALOG = """
            {"tools":[
              {"name":"refund_ticket","description":"Refunds a purchased ticket.",
               "inputSchema":{"type":"object","required":["ticket_number"],
                 "properties":{"ticket_number":{"type":"string","description":"Ticket number."}}}},
              {"name":"search_match","description":"Searches the matches.","inputSchema":{"type":"object"}}
            ]}""";

    WitnessServer witness;
    HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void start() {
        witness = WitnessServer.start(JSON.readTree(CATALOG));
    }

    @AfterEach
    void stop() {
        witness.close();
    }

    @Test
    void the_witness_serves_the_same_catalog() {
        CatalogReader reader = new CatalogReader(witness.url());
        assertThat(reader.toolsList().path("tools")).isEqualTo(JSON.readTree(CATALOG).path("tools"));
        List<DescribedTool> tools = reader.tools();
        assertThat(tools).extracting(DescribedTool::name).containsExactly("refund_ticket", "search_match");
        assertThat(tools.getFirst().description()).isEqualTo("Refunds a purchased ticket.");
        assertThat(tools.getFirst().schema()).isEqualTo("{\"properties\":{\"ticket_number\":{\"description\":"
                + "\"Ticket number.\",\"type\":\"string\"}},\"required\":[\"ticket_number\"],\"type\":\"object\"}");
    }

    @Test
    void tools_call_is_refused_and_counted() throws Exception {
        JsonNode response = post("tools/call", """
                {"jsonrpc":"2.0","id":7,"method":"tools/call","params":{"name":"refund_ticket","arguments":{"ticket_number":"B-1"}}}""");
        assertThat(response.path("id").asInt()).isEqualTo(7);
        assertThat(response.path("result").path("isError").asBoolean()).isTrue();
        assertThat(response.path("result").path("content").get(0).path("text").asString()).contains("execution refused");
        assertThat(witness.toolCalls()).isEqualTo(1);
        assertThat(witness.calledTools()).containsExactly("refund_ticket");
    }

    @Test
    void server_discover_announces_spec_2026_07_28_and_the_tools() throws Exception {
        JsonNode response = post("server/discover", """
                {"jsonrpc":"2.0","id":"d","method":"server/discover","params":{}}""");
        assertThat(response.path("id").asString()).isEqualTo("d");
        assertThat(response.path("result").path("supportedVersions").get(0).asString()).isEqualTo("2026-07-28");
        assertThat(response.path("result").path("capabilities").has("tools")).isTrue();
        assertThat(response.path("result").path("_meta").path("io.modelcontextprotocol/serverInfo").path("name")
                .asString()).isEqualTo("tool-choice-witness");
    }

    @Test
    void initialize_and_ping_no_longer_exist_and_are_unknown_methods() throws Exception {
        assertThat(post("initialize", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}")
                .path("error").path("code").asInt()).isEqualTo(-32601);
        JsonNode unknown = post("ping", "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"ping\"}");
        assertThat(unknown.path("error").path("code").asInt()).isEqualTo(-32601);
        assertThat(witness.toolCalls()).isZero();
    }

    @Test
    void a_request_without_the_mcp_headers_is_refused_like_a_real_server_does() throws Exception {
        HttpResponse<String> withoutHeader = http.send(request()
                .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(withoutHeader.statusCode()).isEqualTo(400);
        assertThat(JSON.readTree(withoutHeader.body()).path("error").path("code").asInt()).isEqualTo(-32020);
    }

    @Test
    void tools_list_returns_a_complete_result_without_cache() throws Exception {
        JsonNode result = post("tools/list", "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/list\"}")
                .path("result");
        assertThat(result.path("tools")).isEqualTo(JSON.readTree(CATALOG).path("tools"));
        assertThat(result.path("resultType").asString()).isEqualTo("complete");
        assertThat(result.path("ttlMs").asInt()).isZero();
        assertThat(result.path("cacheScope").asString()).isEqualTo("private");
    }

    @Test
    void the_modern_sdk_client_lists_the_tools_and_its_call_is_refused() {
        McpSyncClient client = McpClient.sync(HttpClientMcpTransport.builder(witness.url()).build()).build();

        assertThat(client.listTools().list().tools()).extracting(McpSchema.Tool::name)
                .containsExactly("refund_ticket", "search_match");
        McpSchema.CallToolResult result = client.tool("refund_ticket").arguments(Map.of("ticket_number", "B-1"))
                .call();
        assertThat(result.isError()).isTrue();
        assertThat(((McpSchema.TextContent) result.content().getFirst()).text()).contains("execution refused");
        assertThat(witness.calledTools()).containsExactly("refund_ticket");
    }

    @Test
    void a_notification_gets_202_without_body_and_get_is_refused() throws Exception {
        HttpResponse<String> notification = http.send(request("notifications/cancelled")
                .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/cancelled\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(notification.statusCode()).isEqualTo(202);
        assertThat(notification.body()).isEmpty();
        HttpResponse<String> get = http.send(request().GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(get.statusCode()).isEqualTo(405);
    }

    @Test
    void after_stopping_the_witness_no_longer_answers() {
        witness.close();
        assertThatThrownBy(() -> post("tools/list", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}")).isInstanceOf(IOException.class);
    }

    @Test
    void the_url_points_to_the_local_mcp_endpoint() {
        assertThat(witness.url().toString()).matches("http://127\\.0\\.0\\.1:\\d+/mcp");
    }

    JsonNode post(String method, String body) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(request(method).POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
        return JSON.readTree(response.body());
    }

    HttpRequest.Builder request(String method) {
        return request().header("Mcp-Method", method).header("MCP-Protocol-Version", "2026-07-28");
    }

    HttpRequest.Builder request() {
        return HttpRequest.newBuilder(witness.url()).header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream");
    }
}
