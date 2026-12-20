package io.github.mekkiamiri.toolchoice.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.net.URI;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.mekkiamiri.toolchoice.domain.CatalogFingerprint;
import io.github.mekkiamiri.toolchoice.domain.DescribedTool;
import tools.jackson.databind.json.JsonMapper;

class CatalogReaderTest {

    static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void an_sse_stream_response_is_read() {
        String stream = "event: message\nid: 1\ndata: {\"jsonrpc\":\"2.0\",\"id\":\"other\",\"result\":{}}\n\n"
                + "data: {\"jsonrpc\":\"2.0\",\"id\":\"list\",\"result\":{\"tools\":[]}}\n\n";
        assertThat(CatalogReader.message("text/event-stream", stream, "list").path("result").has("tools")).isTrue();
    }

    @Test
    void a_json_response_is_read() {
        assertThat(CatalogReader.message("application/json; charset=utf-8",
                "{\"jsonrpc\":\"2.0\",\"id\":\"list\",\"result\":{\"tools\":[]}}", "list").path("id").asString())
                .isEqualTo("list");
    }

    @Test
    void a_json_rpc_error_is_reported() {
        assertThatIllegalStateException().isThrownBy(() -> CatalogReader.message("application/json",
                "{\"jsonrpc\":\"2.0\",\"id\":\"list\",\"error\":{\"code\":-32601,\"message\":\"unknown\"}}", "list"))
                .withMessage("the MCP server refuses list: unknown");
        assertThatIllegalStateException().isThrownBy(() -> CatalogReader.message("text/event-stream",
                "data: {\"jsonrpc\":\"2.0\",\"id\":\"x\"}\n\n", "list"))
                .withMessage("no response to list in the MCP server stream");
    }

    @Test
    void an_unreachable_server_is_reported_with_its_address() {
        assertThatIllegalStateException().isThrownBy(() -> new CatalogReader(URI.create("http://127.0.0.1:1/mcp")).toolsList())
                .withMessageStartingWith("MCP server unreachable: http://127.0.0.1:1/mcp");
    }

    @Test
    void the_root_schema_keyword_that_the_model_never_reads_leaves_the_fingerprint_unchanged() {
        String bare = """
                {"tools":[{"name":"refund_ticket","title":"refund_ticket","description":"Refunds.",\
                "inputSchema":{"type":"object","properties":{"ticket_number":{"type":"string"}},\
                "required":["ticket_number"]}}]}""";
        String annotated = """
                {"tools":[{"name":"refund_ticket","description":"Refunds.",\
                "inputSchema":{"$schema":"https://json-schema.org/draft/2020-12/schema","type":"object",\
                "properties":{"ticket_number":{"type":"string"}},"required":["ticket_number"]}}]}""";

        List<DescribedTool> withoutKeyword = CatalogReader.described(JSON.readTree(bare));
        List<DescribedTool> withKeyword = CatalogReader.described(JSON.readTree(annotated));

        assertThat(withKeyword).isEqualTo(withoutKeyword);
        assertThat(withKeyword.getFirst().schema()).doesNotContain("$schema").contains("ticket_number");
        assertThat(CatalogFingerprint.of(withKeyword)).isEqualTo(CatalogFingerprint.of(withoutKeyword));
    }

    @Test
    void a_schema_keyword_inside_a_property_is_kept() {
        String nested = """
                {"tools":[{"name":"t","description":"d","inputSchema":{"type":"object",\
                "properties":{"p":{"$schema":"x","type":"string"}}}}]}""";

        assertThat(CatalogReader.described(JSON.readTree(nested)).getFirst().schema()).contains("$schema");
    }
}
