package com.igreja.api.components;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import tools.jackson.databind.ObjectMapper;
import com.igreja.api.dto.error.ApiErrorResponse;
import com.igreja.api.enums.UserStatus;
import com.igreja.api.models.UserModel;
import com.igreja.api.services.UserService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final UserService userDetailsService;
    private final JwUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final AuthCookies authCookies;
    private final RlsSystemContext rlsSystemContext;

    public JwtAuthenticationFilter(UserService userDetailsService, JwUtil jwtUtil, ObjectMapper objectMapper,
            AuthCookies authCookies, RlsSystemContext rlsSystemContext) {
        this.userDetailsService = userDetailsService;
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
        this.authCookies = authCookies;
        this.rlsSystemContext = rlsSystemContext;
    }

    // Rotas que não precisam de autenticação JWT
    private static final String[] PUBLIC_URLS = {
        "/auth/login",
        "/auth/register",
        "/auth/google",
        "/auth/refresh",
        "/auth/recuperar_password",
        "/auth/redefinir_password",
        "/public/inscritos",
        "/public/mensagem",
        "/health",
        "/swagger-ui/",
        "/v3/api-docs/",
        "/test/"
    };
    private static final String[] PUBLIC_GET_PREFIXES = {
        "/user/home",
        "/user/actividade",
        "/user/artigo",
        "/user/midia",
        "/user/vistos",
        "/user/comentario"
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getServletPath();
        response.setHeader("X-Auth-Access-Cookie-Present",
                Boolean.toString(authCookies.getAccessToken(request) != null));
        response.setHeader("X-Auth-Refresh-Cookie-Present",
                Boolean.toString(authCookies.getRefreshToken(request) != null));

        if (isStateChangingMethod(request.getMethod())
                && authCookies.hasAuthCookie(request)
                && !authCookies.isAllowedOrigin(request.getHeader("Origin"))) {
            writeErrorResponse(response, request, HttpStatus.FORBIDDEN, "Origem inválida",
                    "A origem da requisição não está autorizada.");
            return;
        }

        // Ignorar autenticação JWT para rotas públicas
        if (isPublicPath(request, path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authCookies.getAccessToken(request);
        final String authHeader = request.getHeader("Authorization");
        if ((token == null || token.isBlank()) && authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        if (token == null || token.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }
        String username = jwtUtil.extractUsername(token);

        if (username == null) {
            writeErrorResponse(
                    response,
                    request,
                    HttpStatus.UNAUTHORIZED,
                    "Token inválido",
                    "O token JWT é inválido ou expirou.");
            return;
        }

        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserModel userModel;
            try {
                userModel = rlsSystemContext.call(() -> userDetailsService.loadUserByEmail(username));
            } catch (UsernameNotFoundException ex) {
                writeErrorResponse(
                        response,
                        request,
                        HttpStatus.UNAUTHORIZED,
                        "Não autenticado",
                        "Utilizador não encontrado.");
                return;
            }
            UserDetails userDetails = userDetailsService.buildUserDetails(userModel);

            if (jwtUtil.validateToken(token, userDetails)) {
                if (!userDetailsService.isActiveForAccess(userModel)) {
                    writeErrorResponse(
                            response,
                            request,
                            HttpStatus.FORBIDDEN,
                            "Acesso bloqueado",
                            statusMessage(userModel.getStatus()));
                    return;
                }
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authToken);
            } else {
                writeErrorResponse(
                        response,
                        request,
                        HttpStatus.UNAUTHORIZED,
                        "Token inválido",
                        "O token JWT enviado não é válido.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isStateChangingMethod(String method) {
        return "POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method);
    }

    private String statusMessage(UserStatus status) {
        if (status == null) {
            return "Conta indisponível. Contacte o administrador.";
        }
        return switch (status) {
            case PENDENTE -> "Conta pendente de aprovação do administrador.";
            case BLOQUEADO -> "Conta bloqueada pelo administrador.";
            case INATIVO -> "Conta inativa. Faça login novamente.";
            case ATIVO -> "Conta ativa.";
        };
    }

    private void writeErrorResponse(
            HttpServletResponse response,
            HttpServletRequest request,
            HttpStatus status,
            String error,
            String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiErrorResponse body = new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                error,
                message,
                request.getRequestURI(),
                List.of());

        objectMapper.writeValue(response.getWriter(), body);
    }

    private boolean isPublicPath(HttpServletRequest request, String path) {
        for (String publicPath : PUBLIC_URLS) {
            if (path.startsWith(publicPath)) {
                return true;
            }
        }

        if ("GET".equalsIgnoreCase(request.getMethod())) {
            for (String prefix : PUBLIC_GET_PREFIXES) {
                if (path.startsWith(prefix)) {
                    return true;
                }
            }
        }

        return false;
    }
}
