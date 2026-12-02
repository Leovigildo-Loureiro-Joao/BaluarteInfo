package com.igreja.api.components;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class AuthCookies {
    public static final String ACCESS_COOKIE = "access_token";
    public static final String REFRESH_COOKIE = "refresh_token";

    private final boolean secure;
    private final String sameSite;
    private final long accessMaxAgeMs;
    private final long refreshMaxAgeMs;
    private final List<String> allowedOrigins;

    public AuthCookies(
            @Value("${app.auth-cookie.secure:false}") boolean secure,
            @Value("${app.auth-cookie.same-site:Lax}") String sameSite,
            @Value("${jwt.expiration-ms:86400000}") long accessMaxAgeMs,
            @Value("${jwt.refresh-max-age-ms:604800000}") long refreshMaxAgeMs,
            @Value("${app.cors.allowed-origins:http://127.0.0.1:3000,http://localhost:3000,http://127.0.0.1:5173,http://localhost:5173,http://127.0.0.1:5500,http://localhost:5500}") String allowedOrigins) {
        this.secure = secure;
        this.sameSite = sameSite;
        this.accessMaxAgeMs = accessMaxAgeMs;
        this.refreshMaxAgeMs = refreshMaxAgeMs;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(value -> !value.isBlank()).toList();
    }

    public void writeTokens(HttpServletResponse response, String accessToken, String refreshToken) {
        response.addHeader("Set-Cookie", cookie(ACCESS_COOKIE, accessToken, "/", accessMaxAgeMs).toString());
        response.addHeader("Set-Cookie", cookie(REFRESH_COOKIE, refreshToken, "/auth", refreshMaxAgeMs).toString());
        response.setHeader("X-Auth-Cookies-Set", "access,refresh");
    }

    public void clear(HttpServletResponse response) {
        response.addHeader("Set-Cookie", cookie(ACCESS_COOKIE, "", "/", 0).toString());
        response.addHeader("Set-Cookie", cookie(REFRESH_COOKIE, "", "/auth", 0).toString());
        response.setHeader("X-Auth-Cookies-Set", "cleared");
    }

    public String getAccessToken(HttpServletRequest request) {
        return getCookie(request, ACCESS_COOKIE);
    }

    public String getRefreshToken(HttpServletRequest request) {
        return getCookie(request, REFRESH_COOKIE);
    }

    public boolean hasAuthCookie(HttpServletRequest request) {
        return getAccessToken(request) != null || getRefreshToken(request) != null;
    }

    public boolean isAllowedOrigin(String origin) {
        return origin != null && allowedOrigins.contains(origin);
    }

    private ResponseCookie cookie(String name, String value, String path, long maxAgeMs) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(path)
                .maxAge(Duration.ofMillis(Math.max(0, maxAgeMs)))
                .build();
    }

    private String getCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }
}
