package com.igreja.api.health;

import java.net.URI;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Component("geminiHealthIndicator")
public class GeminiHealthIndicator extends CachedHealthIndicator {

    private final String apiKey;
    private final String model;
    private final URI modelUri;
    private final RestTemplate restTemplate;

    public GeminiHealthIndicator(
            @Value("${gemini.api.key:${GEMINI_API_KEY:${GEMENI_API_KEY:}}}") String apiKey,
            @Value("${gemini.model:${GEMINI_MODEL:gemini-2.5-flash}}") String model,
            @Value("${gemini.api.base-url:${GEMINI_API_BASE_URL:https://generativelanguage.googleapis.com}}") String baseUrl,
            @Value("${gemini.api.version:${GEMINI_API_VERSION:v1beta}}") String apiVersion) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = cleanModel(model);
        this.modelUri = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment(apiVersion, "models", this.model)
                .build().encode().toUri();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(3).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(3).toMillis());
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    protected Health checkHealth() {
        if (apiKey.isBlank()) {
            return Health.down().withDetail("service", "gemini")
                    .withDetail("available", false)
                    .withDetail("reason", "not_configured")
                    .build();
        }
        return check("gemini", () -> {
            HttpHeaders headers = new HttpHeaders();
            headers.set("x-goog-api-key", apiKey);
            restTemplate.exchange(modelUri, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            return Boolean.TRUE;
        });
    }

    private static String cleanModel(String model) {
        String value = model == null ? "" : model.trim();
        return value.startsWith("models/") ? value.substring("models/".length()) : value;
    }
}
