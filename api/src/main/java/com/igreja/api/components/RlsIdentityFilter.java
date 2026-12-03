package com.igreja.api.components;

import java.io.IOException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import com.igreja.api.security.AuthenticatedUser;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Sets transaction-local PostgreSQL RLS context around all database work in an HTTP request. */
@Component
public class RlsIdentityFilter extends OncePerRequestFilter {
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transaction;

    public RlsIdentityFilter(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        String userId = principal instanceof AuthenticatedUser user ? Long.toString(user.id()) : "";
        String admin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())) ? "true" : "false";
        String authFlow = request.getServletPath().startsWith("/auth/") ? "true" : "false";

        try {
            transaction.executeWithoutResult(status -> {
                jdbcTemplate.queryForObject(
                        "select set_config('app.user_id', ?, true) || " +
                        "set_config('app.is_admin', ?, true) || set_config('app.auth_flow', ?, true)",
                        String.class, userId, admin, authFlow);
                try {
                    chain.doFilter(request, response);
                } catch (IOException | ServletException exception) {
                    throw new FilterChainFailure(exception);
                }
            });
        } catch (FilterChainFailure failure) {
            if (failure.getCause() instanceof IOException io) throw io;
            if (failure.getCause() instanceof ServletException servlet) throw servlet;
            throw failure;
        }
    }

    private static final class FilterChainFailure extends RuntimeException {
        private FilterChainFailure(Exception cause) { super(cause); }
    }
}
