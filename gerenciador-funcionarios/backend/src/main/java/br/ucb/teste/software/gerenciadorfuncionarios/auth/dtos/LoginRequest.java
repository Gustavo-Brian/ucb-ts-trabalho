package br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record LoginRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{3,40}") String username,
        @NotBlank @Size(min = 12, max = 72)
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {

    @AssertTrue
    @JsonIgnore
    public boolean isWithinByteLimit() {
        return password == null || (password.indexOf(0) < 0 && password.getBytes(StandardCharsets.UTF_8).length <= 72);
    }

    @Override
    public String toString() {
        return "LoginRequest[redacted]";
    }
}
