package com.igreja.api.dto.user;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserDto(
        @NotBlank String nome,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotBlank @Email String email,
        String telefone,
        LocalDate dataNascimento,
        String cidade,
        String estado,
        String igreja,
        LocalDate dataBatismo,
        String ministerio,
        String cargo,
        String observacoes) {

}
