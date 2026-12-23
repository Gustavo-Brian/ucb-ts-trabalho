package br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos;

import br.ucb.teste.software.gerenciadorfuncionarios.auth.entities.User;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.enums.Role;

public record AuthResponse(String username, Role role) {
    public AuthResponse(User user) {
        this(user.getUsername(), user.getRole());
    }
}
