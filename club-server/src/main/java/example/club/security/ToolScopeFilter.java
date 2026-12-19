package example.club.security;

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

class ToolScopeFilter extends OncePerRequestFilter {

    private final Map<String, String> scopes;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final AccessDeniedHandler denial;

    ToolScopeFilter(Map<String, String> scopes, AccessDeniedHandler denial) {
        this.scopes = scopes;
        this.denial = denial;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        byte[] body = request.getInputStream().readAllBytes();
        String scope = requiredScope(body);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (scope != null && (auth == null
                || auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("SCOPE_" + scope)))) {
            denial.handle(request, response, new AccessDeniedException("scope " + scope + " required"));
            return;
        }
        chain.doFilter(new ReplayedBody(request, body), response);
    }

    private String requiredScope(byte[] body) {
        try {
            JsonNode message = JSON.readTree(body);
            if (!"tools/call".equals(message.path("method").asString(""))) {
                return null;
            }
            return scopes.get(message.path("params").path("name").asString(""));
        } catch (RuntimeException e) {
            return null;
        }
    }

    static final class ReplayedBody extends HttpServletRequestWrapper {

        private final byte[] body;

        ReplayedBody(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream stream = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return stream.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return stream.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return stream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException();
                }
            };
        }
    }
}
