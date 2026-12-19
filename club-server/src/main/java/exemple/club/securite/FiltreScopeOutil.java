package exemple.club.securite;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class FiltreScopeOutil extends OncePerRequestFilter {

    private final Map<String, String> scopes;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final AccessDeniedHandler refus;

    FiltreScopeOutil(Map<String, String> scopes, AccessDeniedHandler refus) {
        this.scopes = scopes;
        this.refus = refus;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest requete) {
        return !"POST".equals(requete.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        byte[] corps = requete.getInputStream().readAllBytes();
        String scope = scopeRequis(corps);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (scope != null && (auth == null
                || auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("SCOPE_" + scope)))) {
            refus.handle(requete, reponse, new AccessDeniedException("scope " + scope + " requis"));
            return;
        }
        chaine.doFilter(new CorpsRelu(requete, corps), reponse);
    }

    private String scopeRequis(byte[] corps) {
        try {
            JsonNode message = JSON.readTree(corps);
            if (!"tools/call".equals(message.path("method").asString(""))) {
                return null;
            }
            return scopes.get(message.path("params").path("name").asString(""));
        } catch (RuntimeException e) {
            return null;
        }
    }

    static final class CorpsRelu extends HttpServletRequestWrapper {

        private final byte[] corps;

        CorpsRelu(HttpServletRequest requete, byte[] corps) {
            super(requete);
            this.corps = corps;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream flux = new ByteArrayInputStream(corps);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return flux.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return flux.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return flux.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener ecouteur) {
                    throw new UnsupportedOperationException();
                }
            };
        }
    }
}
