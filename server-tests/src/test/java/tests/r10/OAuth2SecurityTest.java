package tests.r10;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import example.club.McpServerApplication;

@SpringBootTest(classes = McpServerApplication.class)
@AutoConfigureMockMvc
class OAuth2SecurityTest {

    static final String REFUND = """
            {"jsonrpc":"2.0","id":1,"method":"tools/call",\
            "params":{"name":"refund_ticket","arguments":{"ticket_number":"B-2026-0042"},"_meta":{\
            "io.modelcontextprotocol/protocolVersion":"2026-07-28",\
            "io.modelcontextprotocol/clientInfo":{"name":"server-tests","version":"0.1.0"},\
            "io.modelcontextprotocol/clientCapabilities":{}}}}""";

    static MockHttpServletRequestBuilder refund() {
        return post("/mcp").contentType(MediaType.APPLICATION_JSON).header("Accept", "application/json, text/event-stream")
                .header("Mcp-Method", "tools/call").header("Mcp-Name", "refund_ticket")
                .header("MCP-Protocol-Version", "2026-07-28").header("Host", "localhost").content(REFUND);
    }

    @Autowired
    MockMvc mvc;

    @DynamicPropertySource
    static void security(DynamicPropertyRegistry properties) {
        properties.add("club.security.enabled", () -> "true");
        properties.add("club.security.resource", () -> Tokens.RESOURCE);
        properties.add("club.security.issuer", () -> Tokens.ISSUER);
    }

    ResultActions call(String token) throws Exception {
        var request = refund();
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request);
    }

    @Test
    void s1_without_a_token_401_and_www_authenticate_gives_the_metadata_address() throws Exception {
        call(null).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("resource_metadata=")));
    }

    @Test
    void s2_an_expired_token_is_refused() throws Exception {
        call(Tokens.token(Tokens.ISSUER, Tokens.RESOURCE, "tickets:refund", Instant.now().minusSeconds(3600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void s3_a_token_issued_for_another_service_is_refused() throws Exception {
        call(Tokens.token(Tokens.ISSUER, "https://api.shop.club.test", "tickets:refund",
                Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void s4_a_token_from_another_issuer_is_refused() throws Exception {
        call(Tokens.token("http://issuer.pirate.test", Tokens.RESOURCE, "tickets:refund",
                Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void s5_a_missing_scope_for_the_tool_gives_403() throws Exception {
        call(Tokens.valid("tickets:read")).andExpect(status().isForbidden())
                .andExpect(header().string("WWW-Authenticate", containsString("insufficient_scope")));
    }

    @Test
    void s6_a_valid_token_with_the_right_scope_refunds() throws Exception {
        call(Tokens.valid("tickets:refund")).andExpect(status().isOk());
    }

    @Test
    void s7_a_token_issued_for_another_mcp_server_is_refused() throws Exception {
        call(Tokens.token(Tokens.ISSUER, "http://localhost:9999/mcp", "tickets:refund",
                Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void s8_the_protected_resource_metadata_lists_resource_issuer_and_scopes() throws Exception {
        mvc.perform(get("/.well-known/oauth-protected-resource")).andExpect(status().isOk())
                .andExpect(jsonPath("$.resource").value(Tokens.RESOURCE))
                .andExpect(jsonPath("$.authorization_servers[0]").value(Tokens.ISSUER))
                .andExpect(jsonPath("$.scopes_supported", hasItems("tickets:read", "tickets:refund", "tickets:exchange")));
    }
}
