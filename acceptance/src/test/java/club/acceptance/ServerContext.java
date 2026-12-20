package club.acceptance;

import org.springframework.boot.test.context.SpringBootTest;

import example.club.McpServerApplication;
import io.cucumber.spring.CucumberContextConfiguration;

@CucumberContextConfiguration
@SpringBootTest(classes = McpServerApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ServerContext {
}
