package br.ucb.teste.software.gerenciadorfuncionarios.auth.configs;

import br.ucb.teste.software.gerenciadorfuncionarios.auth.repositories.UserRepository;
import br.ucb.teste.software.gerenciadorfuncionarios.auth.services.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    public static final String COOKIE = "staff_session";
    private final JwtService jwt;
    private final UserRepository users;

    public JwtAuthenticationFilter(JwtService jwt, UserRepository users) {
        this.jwt = jwt;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var session = WebUtils.getCookie(request, COOKIE);
        if (session != null) {
            try {
                users.findByUsername(jwt.subject(session.getValue())).ifPresent(user ->
                        SecurityContextHolder.getContext().setAuthentication(
                                UsernamePasswordAuthenticationToken.authenticated(
                                        user.getUsername(), null, List.of(user.getRole()))));
            } catch (JwtException | IllegalArgumentException invalid) {
                // Continue anonymously so an expired cookie cannot prevent a new login.
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
