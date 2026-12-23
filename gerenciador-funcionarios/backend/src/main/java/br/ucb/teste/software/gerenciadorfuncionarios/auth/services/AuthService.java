package br.ucb.teste.software.gerenciadorfuncionarios.auth.services;

import br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos.AuthResponse;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos.LoginRequest;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.entities.User;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.enums.Role;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String dummyHash;
    private final String setupKey;

    public AuthService(UserRepository users, PasswordEncoder passwords, @Value("${app.bootstrap-key}") String setupKey) {
        this.users = users;
        this.passwords = passwords;
        this.setupKey = setupKey;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AuthResponse register(LoginRequest request, Authentication actor, String suppliedKey) {
        Role role;
        if (!users.existsByRole(Role.ROLE_ADMIN_ROOT)) {
            if (setupKey.isBlank() || setupKey.length() < 32 || suppliedKey == null
                    || !MessageDigest.isEqual(setupKey.getBytes(StandardCharsets.UTF_8),
                                              suppliedKey.getBytes(StandardCharsets.UTF_8))) {
                throw new AccessDeniedException("Setup denied");
            }
            role = Role.ROLE_ADMIN_ROOT;
        } else {
            if (actor == null || !actor.isAuthenticated() || !actor.getAuthorities().contains(Role.ROLE_ADMIN_ROOT)) {
                throw new AccessDeniedException("Root required");
            }
            role = Role.ROLE_ADMIN;
        }
        User user = new User(request.username(), passwords.encode(request.password()), role);
        return new AuthResponse(users.saveAndFlush(user));
    }

    public User login(LoginRequest request) {
        var user = users.findByUsername(request.username());
        String hash = user.map(User::getPassword).orElse(dummyHash);
        if (!passwords.matches(request.password(), hash) || user.isEmpty()) {
            throw new BadCredentialsException("Invalid login");
        }
        return user.get();
    }
}
