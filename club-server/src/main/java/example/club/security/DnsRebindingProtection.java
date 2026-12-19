package example.club.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.ServerHttpHeaderValidator;

@Configuration(proxyBeanMethods = false)
class DnsRebindingProtection {

    @Bean
    ServerHttpHeaderValidator headerValidator(@Value("${club.transport.origins}") List<String> origins,
            @Value("${club.transport.hosts}") List<String> hosts) {
        return DefaultServerTransportSecurityValidator.builder().allowedOrigins(origins).allowedHosts(hosts).build();
    }
}
