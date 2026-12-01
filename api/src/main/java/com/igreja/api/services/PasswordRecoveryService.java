package com.igreja.api.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import com.igreja.api.models.PasswordResetTokenModel;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.PasswordResetTokenRepository;
import com.igreja.api.repositories.UserRepository;

@Service
public class PasswordRecoveryService {
    private static final Logger log = LoggerFactory.getLogger(PasswordRecoveryService.class);
    private static final long TOKEN_LIFETIME_MINUTES = 30;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final EmailTemplateService emailTemplateService;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final String sender;
    private final String frontendUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecoveryService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            JavaMailSender mailSender,
            EmailTemplateService emailTemplateService,
            PasswordEncoder passwordEncoder,
            SessionService sessionService,
            @Value("${spring.mail.username:}") String sender,
            @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
        this.emailTemplateService = emailTemplateService;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.sender = sender;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public void requestRecovery(String email) {
        Optional<UserModel> candidate = userRepository.findByEmailIgnoreCase(email.trim());
        if (candidate.isEmpty()) return;

        UserModel user = candidate.get();
        tokenRepository.deleteByUser_Id(user.getId());
        String rawToken = newToken();
        PasswordResetTokenModel resetToken = new PasswordResetTokenModel();
        resetToken.setUser(user);
        resetToken.setTokenHash(hash(rawToken));
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(TOKEN_LIFETIME_MINUTES));
        tokenRepository.save(resetToken);

        String link = UriComponentsBuilder.fromUriString(frontendUrl)
                .path("/auth/reset-password")
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            if (sender != null && !sender.isBlank()) helper.setFrom(sender);
            helper.setTo(user.getEmail());
            helper.setSubject("Redefine a tua palavra-passe | Igreja Baluarte");
            helper.setText(emailTemplateService.passwordRecovery(
                    user.getNome(), link, TOKEN_LIFETIME_MINUTES), true);
            mailSender.send(message);
        } catch (MailException | MessagingException exception) {
            tokenRepository.delete(resetToken);
            log.error("Não foi possível enviar a mensagem de recuperação da palavra-passe.", exception);
        }
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordResetTokenModel resetToken = tokenRepository.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(this::invalidToken);
        LocalDateTime now = LocalDateTime.now();
        if (resetToken.getUsedAt() != null || !resetToken.getExpiresAt().isAfter(now)) {
            throw invalidToken();
        }

        UserModel user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        resetToken.setUsedAt(now);
        tokenRepository.save(resetToken);
        sessionService.revokeAllForUser(user.getEmail());
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        if (token == null || token.isBlank()) throw invalidToken();
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 não está disponível", exception);
        }
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token inválido ou expirado.");
    }
}
