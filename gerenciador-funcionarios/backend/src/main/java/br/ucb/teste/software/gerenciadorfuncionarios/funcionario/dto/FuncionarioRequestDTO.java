package br.ucb.teste.software.gerenciadorfuncionarios.funcionario.dto;

import jakarta.validation.constraints.*;

public record FuncionarioRequestDTO(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 80) String cargo,
        @NotNull @Pattern(regexp = "[0-9]{1,20}") String matricula,
        @NotNull Boolean ativo,
        @PositiveOrZero Long version) {
}
