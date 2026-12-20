package tests.r10;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;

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

    static MockMvcRequestBuilder refund(MockMvcTester mvc) {
        return mvc.post().uri("/mcp").contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "application/json, text/event-stream").header("Mcp-Method", "tools/call")
                .header("Mcp-Name", "refund_ticket").header("MCP-Protocol-Version", "2026-07-28")
                .header("Host", "localhost").content(REFUND);
    }

    @Autowired
    MockMvcTester mvc;

    @DynamicPropertySource
    static void security(DynamicPropertyRegistry properties) {
        properties.add("club.security.enabled", () -> "true");
        properties.add("club.security.resource", () -> Tokens.RESOURCE);
        properties.add("club.security.issuer", () -> Tokens.ISSUER);
    }

    MockMvcRequestBuilder call(String token) {
        MockMvcRequestBuilder request = refund(mvc);
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }

    static String wwwAuthenticate(HttpHeaders headers) {
        return headers.getFirst(HttpHeaders.WWW_AUTHENTICATE);
    }

    @Test
    void s1_without_a_token_401_and_www_authenticate_gives_the_metadata_address() {
        assertThat(call(null)).hasStatus(HttpStatus.UNAUTHORIZED).headers()
                .satisfies(headers -> assertThat(wwwAuthenticate(headers)).contains("resource_metadata="));
    }

    @Test
    void s2_an_expired_token_is_refused() {
        assertThat(call(Tokens.token(Tokens.ISSUER, Tokens.RESOURCE, "tickets:refund",
                Instant.now().minusSeconds(3600)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void s3_a_token_issued_for_another_service_is_refused() {
        assertThat(call(Tokens.token(Tokens.ISSUER, "https://api.shop.club.test", "tickets:refund",
                Instant.now().plusSeconds(600)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void s4_a_token_from_another_issuer_is_refused() {
        assertThat(call(Tokens.token("http://issuer.pirate.test", Tokens.RESOURCE, "tickets:refund",
                Instant.now().plusSeconds(600)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void s5_a_missing_scope_for_the_tool_gives_403() {
        assertThat(call(Tokens.valid("tickets:read"))).hasStatus(HttpStatus.FORBIDDEN).headers()
                .satisfies(headers -> assertThat(wwwAuthenticate(headers)).contains("insufficient_scope"));
    }

    @Test
    void s6_a_valid_token_with_the_right_scope_refunds() {
        assertThat(call(Tokens.valid("tickets:refund"))).hasStatusOk();
    }

    @Test
    void s7_a_token_issued_for_another_mcp_server_is_refused() {
        assertThat(call(Tokens.token(Tokens.ISSUER, "http://localhost:9999/mcp", "tickets:refund",
                Instant.now().plusSeconds(600)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void s8_the_protected_resource_metadata_lists_resource_issuer_and_scopes() {
        assertThat(mvc.get().uri("/.well-known/oauth-protected-resource")).hasStatusOk().bodyJson().satisfies(
                json -> assertThat(json).extractingPath("$.resource").isEqualTo(Tokens.RESOURCE),
                json -> assertThat(json).extractingPath("$.authorization_servers[0]").isEqualTo(Tokens.ISSUER),
                json -> assertThat(json).extractingPath("$.scopes_supported").asArray()
                        .contains("tickets:read", "tickets:refund", "tickets:exchange"));
    }
}
