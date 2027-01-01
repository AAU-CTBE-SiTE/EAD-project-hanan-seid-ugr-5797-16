package et.edu.aau.hotel.hotelservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Protects /api/internal/** endpoints using a shared secret header
 * (X-Internal-Service-Key) validated with constant-time comparison.
 */
@Component
public class InternalServiceAuthFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Internal-Service-Key";

    private final byte[] expectedKeyBytes;
    private final ProblemDetailSecurityHandlers securityHandlers;

    public InternalServiceAuthFilter(InternalServiceProperties properties,
                                     ProblemDetailSecurityHandlers securityHandlers) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "security.internal.api-key (INTERNAL_SERVICE_KEY env var) must be configured");
        }
        this.expectedKeyBytes = properties.apiKey().getBytes(StandardCharsets.UTF_8);
        this.securityHandlers = securityHandlers;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String path = applicationPath(request);
        return !path.startsWith("/api/internal/");
    }

    private String applicationPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String providedKey = request.getHeader(HEADER_NAME);
        if (providedKey == null || providedKey.isBlank()) {
            SecurityContextHolder.clearContext();
            securityHandlers.writeProblem(response, request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED, "Unauthorized", "Missing internal service key");
            return;
        }

        byte[] providedBytes = providedKey.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedKeyBytes, providedBytes)) {
            SecurityContextHolder.clearContext();
            securityHandlers.writeProblem(response, request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED, "Unauthorized", "Invalid internal service key");
            return;
        }

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "internal-service",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_INTERNAL_SERVICE"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
        filterChain.doFilter(request, response);
    }
}
