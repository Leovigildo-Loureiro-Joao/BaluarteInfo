package com.igreja.api.health;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component("cloudinaryHealthIndicator")
public class CloudinaryHealthIndicator extends CachedHealthIndicator {

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final RestTemplate restTemplate;

    public CloudinaryHealthIndicator(
            @Value("${cloudinary.url:${CLOUDINARY_URL:}}") String cloudinaryUrl,
            @Value("${cloudinary.cloud_name:${CLOUDINARY_CLOUD_NAME:}}") String cloudName,
            @Value("${cloudinary.api_key:${CLOUDINARY_API_KEY:}}") String apiKey,
            @Value("${cloudinary.api_secret:${CLOUDINARY_API_SECRET:}}") String apiSecret) {
        Credentials credentials = resolveCredentials(cloudinaryUrl, cloudName, apiKey, apiSecret);
        this.cloudName = credentials.cloudName();
        this.apiKey = credentials.apiKey();
        this.apiSecret = credentials.apiSecret();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(3).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(3).toMillis());
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    protected Health checkHealth() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            return Health.down().withDetail("service", "cloudinary")
                    .withDetail("available", false)
                    .withDetail("reason", "not_configured")
                    .build();
        }
        return check("cloudinary", () -> {
            String url = "https://api.cloudinary.com/v1_1/%s/ping".formatted(cloudName);
            HttpHeaders headers = new HttpHeaders();
            String credentials = Base64.getEncoder().encodeToString(
                    (apiKey + ":" + apiSecret).getBytes(StandardCharsets.UTF_8));
            headers.set(HttpHeaders.AUTHORIZATION, "Basic " + credentials);
            restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            return Boolean.TRUE;
        });
    }

    private static Credentials resolveCredentials(String cloudinaryUrl, String cloudName, String apiKey, String apiSecret) {
        String name = trim(cloudName);
        String key = trim(apiKey);
        String secret = trim(apiSecret);
        if (cloudinaryUrl == null || cloudinaryUrl.isBlank()) {
            return new Credentials(name, key, secret);
        }
        try {
            URI uri = URI.create(cloudinaryUrl.trim());
            String userInfo = uri.getRawUserInfo();
            String[] parts = userInfo == null ? new String[0] : userInfo.split(":", 2);
            return new Credentials(
                    name.isBlank() ? trim(uri.getHost()) : name,
                    key.isBlank() && parts.length == 2 ? parts[0] : key,
                    secret.isBlank() && parts.length == 2 ? parts[1] : secret);
        } catch (IllegalArgumentException exception) {
            return new Credentials(name, key, secret);
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private record Credentials(String cloudName, String apiKey, String apiSecret) {
    }
}
