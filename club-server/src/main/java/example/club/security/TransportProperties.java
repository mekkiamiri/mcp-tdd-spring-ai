package example.club.security;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("club.transport")
record TransportProperties(List<String> origins, List<String> hosts) {
}
