package br.ucb.teste.software.gerenciadorfuncionarios.auth.entities;

import br.ucb.teste.software.gerenciadorfuncionarios.auth.enums.Role;
import jakarta.persistence.*;

@Entity
@Table(name = "_user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    private String password;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(24)")
    private Role role;

    protected User() {}

    public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public Role getRole() { return role; }
}
