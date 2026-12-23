package br.ucb.teste.software.gerenciadorfuncionarios.auth.services;

import br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos.LoginRequest;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.entities.User;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.enums.Role;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final String setup = UUID.randomUUID().toString();
    private final LoginRequest input = new LoginRequest("testuser", UUID.randomUUID().toString());
    private final AuthService service = new AuthService(users, passwords, setup);

    @Test
    void firstUserRequiresSetupKey() {
        assertThrows(AccessDeniedException.class, () -> service.register(input, null, "invalid"));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void firstUserGetsRootAndEncodedPassword() {
        when(passwords.encode(input.password())).thenReturn("encoded");
        when(users.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        assertEquals(Role.ROLE_ADMIN_ROOT, service.register(input, null, setup).role());
        verify(users).saveAndFlush(argThat(user -> "encoded".equals(user.getPassword())));
    }

    @Test
    void rootCanOnlyCreateOrdinaryAdmins() {
        when(users.existsByRole(Role.ROLE_ADMIN_ROOT)).thenReturn(true);
        when(users.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        var root = UsernamePasswordAuthenticationToken.authenticated("root", null, List.of(Role.ROLE_ADMIN_ROOT));
        assertEquals(Role.ROLE_ADMIN, service.register(input, root, null).role());
    }

    @Test
    void bootstrapKeyCannotReplaceRootAuthorization() {
        when(users.existsByRole(Role.ROLE_ADMIN_ROOT)).thenReturn(true);
        var admin = UsernamePasswordAuthenticationToken.authenticated("user", null, List.of(Role.ROLE_ADMIN));
        assertThrows(AccessDeniedException.class, () -> service.register(input, admin, setup));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void wrongPasswordDoesNotReturnUser() {
        when(users.findByUsername(input.username())).thenReturn(Optional.of(new User(input.username(), "hash", Role.ROLE_ADMIN)));
        assertThrows(BadCredentialsException.class, () -> service.login(input));
    }

    @Test
    void unknownUserAlsoPerformsPasswordCheck() {
        assertThrows(BadCredentialsException.class, () -> service.login(input));
        verify(passwords).matches(eq(input.password()), isNull());
    }
}
