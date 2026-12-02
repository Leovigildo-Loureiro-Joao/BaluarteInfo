package com.igreja.api.services;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

class EmailTemplateServiceTest {

    @Test
    void rendersPasswordRecoveryTemplateWithBrandingAndResetLink() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCacheable(false);
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        EmailTemplateService service = new EmailTemplateService(templateEngine);

        String html = service.passwordRecovery(
                "Ana & Miguel", "https://portal.example/auth/reset-password?token=abc", 30);

        assertTrue(html.contains("IGREJA BALUARTE"));
        assertTrue(html.contains("Redefinir palavra-passe"));
        assertTrue(html.contains("Ana &amp; Miguel"));
        assertTrue(html.contains("https://portal.example/auth/reset-password?token=abc"));
        assertTrue(html.contains("30 minutos"));
    }
}
