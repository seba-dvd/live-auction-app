package ro.unitbv.liveauction.user.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import ro.unitbv.liveauction.user.controller.UserHeaders;

/**
 * Lets a request to {@code /internal/**} through only when {@code X-Internal-Key} equals
 * {@code app.internal-api-key}; otherwise answers 401 {@code INTERNAL_KEY_INVALID} (docs/api-contracts.md §8).
 * Other paths are not touched. Registered in the security filter chain by {@link SecurityConfig}, not as a bean,
 * so the servlet container does not run it a second time.
 */
public class InternalKeyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(InternalKeyFilter.class);

    /**
     * Matches the decoded path, exactly like the controllers. Comparing the raw request URI would let
     * {@code /%69nternal/**} reach them without a key.
     */
    private static final RequestMatcher INTERNAL_PATHS =
            PathPatternRequestMatcher.withDefaults().matcher("/internal/**");

    private final byte[] expectedKey;

    public InternalKeyFilter(String internalApiKey) {
        if (internalApiKey == null || internalApiKey.isBlank()) {
            throw new IllegalStateException("app.internal-api-key (INTERNAL_API_KEY) must be set");
        }
        this.expectedKey = internalApiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !INTERNAL_PATHS.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String sent = request.getHeader(UserHeaders.INTERNAL_KEY);
        // Constant-time comparison: the answer time does not reveal how many leading characters were right.
        if (sent != null && MessageDigest.isEqual(expectedKey, sent.getBytes(StandardCharsets.UTF_8))) {
            chain.doFilter(request, response);
            return;
        }
        log.warn("Rejected an internal call with a {} X-Internal-Key from {}", sent == null ? "missing" : "wrong",
                request.getRemoteAddr());
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("""
                {"type":"about:blank","title":"Unauthorized","status":401,\
                "detail":"Cheia internă lipsește sau este greșită.","instance":"%s","code":"INTERNAL_KEY_INVALID"}"""
                .formatted(jsonEscape(request.getRequestURI())));
    }

    private static String jsonEscape(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }
}
