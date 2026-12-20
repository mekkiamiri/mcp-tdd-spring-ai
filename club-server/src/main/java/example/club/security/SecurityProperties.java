package example.club.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("club.security")
record SecurityProperties(boolean enabled, String resource, String issuer) {
}
