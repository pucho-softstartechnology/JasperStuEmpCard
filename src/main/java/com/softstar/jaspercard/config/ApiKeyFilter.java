package com.softstar.jaspercard.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Shared-secret check. Cards carry a student's photo and details, so in
 * production Liferay and this service agree on one key (CARD_API_KEY) and a
 * request without it gets 401. A blank key (local development) allows everything.
 * <p>
 * The key is read from the X-Api-Key header only, which keeps it out of URLs,
 * browser history and proxy logs.
 * <p>
 * Every path is checked except the design preview, which holds made-up data.
 * Naming the one open path, rather than the protected ones, means a path written
 * in an unusual way ("/%61pi/...") is refused and not let through.
 */
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    private static final String OPEN_PATH = "/preview";

    private final byte[] apiKey;

    public ApiKeyFilter(CardProperties props) {
        this.apiKey = props.apiKeyOrEmpty().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return apiKey.length == 0
                || OPEN_PATH.equals(request.getRequestURI())
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String provided = request.getHeader("X-Api-Key");
        if (provided != null && MessageDigest.isEqual(apiKey, provided.getBytes(StandardCharsets.UTF_8))) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"Missing or invalid API key\"}");
    }
}
