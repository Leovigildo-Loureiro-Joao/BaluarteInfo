package com.igreja.api.services;

import java.util.Map;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.server.ResponseStatusException;

import com.igreja.api.dto.user.GoogleTokenInfo;

@Service
public class GoogleOAuthService {
    private final String clientId;
    private final RestTemplate restTemplate;

    public GoogleOAuthService(@Value("${google.oauth.client-id:}") String clientId) {
        this.clientId = clientId;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restTemplate = new RestTemplate(requestFactory);
    }

    public GoogleTokenInfo verify(String credential) {
        if (clientId == null || clientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Google OAuth não configurado.");
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = restTemplate.getForObject(
                    "https://oauth2.googleapis.com/tokeninfo?id_token={token}",
                    Map.class,
                    credential);

            if (payload == null || payload.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token Google inválido.");
            }

            String aud = String.valueOf(payload.getOrDefault("aud", ""));
            if (!clientId.equals(aud)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token Google inválido.");
            }

            String email = String.valueOf(payload.getOrDefault("email", ""));
            String subject = String.valueOf(payload.getOrDefault("sub", ""));
            boolean emailVerificado = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("email_verified", "false")));
            if (email.isBlank() || subject.isBlank() || !emailVerificado) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token Google inválido.");
            }

            String nome = String.valueOf(payload.getOrDefault("name", email));
            String foto = String.valueOf(payload.getOrDefault("picture", ""));
            return new GoogleTokenInfo(subject, email, nome, foto, emailVerificado);
        } catch (HttpClientErrorException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token Google inválido.");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Não foi possível validar o Google agora.");
        }
    }
}
