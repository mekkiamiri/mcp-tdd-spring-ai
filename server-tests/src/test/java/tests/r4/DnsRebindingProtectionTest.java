package tests.r4;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;

import example.club.McpServerApplication;

@SpringBootTest(classes = McpServerApplication.class)
@AutoConfigureMockMvc
class DnsRebindingProtectionTest {

    static final String DISCOVERY = """
            {"jsonrpc":"2.0","id":1,"method":"server/discover","params":{"_meta":{\
            "io.modelcontextprotocol/protocolVersion":"2026-07-28",\
            "io.modelcontextprotocol/clientInfo":{"name":"server-tests","version":"0.1.0"},\
            "io.modelcontextprotocol/clientCapabilities":{}}}}""";

    @Autowired
    MockMvcTester mvc;

    MockMvcRequestBuilder discover(String host, String origin) {
        MockMvcRequestBuilder request = mvc.post().uri("/mcp").contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "application/json, text/event-stream").header("Mcp-Method", "server/discover")
                .header("MCP-Protocol-Version", "2026-07-28").header("Host", host).content(DISCOVERY);
        return origin == null ? request : request.header("Origin", origin);
    }

    @Test
    void a_local_page_with_localhost_host_and_origin_is_served() {
        assertThat(discover("localhost:47691", "http://localhost:47691")).hasStatusOk();
        assertThat(discover("127.0.0.1:47691", "http://127.0.0.1:47691")).hasStatusOk();
    }

    @Test
    void a_client_without_origin_like_a_command_line_agent_is_served() {
        assertThat(discover("localhost:8080", null)).hasStatusOk();
    }

    @Test
    void a_page_from_another_site_targeting_the_local_server_is_refused() {
        assertThat(discover("localhost:47691", "http://evil.example.com")).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void a_domain_name_rebound_to_127_0_0_1_is_refused_by_the_host_header() {
        assertThat(discover("evil.example.com", "http://evil.example.com")).hasStatus4xxClientError();
        assertThat(discover("evil.example.com", null)).hasStatus4xxClientError();
    }
}
