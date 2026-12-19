package example.club.security;

import java.util.TreeSet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    @Bean
    @ConditionalOnProperty(name = "club.security.enabled", havingValue = "true")
    SecurityFilterChain oauth2Security(HttpSecurity http, @Value("${club.security.resource}") String resource,
            @Value("${club.security.issuer}") String issuer) throws Exception {
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> {
                }).protectedResourceMetadata(m -> m.protectedResourceMetadataCustomizer(b -> {
                    b.resource(resource).authorizationServer(issuer).tlsClientCertificateBoundAccessTokens(false);
                    new TreeSet<>(ToolScopes.BY_TOOL.values()).forEach(b::scope);
                })))
                .addFilterAfter(new ToolScopeFilter(ToolScopes.BY_TOOL, new BearerTokenAccessDeniedHandler()),
                        AuthorizationFilter.class)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "club.security.enabled", havingValue = "false", matchIfMissing = true)
    SecurityFilterChain withoutAuthentication(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable()).authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
    }
}
