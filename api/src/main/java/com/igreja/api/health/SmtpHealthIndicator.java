package com.igreja.api.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

@Component("smtpHealthIndicator")
public class SmtpHealthIndicator extends CachedHealthIndicator {

    private final JavaMailSender mailSender;
    private final String username;
    private final String password;

    public SmtpHealthIndicator(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password) {
        this.mailSender = mailSender;
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password.trim();
    }

    @Override
    protected Health checkHealth() {
        if (username.isBlank() || password.isBlank() || !(mailSender instanceof JavaMailSenderImpl sender)) {
            return Health.down().withDetail("service", "smtp")
                    .withDetail("available", false)
                    .withDetail("reason", "not_configured")
                    .build();
        }
        return check("smtp", () -> {
            try {
                sender.testConnection();
                return Boolean.TRUE;
            } catch (Exception exception) {
                throw new IllegalStateException("SMTP connection failed", exception);
            }
        });
    }
}
