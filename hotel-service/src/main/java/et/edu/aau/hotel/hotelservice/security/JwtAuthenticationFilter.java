package et.edu.aau.hotel.hotelservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ProblemDetailSecurityHandlers securityHandlers;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   ProblemDetailSecurityHandlers securityHandlers) {
        this.jwtService = jwtService;
        this.securityHandlers = securityHandlers;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String path = applicationPath(request);
        return path.equals("/actuator/health") || path.startsWith("/api/internal/");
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
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            SecurityContextHolder.clearContext();
            securityHandlers.writeProblem(response, request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED, "Invalid JWT", "Bearer token is empty");
            return;
        }

        try {
            Claims claims = jwtService.parseAndValidate(token);
            AuthenticatedUser principal = jwtService.extractUser(claims);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name()))
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException ex) {
            SecurityContextHolder.clearContext();
            securityHandlers.writeProblem(response, request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED, "JWT expired", "Your access token has expired. Please log in again.");
        } catch (SignatureException ex) {
            SecurityContextHolder.clearContext();
            securityHandlers.writeProblem(response, request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED, "Invalid JWT signature",
                    "The access token signature is invalid or the token has been tampered with.");
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            securityHandlers.writeProblem(response, request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED, "Invalid JWT", "The access token is invalid or malformed.");
        }
    }
}
