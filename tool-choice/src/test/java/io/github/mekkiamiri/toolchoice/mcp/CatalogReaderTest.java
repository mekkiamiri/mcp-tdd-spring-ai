package io.github.mekkiamiri.toolchoice.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.net.URI;

import org.junit.jupiter.api.Test;

class CatalogReaderTest {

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
}
