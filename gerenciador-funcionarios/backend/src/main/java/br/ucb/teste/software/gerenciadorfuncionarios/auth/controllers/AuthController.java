package br.ucb.teste.software.gerenciadorfuncionarios.auth.controllers;

import br.ucb.teste.software.gerenciadorfuncionarios.auth.configs.JwtAuthenticationFilter;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos.AuthResponse;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.dtos.LoginRequest;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.enums.Role;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.services.AuthService;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.services.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService auth;
    private final JwtService jwt;

    public AuthController(AuthService auth, JwtService jwt) {
        this.auth = auth;
        this.jwt = jwt;
    }

    public record CsrfResponse(String token) {}

    @GetMapping("/csrf")
    @Operation(summary = "Fetch a masked X-XSRF-TOKEN for this browser before a write")
    public CsrfResponse csrf(@io.swagger.v3.oas.annotations.Parameter(hidden = true) CsrfToken csrf) {
        return new CsrfResponse(csrf.getToken());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create the first root with X-Setup-Key, or an admin as root")
    public AuthResponse register(@Valid @RequestBody LoginRequest request, Authentication actor,
                                 @RequestHeader(value = "X-Setup-Key", required = false) String key) {
        return auth.register(request, actor, key);
    }

    @PostMapping("/login")
    @Operation(summary = "Log in and set a 30-minute HttpOnly session cookie")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        var user = auth.login(request);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(jwt.issue(user.getUsername()), JwtService.LIFETIME))
                .body(new AuthResponse(user));
    }

    @GetMapping("/me")
    public AuthResponse me(Authentication actor) {
        return new AuthResponse(actor.getName(), Role.valueOf(actor.getAuthorities().iterator().next().getAuthority()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private String cookie(String value, Duration duration) {
        return ResponseCookie.from(JwtAuthenticationFilter.COOKIE, value)
                .path("/").httpOnly(true).sameSite("Strict").maxAge(duration).build().toString();
    }
}
