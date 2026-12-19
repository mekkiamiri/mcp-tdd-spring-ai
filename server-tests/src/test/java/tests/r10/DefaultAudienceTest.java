package tests.r10;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import example.club.McpServerApplication;

@SpringBootTest(classes = McpServerApplication.class)
@AutoConfigureMockMvc
class DefaultAudienceTest {

    @Autowired
    MockMvc mvc;

    @DynamicPropertySource
    static void startupConfiguration(DynamicPropertyRegistry properties) {
        properties.add("club.security.enabled", () -> "true");
        properties.add("club.security.resource", () -> Tokens.RESOURCE);
        properties.add("club.security.issuer", () -> Tokens.ISSUER);
        properties.add("spring.security.oauth2.resourceserver.jwt.audiences", () -> "");
    }

    @Test
    void trap_without_the_audiences_line_a_token_issued_for_another_service_passes() throws Exception {
        mvc.perform(OAuth2SecurityTest.refund()
                .header("Authorization", "Bearer " + Tokens.token(Tokens.ISSUER, "https://api.shop.club.test",
                        "tickets:refund", Instant.now().plusSeconds(600))))
                .andExpect(status().isOk());
    }
}
