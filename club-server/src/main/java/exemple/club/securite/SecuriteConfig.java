package exemple.club.securite;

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
class SecuriteConfig {

    @Bean
    @ConditionalOnProperty(name = "club.securite.active", havingValue = "true")
    SecurityFilterChain securiteOAuth2(HttpSecurity http, @Value("${club.securite.ressource}") String ressource,
            @Value("${club.securite.emetteur}") String emetteur) throws Exception {
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> {
                }).protectedResourceMetadata(m -> m.protectedResourceMetadataCustomizer(b -> {
                    b.resource(ressource).authorizationServer(emetteur).tlsClientCertificateBoundAccessTokens(false);
                    new TreeSet<>(ScopesOutils.PAR_OUTIL.values()).forEach(b::scope);
                })))
                .addFilterAfter(new FiltreScopeOutil(ScopesOutils.PAR_OUTIL, new BearerTokenAccessDeniedHandler()),
                        AuthorizationFilter.class)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "club.securite.active", havingValue = "false", matchIfMissing = true)
    SecurityFilterChain sansAuthentification(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable()).authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
    }
}
