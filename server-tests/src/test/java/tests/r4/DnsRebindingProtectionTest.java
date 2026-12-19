package tests.r4;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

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
    MockMvc mvc;

    ResultActions discover(String host, String origin) throws Exception {
        var request = post("/mcp").contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "application/json, text/event-stream").header("Mcp-Method", "server/discover")
                .header("MCP-Protocol-Version", "2026-07-28").header("Host", host).content(DISCOVERY);
        if (origin != null) {
            request.header("Origin", origin);
        }
        return mvc.perform(request);
    }

    @Test
    void a_local_page_with_localhost_host_and_origin_is_served() throws Exception {
        discover("localhost:47691", "http://localhost:47691").andExpect(status().isOk());
        discover("127.0.0.1:47691", "http://127.0.0.1:47691").andExpect(status().isOk());
    }

    @Test
    void a_client_without_origin_like_a_command_line_agent_is_served() throws Exception {
        discover("localhost:8080", null).andExpect(status().isOk());
    }

    @Test
    void a_page_from_another_site_targeting_the_local_server_is_refused() throws Exception {
        discover("localhost:47691", "http://evil.example.com").andExpect(status().isForbidden());
    }

    @Test
    void a_domain_name_rebound_to_127_0_0_1_is_refused_by_the_host_header() throws Exception {
        discover("evil.example.com", "http://evil.example.com").andExpect(status().is4xxClientError());
        discover("evil.example.com", null).andExpect(status().is4xxClientError());
    }
}
