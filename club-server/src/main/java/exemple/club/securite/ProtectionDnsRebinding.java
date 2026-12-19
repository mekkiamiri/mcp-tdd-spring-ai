package exemple.club.securite;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.ServerHttpHeaderValidator;

@Configuration(proxyBeanMethods = false)
class ProtectionDnsRebinding {

    @Bean
    ServerHttpHeaderValidator validateurEnTetes(@Value("${club.transport.origines}") List<String> origines,
            @Value("${club.transport.hotes}") List<String> hotes) {
        return DefaultServerTransportSecurityValidator.builder().allowedOrigins(origines).allowedHosts(hotes).build();
    }
}
