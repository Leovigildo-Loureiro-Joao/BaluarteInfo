package com.igreja.api.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.igreja.api.components.JwUtil;
import com.igreja.api.enums.UserStatus;
import com.igreja.api.models.SessionModel;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.SessionRepository;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final JwUtil jwtUtil;
    private final UserService userService;
    private final long refreshMaxAgeMs;
    private final SecureRandom secureRandom = new SecureRandom();

    public SessionService(
            SessionRepository sessionRepository,
            JwUtil jwtUtil,
            UserService userService,
            @Value("${jwt.refresh-max-age-ms:604800000}") long refreshMaxAgeMs) {
        this.sessionRepository = sessionRepository;
        this.jwtUtil = jwtUtil;
        this.userService = userService;
        this.refreshMaxAgeMs = refreshMaxAgeMs;
    }

    @Transactional
    public TokenPair create(UserModel user) {
        if (user.getStatus() != UserStatus.ATIVO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Conta indisponível para autenticação.");
        }
        LocalDateTime now = LocalDateTime.now();
        String refreshToken = newRefreshToken();
        SessionModel session = new SessionModel();
        session.setUser(user);
        session.setRefreshTokenHash(hash(refreshToken));
        session.setCreatedAt(now);
        session.setLastUsedAt(now);
        session.setExpiresAt(now.plusNanos(refreshMaxAgeMs * 1_000_000));
        sessionRepository.save(session);
        return new TokenPair(jwtUtil.generateToken(userService.buildUserDetails(user)), refreshToken);
    }

    @Transactional
    public TokenPair rotate(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw unauthorized();
        }
        SessionModel session = sessionRepository.findByRefreshTokenHashForUpdate(hash(refreshToken))
                .orElseThrow(this::unauthorized);
        LocalDateTime now = LocalDateTime.now();
        if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)) {
            throw unauthorized();
        }

        UserModel user = session.getUser();
        if (user.getStatus() != UserStatus.ATIVO) {
            session.setRevokedAt(now);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Conta indisponível para autenticação.");
        }

        String nextRefreshToken = newRefreshToken();
        session.setRefreshTokenHash(hash(nextRefreshToken));
        session.setLastUsedAt(now);
        sessionRepository.save(session);
        return new TokenPair(jwtUtil.generateToken(userService.buildUserDetails(user)), nextRefreshToken);
    }

    @Transactional
    public void revokeAllForUser(String email) {
        UserModel user = userService.loadUserByEmail(email);
        sessionRepository.deleteByUserId(user.getId());
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 não está disponível", exception);
        }
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido ou expirado. Faça login novamente.");
    }

    public record TokenPair(String token, String refreshToken) {
    }
}
