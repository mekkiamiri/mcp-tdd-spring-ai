package example.club.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.ServerHttpHeaderValidator;

@Configuration(proxyBeanMethods = false)
class DnsRebindingProtection {

    @Bean
    ServerHttpHeaderValidator headerValidator(TransportProperties transport) {
        return DefaultServerTransportSecurityValidator.builder().allowedOrigins(transport.origins())
                .allowedHosts(transport.hosts()).build();
    }
}
