package com.igreja.api.dto.user;

public record GoogleTokenInfo(
        String subject,
        String email,
        String nome,
        String foto,
        boolean emailVerificado) {
}
