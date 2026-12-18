package io.github.aterayuccy.holdings;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
final class BrowserSecurityHeaders extends OncePerRequestFilter {
    // Angular inserts component style sheets at runtime. Scripts and event handlers
    // remain external-only (the production build disables critical CSS inlining).
    private static final String POLICY = String.join("; ",
            "default-src 'none'", "base-uri 'self'", "frame-ancestors 'none'",
            "form-action 'self'", "script-src 'self'", "connect-src 'self'",
            "img-src 'self'", "font-src 'self'", "style-src 'self' 'unsafe-inline'",
            "style-src-attr 'none'", "trusted-types angular", "require-trusted-types-for 'script'");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        response.setHeader("Content-Security-Policy", POLICY);
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()");
        response.setHeader("Cross-Origin-Resource-Policy", "same-origin");
        response.setHeader("Cross-Origin-Opener-Policy", "same-origin");
        String path = request.getServletPath();
        if (path.startsWith("/api/") || path.equals("/portfolio") || path.equals("/portfolio/")) {
            response.setHeader("X-Robots-Tag", "noindex");
        }
        switch (path) {
            case "/", "/index.html" -> publicPage(response, "/");
            case "/guide", "/guide/" -> publicPage(response, "/guide");
            case "/portfolio", "/portfolio/" -> response.setHeader("Cache-Control", "no-cache");
        }
        chain.doFilter(request, response);
    }

    private static void publicPage(HttpServletResponse response, String path) {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Link", "<https://holdings.alwaysdata.net" + path + ">; rel=\"canonical\"");
    }
}
